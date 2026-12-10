package dev.thatredox.chunkynative.opencl.denoise;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;

/** Linear RGB PFM exchange, no modification to the original sample buffer. */
final class HdrDenoise {
    static int count(int w,int h) throws IOException {
        if(w<=0||h<=0) throw new IOException("Invalid image size");
        try{return Math.multiplyExact(Math.multiplyExact(w,h),3);}catch(ArithmeticException e){throw new IOException("Image too large",e);}
    }
    static void write(Path path,int w,int h,double[] rgb) throws IOException {
        int n=count(w,h); if(rgb.length!=n) throw new IOException("Unexpected sample buffer length");
        byte[] row=new byte[Math.multiplyExact(w,12)]; ByteBuffer b=ByteBuffer.wrap(row).order(ByteOrder.LITTLE_ENDIAN);
        try(OutputStream out=new BufferedOutputStream(Files.newOutputStream(path))){
            out.write(("PF\n"+w+" "+h+"\n-1.0\n").getBytes(StandardCharsets.US_ASCII));
            for(int y=h-1;y>=0;y--){b.clear(); int off=y*w*3; for(int x=0;x<w*3;x++) {double v=rgb[off+x]; b.putFloat((float)(Double.isFinite(v)?Math.min(Float.MAX_VALUE,Math.max(0,v)):0));} out.write(row);}
        }
    }
    private static String line(InputStream in)throws IOException {
        ByteArrayOutputStream b=new ByteArrayOutputStream(); int c;
        while((c=in.read())!=-1 && c!='\n'){if(b.size()>1024)throw new IOException("PFM header too long"); b.write(c);}
        if(c==-1)throw new EOFException("Truncated PFM header");return b.toString(StandardCharsets.US_ASCII).trim();
    }
    static double[] readBlend(Path path,int w,int h,double[] raw,double blend)throws IOException {
        int n=count(w,h);if(raw.length!=n||!Double.isFinite(blend)||blend<0||blend>1)throw new IOException("Invalid blend or input buffer");
        double[] result=new double[n];byte[] row=new byte[w*12];
        try(InputStream in=new BufferedInputStream(Files.newInputStream(path))){
            if(!line(in).equals("PF"))throw new IOException("Expected RGB PFM");
            String[] dim=line(in).split("\\s+"); if(dim.length!=2||!dim[0].equals(Integer.toString(w))||!dim[1].equals(Integer.toString(h)))throw new IOException("Unexpected denoiser output dimensions");
            double scale;try{scale=Double.parseDouble(line(in));}catch(NumberFormatException e){throw new IOException("Invalid PFM scale",e);}
            if(!Double.isFinite(scale)||scale==0)throw new IOException("Invalid PFM scale");
            ByteBuffer b=ByteBuffer.wrap(row).order(scale<0?ByteOrder.LITTLE_ENDIAN:ByteOrder.BIG_ENDIAN);scale=Math.abs(scale);
            for(int y=h-1;y>=0;y--){if(in.readNBytes(row,0,row.length)!=row.length)throw new EOFException("Truncated PFM data"); b.clear();int off=y*w*3; for(int x=0;x<w*3;x++){double v=b.getFloat()*scale; if(!Double.isFinite(v))throw new IOException("Non-finite denoiser output");double original=raw[off+x];if(!Double.isFinite(original)||original<0)original=0;result[off+x]=blend*Math.max(0,v)+(1-blend)*original;}}
            if(in.read()!=-1)throw new IOException("Unexpected extra PFM data");
        }return result;
    }
    static double[] run(Path binary,String device,int w,int h,double[] raw,double blend)throws IOException {
        if(!device.equals("cpu")&&!device.equals("cuda")&&!device.equals("default"))throw new IOException("OIDN device must be cpu, cuda or default");
        Path dir=Files.createTempDirectory("chunkycl-oidn-");Path input=dir.resolve("input.pfm"), output=dir.resolve("output.pfm"), log=dir.resolve("oidn.log");Process p=null;
        try{
            write(input,w,h,raw);
            p=new ProcessBuilder(binary.toAbsolutePath().toString(),"-d",device,"--hdr",input.toString(),"-o",output.toString()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
            if(!p.waitFor(10,TimeUnit.MINUTES)){p.destroyForcibly();throw new IOException("OIDN timed out");}
            if(p.exitValue()!=0){String tail;try(InputStream in=Files.newInputStream(log)){tail=new String(in.readNBytes(4096),StandardCharsets.UTF_8);}throw new IOException("OIDN exit "+p.exitValue()+": "+tail);}
            return readBlend(output,w,h,raw,blend);
        }catch(InterruptedException e){if(p!=null)p.destroyForcibly();Thread.currentThread().interrupt();throw new IOException("OIDN interrupted",e);}
        finally{if(p!=null&&p.isAlive())p.destroyForcibly();for(Path f:new Path[]{input,output,log,dir})try{Files.deleteIfExists(f);}catch(IOException ignored){}}
    }
}
