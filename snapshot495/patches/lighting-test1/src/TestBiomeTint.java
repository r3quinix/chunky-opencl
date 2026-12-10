import dev.thatredox.chunkynative.opencl.renderer.scene.BiomeTint;
import dev.thatredox.chunkynative.opencl.renderer.scene.SkyExtras;
public class TestBiomeTint {
 static void ck(boolean b,String m){if(!b)throw new AssertionError(m);}
 public static void main(String[] args){
  ck(BiomeTint.BASE==53271,"old buffer preserved");
  ck(BiomeTint.index(0,0,1)==BiomeTint.DATA,"first foliage");
  ck(BiomeTint.index(0,0,4)==BiomeTint.DATA+9,"dry foliage");
  ck(BiomeTint.index(127,127,4)+3==SkyExtras.LENGTH,"last triple");
  ck(BiomeTint.center(0,1024)==4&&BiomeTint.center(127,1024)==1020,"column centers");
  ck(BiomeTint.component(Float.NaN,0.3f)==0.3f,"invalid fallback");
  ck(BiomeTint.component(-1,1)==0&&BiomeTint.component(2,0)==1,"bounded linear tint");
  ck(BiomeTint.component(.18f,1)==.18f,"linear color preserved");
  System.out.println("8 biome atlas layout/color cases passed");
 }
}
