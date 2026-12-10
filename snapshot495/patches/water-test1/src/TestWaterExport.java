import java.util.Arrays;
import dev.thatredox.chunkynative.common.export.WaterExport;
import se.llbit.math.PackedOctree;
public class TestWaterExport {
    static void check(boolean b,String s) {if(!b)throw new AssertionError(s);}
    static int get(int[] tree,int depth,int x,int y,int z) {
        int n=tree[0]; while(n>0) {--depth;n=tree[n+(((x>>depth)&1)<<2)+(((y>>depth)&1)<<1)+((z>>depth)&1)];}return n;
    }
    public static void main(String[] a) {
        boolean[] wet={false,false,true,true};
        PackedOctree tree=new PackedOctree(2);
        tree.treeData=new int[]{1,9,0,0,-2,0,0,0,0,-2,-3,-2,-3,-2,-3,-2,-3};
        int[] w=WaterExport.encode(tree,wet);
        check(w.length==9,"compressed equivalent water IDs");
        check(get(w,2,0,0,0)==-1,"merged wet cube");
        check(get(w,2,0,0,2)==0,"dry cube");
        check(get(w,2,0,2,2)==-1,"separate wet cube");
        tree.treeData=new int[]{1,9,17,0,0,0,0,0,0,-2,0,0,0,0,0,0,0,0,0,0,-3,0,0,0,0};
        w=WaterExport.encode(tree,wet);
        check(w.length==25,"retain both nested pointers");
        check(get(w,2,0,0,0)==-1 && get(w,2,0,1,3)==-1 && get(w,2,0,0,3)==0,"nested leaves");
        tree.treeData=new int[]{0};
        check(Arrays.equals(WaterExport.encode(tree,wet),new int[]{0}),"empty root");
        tree.treeData=new int[]{-2};
        check(Arrays.equals(WaterExport.encode(tree,wet),new int[]{-1}),"full root");
        int[] s={1,0,-2,0,0,0,0,0,0};int[] x=WaterExport.combine(s,w,w.length,3,.42f,9,.035f,.16f,.24f);
        check(x[0]==16&&x[7]==1&&x[16]==1&&Float.intBitsToFloat(x[3])==9,"buffer layout");
        System.out.println("PackedOctree encoding and buffer layout checks passed");
    }
}
