import dev.thatredox.chunkynative.opencl.renderer.scene.SkyExtras;
import se.llbit.chunky.world.Clouds;
public class TestCloudMask {
 public static void main(String[] args){
  Clouds.reset(); Clouds.setCloud(0,0,1); Clouds.setCloud(15,0,1); Clouds.setCloud(255,255,1); Clouds.setCloud(-2,-1,1);
  float[] a=new float[SkyExtras.LENGTH];SkyExtras.packMask(a);
  if(a.length!=SkyExtras.LENGTH||a[13]!=32769||a[14]!=0||a[4108]!=49152)throw new AssertionError();
  for(int z=0;z<256;z++)for(int x=0;x<256;x++){int i=z*256+x;if((((int)a[13+(i>>>4)] >>> (i&15))&1)!=Clouds.getCloud(x,z))throw new AssertionError();}
  System.out.println("Actual Chunky Clouds class: all 65,536 exported mask cells match");
 }
}
