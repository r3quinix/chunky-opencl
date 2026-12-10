package dev.thatredox.chunkynative.common.export;

import java.util.Arrays;
import se.llbit.chunky.renderer.scene.Scene;
import se.llbit.chunky.block.Block;
import se.llbit.math.Octree;
import se.llbit.math.Vector3;
import se.llbit.log.Log;

/** Export a second, independent occupancy tree. Offsets are relative to each tree's base. */
public final class WaterExport {
    private static final ThreadLocal<Scene> ACTIVE = new ThreadLocal<>();
    public static boolean load(AbstractSceneLoader loader, int[] solid, int depth, int[] map, ResourcePalette<dev.thatredox.chunkynative.common.export.primitives.PackedBlock> palette, Scene scene) {
        Scene old = ACTIVE.get();
        ACTIVE.set(scene);
        try { return loader.loadOctree(solid, depth, map, palette); }
        finally { if (old == null) ACTIVE.remove(); else ACTIVE.set(old); }
    }
    private static final int HEADER = 7;
    private static final class Builder {
        int[] data = new int[1024];
        int size = 1;
        int reserve() {
            int at = size;
            size = Math.addExact(size, 8);
            if (size > data.length) data = Arrays.copyOf(data, Math.max(size, Math.addExact(data.length, data.length/2)));
            return at;
        }
        void fill(Octree.OctreeImplementation tree, Octree.NodeId node, boolean[] wet, int at, int depth) {
            if (!tree.isBranch(node)) {
                int id = tree.getType(node);
                data[at] = id >= 0 && id < wet.length && wet[id] ? -1 : 0;
                return;
            }
            if (depth <= 0) throw new IllegalStateException("Invalid water octree depth");
            int children = reserve();
            data[at] = children;
            for (int i=0;i<8;i++) fill(tree, tree.getChild(node,i),wet,children+i,depth-1);
            // Merge identical leaf children (all dry or all water); preserve internal offsets.
            int first = data[children];
            if (first <= 0) {
                boolean same = true;
                for (int i=1;i<8;i++) same &= data[children+i] == first;
                if (same) { data[at] = first; size = children; }
            }
        }
    }
    private static float finite(double v, double fallback, double min, double max) {
        return (float)Math.max(min, Math.min(max, Double.isFinite(v)?v:fallback));
    }
    public static int[] combine(int[] solid, int[] water, int waterLength, int depth, float opacity, float visibility, float red, float green, float blue) {
        int offset = Math.addExact(HEADER,solid.length);
        int[] all = new int[Math.addExact(offset,waterLength)];
        all[0] = offset; all[1] = depth;
        all[2] = Float.floatToIntBits(opacity); all[3] = Float.floatToIntBits(visibility);
        all[4] = Float.floatToIntBits(red); all[5] = Float.floatToIntBits(green); all[6] = Float.floatToIntBits(blue);
        System.arraycopy(solid,0,all,HEADER,solid.length);
        System.arraycopy(water,0,all,offset,waterLength);
        return all;
    }
    public static int[] encode(Octree.OctreeImplementation tree, boolean[] wet) {
        Builder b = new Builder();
        b.fill(tree,tree.getRoot(),wet,0,tree.getDepth());
        return Arrays.copyOf(b.data,b.size);
    }
    public static int[] pack(int[] solid, int depth) {
        Scene scene = ACTIVE.get();
        if (scene == null) throw new IllegalStateException("Water exporter called without scene context");
        Octree.OctreeImplementation tree = scene.getWaterOctree().getImplementation();
        if (tree.getDepth() != depth) throw new IllegalStateException("Water and solid octree depth differ");
        java.util.List<Block> blocks = scene.getPalette().getPalette();
        boolean[] wet = new boolean[blocks.size()];
        for (int i=0;i<wet.length;i++) wet[i] = blocks.get(i).isWater();
        int[] water = encode(tree,wet);
        // Default colour is an experimental linear-space blue-green, not biome tint.
        Vector3 c = scene.getUseCustomWaterColor() ? scene.getWaterColor() : new Vector3(.035,.16,.24);
        float opacity = finite(scene.getWaterOpacity(),.42,0,1);
        float visibility = finite(scene.getWaterVisibility(),9,.01,10000);
        Log.info("ChunkyCL water test: exported " + water.length + " water tree entries, depth " + depth + ", opacity " + opacity + ", visibility " + visibility);
        return combine(solid,water,water.length,depth,opacity,visibility,finite(c.x,.035,0,1),finite(c.y,.16,0,1),finite(c.z,.24,0,1));
    }
}
