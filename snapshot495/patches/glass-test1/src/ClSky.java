package dev.thatredox.chunkynative.opencl.renderer.scene;
import dev.thatredox.chunkynative.opencl.context.ClContext;
import dev.thatredox.chunkynative.opencl.util.ClMemory;
import se.llbit.chunky.renderer.scene.Scene;
import se.llbit.chunky.renderer.scene.sky.SkyCache;
import se.llbit.log.Log;
import org.jocl.*;
import static org.jocl.CL.*;
public class ClSky implements AutoCloseable {
    public final ClMemory skyTexture,skyIntensity;
    public ClSky(Scene scene, ClContext context) {
        int n=getTextureResolution(scene);
        float[] data=SkyRadiance.texture(scene.sky(),n);
        float[] settings=SkyExtras.pack(scene);
        cl_image_format format=new cl_image_format();format.image_channel_order=CL_RGBA;format.image_channel_data_type=CL_FLOAT;
        cl_image_desc desc=new cl_image_desc();desc.image_type=CL_MEM_OBJECT_IMAGE2D;desc.image_width=n;desc.image_height=n;
        skyIntensity=new ClMemory(clCreateBuffer(context.context,CL_MEM_READ_ONLY|CL_MEM_COPY_HOST_PTR,4L*settings.length,Pointer.to(settings),null));
        try {
            skyTexture=new ClMemory(clCreateImage(context.context,CL_MEM_READ_ONLY|CL_MEM_COPY_HOST_PTR,format,desc,Pointer.to(data),null));
        } catch(RuntimeException|Error e){skyIntensity.close();throw e;}
        Log.info("ChunkyCL linear sky: "+n+"x"+n+" RGBA32F; lighting="+settings[0]+" apparent="+settings[BiomeTint.BASE+7]);
    }
    private static int getTextureResolution(Scene scene) {
        try {var f=scene.sky().getClass().getDeclaredField("skyCache");f.setAccessible(true);return ((SkyCache)f.get(scene.sky())).getSkyResolution();}
        catch(ReflectiveOperationException e){throw new IllegalStateException("Cannot access sky cache resolution",e);}
    }
    public void close(){try{skyTexture.close();}finally{skyIntensity.close();}}
}
