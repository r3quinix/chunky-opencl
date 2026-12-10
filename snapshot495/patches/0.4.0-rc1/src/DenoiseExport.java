package dev.thatredox.chunkynative.opencl.denoise;
import se.llbit.chunky.renderer.RenderMode;
import se.llbit.chunky.renderer.export.PictureExportFormat;
import se.llbit.chunky.renderer.scene.Scene;
import se.llbit.chunky.resources.BitmapImage;
import se.llbit.imageformats.png.PngFileWriter;
import se.llbit.util.TaskTracker;
import se.llbit.log.Log;
import java.io.*;
import java.nio.file.*;

public final class DenoiseExport implements PictureExportFormat {
    private final Path binary;
    DenoiseExport(Path binary){this.binary=binary;}
    static Path executable(){String p=System.getenv("CHUNKY_OIDN");return p==null||p.isBlank()?Path.of(System.getProperty("user.home"),".chunky","oidn","bin","oidnDenoise"):Path.of(p);}
    @Override public String getName(){return "OIDN PNG";}
    @Override public String getDescription(){return "OIDN denoised PNG (opaque RGB, final render)";}
    @Override public String getExtension(){return ".oidn.png";}
    @Override public boolean wantsPostprocessing(){return false;}
    @Override public void write(OutputStream out,Scene scene,TaskTracker tracker)throws IOException {
        if(scene.transparentSky())throw new IOException("OIDN export requires opaque sky; use ordinary PNG for alpha");
        if(scene.getMode()==RenderMode.PREVIEW||scene.spp<=0)throw new IOException("Render some samples before denoising");
        String device=System.getenv().getOrDefault("CHUNKY_OIDN_DEVICE","cpu");double blend;
        try{blend=Double.parseDouble(System.getenv().getOrDefault("CHUNKY_OIDN_BLEND","0.8"));}catch(NumberFormatException e){throw new IOException("Invalid CHUNKY_OIDN_BLEND",e);}
        if(!Double.isFinite(blend)||blend<0||blend>1)throw new IOException("CHUNKY_OIDN_BLEND must be between 0 and 1");
        int w=scene.canvasConfig.getWidth(),h=scene.canvasConfig.getHeight();
        Log.info("ChunkyCL: OIDN export "+w+"x"+h+" device="+device+" blend="+blend);
        try(TaskTracker.Task task=tracker.task("OIDN HDR denoising")){
            double[] filtered=HdrDenoise.run(binary,device,w,h,scene.getSampleBuffer(),blend);
            BitmapImage bitmap=new BitmapImage(w,h);
            task.update("Applying scene tone mapping");
            scene.getPostProcessingFilter().processFrame(w,h,filtered,bitmap,scene.getExposure(),task);
            task.update("Writing denoised PNG");
            try(PngFileWriter png=new PngFileWriter(out)){png.write(bitmap.data,w,h,task);}
        }
        Log.info("ChunkyCL: OIDN export completed (raw samples unchanged)");
    }
}
