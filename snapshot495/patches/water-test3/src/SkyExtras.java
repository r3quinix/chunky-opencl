package dev.thatredox.chunkynative.opencl.renderer.scene;
import se.llbit.chunky.renderer.scene.Scene;
import se.llbit.chunky.renderer.scene.SimplexWaterShader;
import se.llbit.chunky.renderer.WaterShadingStrategy;
import se.llbit.chunky.world.Clouds;
public final class SkyExtras {
    public static final int HEADER=13, LENGTH=HEADER+4096;
    public static float[] pack(Scene scene) {
        float[] a=new float[LENGTH]; var sky=scene.sky(); var origin=scene.getOrigin(); var sun=scene.sun();
        a[0]=(float)sun.getIntensity(); // preserve existing sky scale
        a[1]=sky.cloudsEnabled()?1:0; double size=Math.max(0.01,sky.cloudSize());
        a[2]=(float)size; a[3]=(float)((origin.x/size+sky.cloudXOffset())%256.0);
        a[4]=(float)(sky.cloudYOffset()-origin.y); a[5]=(float)((origin.z/size+sky.cloudZOffset())%256.0);
        var c=sun.getApparentColor(); double brightness=10*Math.pow(Math.max(0,sun.getApparentBrightness()),2.2);
        a[6]=(float)(brightness*(sun.getEnableTextureModification()?c.x:1)); a[7]=(float)(brightness*(sun.getEnableTextureModification()?c.y:1)); a[8]=(float)(brightness*(sun.getEnableTextureModification()?c.z:1));
        if(scene.getWaterShadingStrategy()!=WaterShadingStrategy.STILL) {
            a[9]=0.4f; a[10]=0.025f; a[11]=4;
            if(scene.getCurrentWaterShader() instanceof SimplexWaterShader s) {
                a[9]=(float)Math.max(0,Math.min(20,s.baseFrequency)); a[10]=(float)Math.max(0,Math.min(0.25,s.baseAmplitude)); a[11]=Math.max(0,Math.min(8,s.iterations));
                a[12]=(float)(scene.getAnimationTime()*s.animationSpeed);
            }
        }
        if(a[1]!=0) packMask(a);
        return a;
    }
    public static void packMask(float[] a) {
        if(a.length!=LENGTH) throw new IllegalArgumentException("Wrong cloud buffer size");
        for(int z=0;z<256;z++) for(int x=0;x<256;x++) if(Clouds.getCloud(x,z)!=0) {
            int i=z*256+x, word=HEADER+(i>>>4); a[word]=(int)a[word] | (1<<(i&15));
        }
    }
}
