package dev.thatredox.chunkynative.opencl.denoise;
import java.nio.file.*;
import java.util.*;
import java.io.*;
import javax.imageio.ImageIO;
import se.llbit.chunky.renderer.postprocessing.PostProcessingFilter;
import se.llbit.chunky.resources.BitmapImage;
import se.llbit.util.TaskTracker;
public class TestDenoiseRc2 {
 static int checks;
 static void ok(boolean v,String msg){if(!v)throw new AssertionError(msg);checks++;}
 public static void main(String[] args)throws Exception{
  Path d=Files.createTempDirectory("rc2 test ");
  try{
   Path home=d.resolve("home"), file=d.resolve("settings/chunkycl-oidn.properties"), fake=home.resolve("Applications/Chunky/oidn/bin/oidnDenoise");
   Files.createDirectories(fake.getParent());
   Files.writeString(fake,"#!/bin/sh\n[ \"$1\" = -d ] && [ \"$2\" = cuda ] && [ \"$3\" = --hdr ] && [ \"$5\" = -o ] || exit 7\ncp -- \"$4\" \"$6\"\n");ok(fake.toFile().setExecutable(true),"executable");
   var env=Map.of("CHUNKY_OIDN_DEVICE","cuda","CHUNKY_OIDN_BLEND","0.65");
   var first=DenoiseSettings.load(file,env,home);ok(first.path().equals(fake.toString()),"Applications detection");ok(first.device().equals("cuda")&&first.blend()==.65,"env migration");
   var config=new DenoiseSettings.Config(fake.toString(),"cuda",1);DenoiseSettings.write(file,config);ok(DenoiseSettings.load(file,Map.of("CHUNKY_OIDN_DEVICE","cpu"),home).equals(config),"persistent settings win");
   ok(config.binary().equals(fake),"binary validation");ok(DenoiseSettings.blend("NaN")==.8&&DenoiseSettings.blend("2")==.8,"invalid strength fallback");
   ok(DenoiseSettings.device("bad").equals("cpu"),"invalid device fallback");
   ok(DenoiseSettings.detect(file.getParent(),Map.of("CHUNKY_OIDN",fake.toString()),d).equals(fake.toString()),"explicit detection");
   ok(DenoiseExport.test(config).contains("output was unchanged"),"copy-through detection");
   Path change=d.resolve("changing filter");Files.writeString(change,"#!/usr/bin/env python3\nimport sys,struct\nwith open(sys.argv[4], 'rb') as f:\n h=[f.readline() for _ in range(3)]; b=f.read()\na=struct.unpack('<'+'f'*(len(b)//4),b)\nwith open(sys.argv[6],'wb') as f:\n f.writelines(h); f.write(struct.pack('<'+'f'*len(a),*(x*.5 for x in a)))\n");ok(change.toFile().setExecutable(true),"changing fake executable");
   var filteredConfig=new DenoiseSettings.Config(change.toString(),"cpu",.8);ok(DenoiseExport.test(filteredConfig).contains("50.00% RMS"),"numerical test reports changed data");
   double[] raw={.5,1,2,.25,.125,4,.5,.5,.5,2,1,.25}, original=raw.clone();
   PostProcessingFilter filter=new PostProcessingFilter(){public String getName(){return "Test";}public String getId(){return "Test";}public void processFrame(int w,int h,double[] rgb,BitmapImage bitmap,double exposure,TaskTracker.Task task){for(int i=0;i<w*h;i++){int r=(int)Math.round(Math.min(1,rgb[i*3]*exposure)*255);bitmap.data[i]=0xff000000|(r<<16);}}};
   ByteArrayOutputStream out=new ByteArrayOutputStream();String report=DenoiseExport.writeImage(out,filteredConfig,2,2,raw,filter,1,TaskTracker.NONE);
   ok(report.contains("40.00% relative RMS"),"export measurement and blend");ok(Arrays.equals(raw,original),"raw buffer untouched");var image=ImageIO.read(new ByteArrayInputStream(out.toByteArray()));ok(image.getWidth()==2&&image.getHeight()==2&&image.getRGB(0,0)==0xff4d0000,"tone mapping and PNG output");
   ok(DenoiseExport.relativeChange(raw,raw)==0,"identical image diagnostic");
   ok(DenoiseExport.relativeChange(new double[]{1,2},new double[]{.5,1})==.5,"relative RMS");
  }finally{try(var s=Files.walk(d)){for(Path p:s.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
  System.out.println(checks+" RC2 checks passed");
 }
}
