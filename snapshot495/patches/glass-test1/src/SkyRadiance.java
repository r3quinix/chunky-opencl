package dev.thatredox.chunkynative.opencl.renderer.scene;
import se.llbit.math.Ray;
import se.llbit.chunky.renderer.scene.sky.Sky;
/** Raw linear sky texture, without sun disk or scene exposure/lighting multipliers. */
public final class SkyRadiance {
    public static float component(double value) { return Double.isFinite(value) && value>0 ? (float)Math.min(value,Float.MAX_VALUE) : 0f; }
    public static float scale(double exposure,double modifier) {return component(exposure*modifier);}
    public static void direction(se.llbit.math.Vector3 direction,int x,int y,int n) {
        double theta=(x+.5)/n*(2*Math.PI), phi=(y+.5)/n*Math.PI-Math.PI/2;
        double r=Math.cos(phi);direction.set(Math.cos(theta)*r,Math.sin(phi),Math.sin(theta)*r);
    }
    public static float[] texture(Sky sky,int n) {
        float[] data=new float[Math.multiplyExact(4,Math.multiplyExact(n,n))];Ray ray=new Ray();
        for(int y=0;y<n;y++)for(int x=0;x<n;x++) {
            direction(ray.d,x,y,n);sky.getSkyDiffuseColorInner(ray);int i=4*(y*n+x);
            data[i]=component(ray.color.x);data[i+1]=component(ray.color.y);data[i+2]=component(ray.color.z);data[i+3]=1;
        }
        return data;
    }
}
