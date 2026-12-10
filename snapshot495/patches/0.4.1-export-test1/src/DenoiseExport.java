package dev.thatredox.chunkynative.opencl.denoise;
import se.llbit.chunky.renderer.RenderMode;
import se.llbit.chunky.renderer.RenderController;
import se.llbit.chunky.renderer.RenderManager;
import java.util.function.Supplier;
import se.llbit.chunky.renderer.export.PictureExportFormat;
import se.llbit.chunky.renderer.scene.Scene;
import se.llbit.chunky.renderer.postprocessing.PostProcessingFilter;
import se.llbit.chunky.resources.BitmapImage;
import se.llbit.imageformats.png.PngFileWriter;
import se.llbit.util.TaskTracker;
import se.llbit.log.Log;
import java.io.*;
import java.nio.file.*;
import java.util.Locale;

public final class DenoiseExport implements PictureExportFormat {
    private final Path testBinary;
    private final Supplier<RenderController> controller;
    public DenoiseExport(){testBinary=null;controller=null;}
    DenoiseExport(Path binary){testBinary=binary;controller=null;}
    DenoiseExport(Supplier<RenderController> controller){testBinary=null;this.controller=controller;}

    // The editable UI scene shares sample storage but its SPP can lag behind
    // the render manager's buffered scene. Only trust the latter for UI exports.
    static double[] capturePaused(RenderManager manager, RenderMode mode, int w, int h, double[] expected)throws IOException {
        if(mode!=RenderMode.PAUSED)throw new IOException("Pause or finish rendering before denoising");
        int count=HdrDenoise.count(w,h);
        final double[][] snapshot={null};
        final String[] error={"No render buffer available"};
        manager.withSampleBufferProtected((raw,bw,bh)->{
            if(manager.getRenderStatus().getSpp()<=0){error[0]="Render some samples before denoising";return;}
            if(raw==null||raw!=expected||bw!=w||bh!=h||raw.length!=count){error[0]="Render buffer changed; pause the current scene and try again";return;}
            snapshot[0]=raw.clone();
        });
        if(snapshot[0]==null)throw new IOException(error[0]);
        return snapshot[0];
    }
    @Override public String getName(){return "OIDN PNG";}
    @Override public String getDescription(){return "OIDN denoised PNG (opaque RGB, final render)";}
    @Override public String getExtension(){return ".oidn.png";}
    @Override public boolean wantsPostprocessing(){return false;}
    @Override public void write(OutputStream out,Scene scene,TaskTracker tracker)throws IOException {
        if(scene.transparentSky())throw new IOException("OIDN export requires opaque sky; use ordinary PNG for alpha");
        int w=scene.canvasConfig.getWidth(),h=scene.canvasConfig.getHeight();
        double[] raw;
        RenderController rc=controller==null?null:controller.get();
        if(rc!=null && rc.getSceneManager().getScene()==scene){
            raw=capturePaused(rc.getRenderManager(),scene.getMode(),w,h,scene.getSampleBuffer());
        }else{
            // Renderer-owned scene / headless snapshots already have authoritative SPP.
            if(scene.getMode()==RenderMode.PREVIEW||scene.spp<=0)throw new IOException("Render some samples before denoising");
            raw=scene.getSampleBuffer();
        }
        var c=testBinary==null?DenoiseSettings.get():new DenoiseSettings.Config(testBinary.toString(),"cpu",.8);
        writeImage(out,c,w,h,raw,scene.getPostProcessingFilter(),scene.getExposure(),tracker);
    }
    static String writeImage(OutputStream out,DenoiseSettings.Config c,int w,int h,double[] raw,PostProcessingFilter filter,double exposure,TaskTracker tracker)throws IOException {
        Path binary=c.binary();long start=System.nanoTime();
        Log.info("ChunkyCL: OIDN export "+w+"x"+h+" device="+c.device()+" blend="+c.blend());
        String report;
        try(TaskTracker.Task task=tracker.task("OIDN HDR denoising")){
            double[] filtered=HdrDenoise.run(binary,c.device(),w,h,raw,c.blend());
            report=String.format(Locale.ROOT,"%.2f%% relative RMS pixel change (linear HDR)",100*relativeChange(raw,filtered));
            BitmapImage bitmap=new BitmapImage(w,h);
            task.update("Applying scene tone mapping");
            filter.processFrame(w,h,filtered,bitmap,exposure,task);
            task.update("Writing denoised PNG");
            try(PngFileWriter png=new PngFileWriter(out)){png.write(bitmap.data,w,h,task);}
        }
        report+=String.format(Locale.ROOT,"; %.1f seconds",(System.nanoTime()-start)/1e9);
        Log.info("ChunkyCL: OIDN export completed: "+report+" (raw samples unchanged)");return report;
    }
    static double relativeChange(double[] raw,double[] filtered){
        double sum=0,delta=0;for(int i=0;i<raw.length;i++){double a=Double.isFinite(raw[i])?Math.max(0,raw[i]):0,b=filtered[i];sum+=a*a;double d=b-a;delta+=d*d;}return Math.sqrt(delta/Math.max(sum,1e-30));
    }
    static String test(DenoiseSettings.Config c)throws IOException {
        int w=64,h=64;double[] noisy=new double[w*h*3];java.util.Random random=new java.util.Random(495);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)for(int k=0;k<3;k++)noisy[3*(y*w+x)+k]=Math.max(0,(x<w/2?.35:1.3)+random.nextGaussian()*.25);
        double[] result=HdrDenoise.run(c.binary(),c.device(),w,h,noisy,1);
        double change=relativeChange(noisy,result);
        return change<.00001?String.format(Locale.ROOT,"Executable ran, but output was unchanged (%.3f%% RMS change).",100*change):String.format(Locale.ROOT,"Test passed: HDR filtering on %s device; %.2f%% RMS change.",c.device(),100*change);
    }
}
