package dev.thatredox.chunkynative.opencl.renderer.scene;
import se.llbit.chunky.renderer.scene.Scene;
import se.llbit.log.Log;
/** Horizontal biome atlas sampled at the uppermost occupied voxel, not a full 3D biome volume. */
public final class BiomeTint {
    public static final int BASE=4119+128*128*3, DATA=BASE+8, LENGTH=DATA+128*128*12;
    public static int index(int x,int z,int type) {return DATA+12*(z*128+x)+3*(type-1);}
    public static int center(int cell,int size) {return (int)(((2L*cell+1)*size)/256);}
    public static float component(float v,float fallback) {return Float.isFinite(v)?Math.max(0,Math.min(1,v)):fallback;}
    public static void pack(Scene scene,float[] out) {
        var tree=scene.getWorldOctree().getImplementation(); int depth=tree.getDepth();
        if(depth<0||depth>30)throw new IllegalStateException("Unexpected world octree depth");
        int size=1<<depth;out[BASE]=size;
        var sun=scene.sun();var em=sun.getEmittance();out[BASE+1]=(float)em.x;out[BASE+2]=(float)em.y;out[BASE+3]=(float)em.z;
        out[BASE+4]=(float)Math.cos(sun.getSunRadius());
        out[BASE+5]=scene.getSunSamplingStrategy()==se.llbit.chunky.renderer.SunSamplingStrategy.FAST?1:0;
        out[BASE+6]=scene.getSunSamplingStrategy()==se.llbit.chunky.renderer.SunSamplingStrategy.NON_LUMINOUS?1:0;
        var blocks=scene.getPalette().getPalette();boolean[] solid=new boolean[blocks.size()];
        for(int i=0;i<solid.length;i++)solid[i]=i!=scene.getPalette().airId&&!blocks.get(i).invisible;
        int populated=0;
        for(int z=0;z<128;z++)for(int x=0;x<128;x++){
            int px=center(x,size),pz=center(z,size);
            int y=WaterTint.top(tree,tree.getRoot(),solid,depth,0,px,pz);
            if(y>=0)populated++;else y=0;
            float[][] colors={scene.getFoliageColor(px,y,pz),scene.getGrassColor(px,y,pz),scene.getWaterColor(px,y,pz),scene.getDryFoliageColor(px,y,pz)};
            for(int type=1;type<=4;type++)for(int c=0;c<3;c++)out[index(x,z,type)+c]=component(colors[type-1][c],1);
        }
        Log.info("ChunkyCL biome tint: "+populated+" sampled occupied columns; FAST sun="+(out[BASE+5]>0));
    }
}
