package dev.thatredox.chunkynative.opencl.renderer.scene;
import se.llbit.chunky.renderer.scene.Scene;
import se.llbit.chunky.resources.Texture;
import se.llbit.math.Octree;
import se.llbit.log.Log;
/** Bounded horizontal atlas of the uppermost water biome tint. Not a full 3-D biome volume. */
public final class WaterTint {
    public static int top(Octree.OctreeImplementation tree, Octree.NodeId node, boolean[] wet,int level,int baseY,int x,int z) {
        if(!tree.isBranch(node)) {
            int id=tree.getType(node);
            return id>=0 && id<wet.length && wet[id] ? baseY+(1<<level)-1 : -1;
        }
        if(level<=0) return -1;
        int bit=level-1, xz=(((x>>bit)&1)<<2)|((z>>bit)&1);
        int high=top(tree,tree.getChild(node,xz|2),wet,bit,baseY+(1<<bit),x,z);
        return high>=0?high:top(tree,tree.getChild(node,xz),wet,bit,baseY,x,z);
    }
    public static float channel(float biome,float tex,float fallback) {
        float v=biome*tex;
        return Float.isFinite(v)?Math.max(0,Math.min(1,v)):fallback;
    }
    public static void pack(Scene scene,float[] out) {
        var tree=scene.getWaterOctree().getImplementation();
        int depth=tree.getDepth(); if(depth<0||depth>30)throw new IllegalStateException("Unexpected water octree depth");
        int size=1<<depth;
        var blocks=scene.getPalette().getPalette(); boolean[] wet=new boolean[blocks.size()];
        for(int i=0;i<wet.length;i++)wet[i]=blocks.get(i).isWater();
        float[] tex=Texture.water.getAvgColorLinear();
        float[] base=scene.getWaterColor(0,0,0);
        float[] fallback={.035f,.16f,.24f};
        for(int c=0;c<3;c++)out[4114+c]=channel(base[c],tex[c],fallback[c]);
        out[4118]=size;
        int count=0;
        for(int z=0;z<SkyExtras.GRID;z++)for(int x=0;x<SkyExtras.GRID;x++){
            int px=(int)(((2L*x+1)*size)/(2L*SkyExtras.GRID));
            int pz=(int)(((2L*z+1)*size)/(2L*SkyExtras.GRID));
            int y=top(tree,tree.getRoot(),wet,depth,0,px,pz);
            float[] biome=y>=0?scene.getWaterColor(px,y,pz):base;
            if(y>=0)count++;
            int i=SkyExtras.TINT_START+3*(z*SkyExtras.GRID+x);
            for(int c=0;c<3;c++)out[i+c]=channel(biome[c],tex[c],out[4114+c]);
        }
        Log.info("ChunkyCL water tint: "+count+" sampled wet columns; specular="+out[4117]);
    }
}
