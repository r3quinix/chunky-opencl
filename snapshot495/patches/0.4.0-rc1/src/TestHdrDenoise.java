package dev.thatredox.chunkynative.opencl.denoise;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import se.llbit.imageformats.png.PngFileWriter;
import se.llbit.util.TaskTracker;
import se.llbit.chunky.renderer.export.PictureExportFormats;
public class TestHdrDenoise {
 static void ok(boolean v,String msg){if(!v)throw new AssertionError(msg);}
 interface IO {void run()throws IOException;}
 static void fail(IO f)throws IOException{try{f.run();throw new AssertionError("Expected IOException");}catch(IOException expected){}}
 public static void main(String[] args)throws Exception {
  Path d=Files.createTempDirectory("oidn test ");
  try{
   Path pf=d.resolve("raw.pfm");double[] original={.25,2,4,1,0,.125,.5,1,3,8,2,0};double[] raw=original.clone();
   HdrDenoise.write(pf,2,2,raw);ok(Arrays.equals(raw,HdrDenoise.readBlend(pf,2,2,raw,1)),"round trip / vertical orientation");
   double[] alternate=raw.clone();Arrays.fill(alternate,2);HdrDenoise.write(pf,2,2,alternate);double[] blend=HdrDenoise.readBlend(pf,2,2,raw,.8);for(int i=0;i<raw.length;i++)ok(Math.abs(blend[i]-(1.6+.2*raw[i]))<1e-12,"blend");
   ok(Arrays.equals(raw,original),"raw unchanged");fail(()->HdrDenoise.readBlend(pf,1,4,raw,1));fail(()->HdrDenoise.readBlend(pf,2,2,raw,Double.NaN));
   byte[] bytes=Files.readAllBytes(pf);Files.write(pf,Arrays.copyOf(bytes,bytes.length-1));fail(()->HdrDenoise.readBlend(pf,2,2,raw,1));
   Path fake=d.resolve("fake oidn");Files.writeString(fake,"#!/bin/sh\n[ \"$1\" = -d ] && [ \"$2\" = cpu ] && [ \"$3\" = --hdr ] && [ \"$5\" = -o ] || exit 7\ncp -- \"$4\" \"$6\"\n");ok(fake.toFile().setExecutable(true),"chmod");
   ok(Arrays.equals(raw,HdrDenoise.run(fake,"cpu",2,2,raw,.8)),"subprocess copy");fail(()->HdrDenoise.run(fake,"cuda",2,2,raw,1));fail(()->HdrDenoise.run(fake,"bad",2,2,raw,1));
   DenoiseExport format=new DenoiseExport(fake);PictureExportFormats.registerFormat(format);ok(PictureExportFormats.getFormat("OIDN PNG").orElseThrow()==format,"format registry");ok(!format.wantsPostprocessing(),"raw sample export");
   ByteArrayOutputStream out=new ByteArrayOutputStream();try(PngFileWriter png=new PngFileWriter(out)){png.write(new int[]{0xff123456,0xffabcdef,0xff010203,0xffaabbcc},2,2,TaskTracker.Task.NONE);}var im=ImageIO.read(new ByteArrayInputStream(out.toByteArray()));ok(im.getWidth()==2&&im.getHeight()==2&&im.getRGB(0,0)==0xff123456&&im.getRGB(1,1)==0xffaabbcc,"PNG writer");
   System.out.println("PFM HDR round-trip, blend, subprocess success/failure, malformed inputs, format registration and PNG checks passed");
   if(args.length>0){int w=4961,h=3508;double[] large=new double[HdrDenoise.count(w,h)];large[0]=4;large[large.length-1]=.25;double[] result=HdrDenoise.run(fake,"cpu",w,h,large,.8);ok(result.length==large.length&&result[0]==4&&result[result.length-1]==.25,"A3 transfer");System.out.println("A3 synthetic PFM transfer passed (copy stub, not denoising or GPU rendering)");}
  }finally{try(var stream=Files.list(d)){for(Path p:stream.toList())Files.deleteIfExists(p);}Files.deleteIfExists(d);}
 }
}
