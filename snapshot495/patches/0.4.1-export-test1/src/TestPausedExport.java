package dev.thatredox.chunkynative.opencl.denoise;
import se.llbit.chunky.renderer.*;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.io.IOException;
public final class TestPausedExport {
    static RenderManager manager(int spp, double[] raw, int w, int h) {
        Object lock=new Object();
        return (RenderManager)Proxy.newProxyInstance(RenderManager.class.getClassLoader(),new Class<?>[]{RenderManager.class},(proxy,method,args)->{
            switch(method.getName()){
                case "getRenderStatus":
                    if(!Thread.holdsLock(lock))throw new AssertionError("SPP must be checked inside protected callback");
                    return new RenderStatus(0,0,spp);
                case "withSampleBufferProtected":
                    synchronized(lock){((RenderManager.SampleBufferConsumer)args[0]).accept(raw,w,h);}return null;
                default:throw new UnsupportedOperationException(method.getName());
            }
        });
    }
    static void reject(RenderManager m,RenderMode mode,double[] expected,String text)throws Exception{
        try{DenoiseExport.capturePaused(m,mode,2,2,expected);throw new AssertionError("Unexpected success");}
        catch(IOException e){if(!e.getMessage().contains(text))throw e;}
    }
    public static void main(String[] args)throws Exception{
        double[] raw={0,1,2,3,4,5,6,7,8,9,10,11};
        var m=manager(512,raw,2,2);
        var copy=DenoiseExport.capturePaused(m,RenderMode.PAUSED,2,2,raw);
        if(copy==raw||!Arrays.equals(raw,copy))throw new AssertionError("Must copy live samples");
        copy[0]=99;if(raw[0]!=0)throw new AssertionError("Original modified");
        reject(manager(0,raw,2,2),RenderMode.PAUSED,raw,"Render some samples");
        reject(m,RenderMode.PREVIEW,raw,"Pause or finish");
        reject(m,RenderMode.RENDERING,raw,"Pause or finish");
        reject(m,RenderMode.PAUSED,raw.clone(),"Render buffer changed");
        reject(manager(512,raw,4,1),RenderMode.PAUSED,raw,"Render buffer changed");
        double[] wrong=new double[3];reject(manager(512,wrong,2,2),RenderMode.PAUSED,wrong,"Render buffer changed");
        System.out.println("8 paused export checks passed (protected SPP, clone, zero SPP, preview, active, stale buffer, dimensions, length)");
    }
}
