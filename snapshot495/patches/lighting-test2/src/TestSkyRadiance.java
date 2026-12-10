import dev.thatredox.chunkynative.opencl.renderer.scene.SkyRadiance;
import se.llbit.math.Vector3;
public class TestSkyRadiance {
    static void check(boolean b,String desc){if(!b)throw new AssertionError(desc);}
    static void near(double a,double b,String desc){check(Math.abs(a-b)<1e-6,desc);}
    public static void main(String[] args){
        near(SkyRadiance.scale(1,1),1,"Cabot sky scale independent of sun");
        near(SkyRadiance.scale(2,.4),.8,"independent light multiplier");
        near(SkyRadiance.scale(2,.7),1.4,"independent apparent multiplier");
        near(SkyRadiance.component(2.75),2.75,"HDR preserved");
        near(SkyRadiance.component(.000123),.000123,"sub-byte precision preserved");
        check(SkyRadiance.component(Double.NaN)==0 && SkyRadiance.component(-1)==0 && SkyRadiance.component(Double.POSITIVE_INFINITY)==0,"invalid channels");
        // SkyRadiance.direction uses the actual core Vector3 class.
        Vector3 r=new Vector3(); int n=128;
        for(int y=0;y<n;y++) for(int x=0;x<n;x++){
            SkyRadiance.direction(r,x,y,n);
            near(r.x*r.x+r.y*r.y+r.z*r.z,1,"unit direction");
            double u=Math.atan2(r.z,r.x)/(2*Math.PI); if(u<0)u+=1;
            double v=(Math.asin(r.y)+Math.PI/2)/Math.PI;
            near(u,(x+.5)/n,"texel center longitude"); near(v,(y+.5)/n,"texel center latitude");
        }
        System.out.println("Sky radiance checks passed: HDR, independent exposure factors and 16384 camera-direction round trips");
    }
}
