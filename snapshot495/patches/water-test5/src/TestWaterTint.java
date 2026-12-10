import se.llbit.math.PackedOctree;
import dev.thatredox.chunkynative.opencl.renderer.scene.WaterTint;
public class TestWaterTint {
 static void ck(boolean b,String m){if(!b)throw new AssertionError(m);}
 public static void main(String[] args){
  boolean[] wet={false,false,true,true};PackedOctree t=new PackedOctree(2);
  t.treeData=new int[]{1,9,0,-3,0,0,0,0,0,-2,0,0,0,0,0,0,0};
  ck(WaterTint.top(t,t.getRoot(),wet,2,0,0,0)==3,"upper water before lower");
  ck(WaterTint.top(t,t.getRoot(),wet,2,0,0,1)==3,"upper merged cube");
  ck(WaterTint.top(t,t.getRoot(),wet,2,0,0,2)==-1,"dry column");
  ck(WaterTint.top(t,t.getRoot(),wet,2,0,3,3)==-1,"dry far column");
  t.treeData=new int[]{1,9,0,0,0,0,0,0,0,-2,0,0,0,0,0,0,0};
  ck(WaterTint.top(t,t.getRoot(),wet,2,0,0,0)==0,"nested lower water");
  t.treeData=new int[]{-2};ck(WaterTint.top(t,t.getRoot(),wet,2,0,3,3)==3,"full root");
  ck(Math.abs(WaterTint.channel(.5f,.4f,0)-.2f)<1e-6,"linear tint multiplication");
  ck(WaterTint.channel(Float.NaN,.4f,.2f)==.2f,"invalid sample fallback");
  System.out.println("8 actual PackedOctree/tint tests passed");
 }
}
