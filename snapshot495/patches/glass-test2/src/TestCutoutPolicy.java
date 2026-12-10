import dev.thatredox.chunkynative.common.export.primitives.CutoutPolicy;
import dev.thatredox.chunkynative.common.export.primitives.PackedMaterial;
import java.lang.reflect.Field;
import sun.misc.Unsafe;
public class TestCutoutPolicy {
 public static void main(String[] args)throws Exception {
  String[] plants={"minecraft:oak_leaves","minecraft:birch_leaves","minecraft:flowering_azalea_leaves","minecraft:short_grass","minecraft:fern","minecraft:kelp","minecraft:vine","minecraft:red_tulip","mod:blue_leaves"};
  String[] glass={"minecraft:glass","minecraft:blue_stained_glass","minecraft:red_stained_glass_pane","minecraft:tinted_glass","minecraft:ice","minecraft:stone","minecraft:grass_block"};
  for(String n:plants)if(!CutoutPolicy.isVegetationName(n))throw new AssertionError(n);
  for(String n:glass)if(CutoutPolicy.isVegetationName(n))throw new AssertionError(n);
  // Check the actual patched pack() method without initializing missing texture dependencies.
  Field f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);Unsafe u=(Unsafe)f.get(null);
  PackedMaterial p=(PackedMaterial)u.allocateInstance(PackedMaterial.class);
  if(p.pack().getInt(0)!=0 || p.pack().size()!=6)throw new AssertionError("baseline flags");
  Field cut=PackedMaterial.class.getDeclaredField("vegetationCutout");u.putBoolean(p,u.objectFieldOffset(cut),true);
  Field col=PackedMaterial.class.getDeclaredField("hasColorTexture");u.putBoolean(p,u.objectFieldOffset(col),true);
  if(p.pack().getInt(0)!=12 || p.pack().size()!=6)throw new AssertionError("cutout flag");
  System.out.println("16 name-policy cases and 2 actual packed-material flag checks passed");
 }
}
