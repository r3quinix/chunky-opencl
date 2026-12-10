package dev.thatredox.chunkynative.common.export.primitives;
import se.llbit.chunky.world.Material;
import java.util.Set;
/** Vegetation uses binary cutouts, not glass-like transmission. */
public final class CutoutPolicy {
    private static final Set<String> PLANTS=Set.of("grass","short_grass","tall_grass","fern","large_fern","dead_bush","bush","firefly_bush","vine","glow_lichen","hanging_roots","roots","moss_carpet","pale_moss_carpet","lily_pad","kelp","kelp_plant","seagrass","tall_seagrass","sugar_cane","bamboo","bamboo_sapling","wheat","carrots","potatoes","beetroots","nether_wart","sweet_berry_bush","pink_petals","wildflowers","leaf_litter","dandelion","poppy","blue_orchid","allium","azure_bluet","oxeye_daisy","cornflower","lily_of_the_valley","wither_rose","sunflower","lilac","rose_bush","peony","torchflower","pitcher_plant","pitcher_crop","cactus_flower","spore_blossom","cave_vines","cave_vines_plant","weeping_vines","weeping_vines_plant","twisting_vines","twisting_vines_plant","small_dripleaf","big_dripleaf","big_dripleaf_stem","red_mushroom","brown_mushroom","crimson_fungus","warped_fungus","nether_sprouts","crimson_roots","warped_roots","pale_hanging_moss","closed_eyeblossom","open_eyeblossom","azalea","flowering_azalea");
    public static boolean isVegetation(Material material) { return material!=null && isVegetationName(material.name); }
    public static boolean isVegetationName(String name) {
        if(name==null)return false;
        String n=name.substring(name.lastIndexOf(':')+1);
        return n.endsWith("_leaves") || n.endsWith("_sapling") || n.endsWith("_tulip") || PLANTS.contains(n);
    }
}
