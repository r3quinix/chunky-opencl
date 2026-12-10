import dev.thatredox.chunkynative.opencl.renderer.scene.SkyExtras;
import se.llbit.chunky.renderer.scene.Scene;
import se.llbit.chunky.renderer.WaterShadingStrategy;
import se.llbit.chunky.world.Clouds;
public class TestSkyExtras {
    static void require(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        Scene s=new Scene(); s.getOrigin().set(3760,50,-240); s.sky().setCloudSize(13.468); s.sky().setCloudXOffset(117.355);s.sky().setCloudYOffset(121.806);s.sky().setCloudZOffset(-129.742);s.sky().setCloudsEnabled(true);
        Clouds.reset(); Clouds.setCloud(0,0,1);Clouds.setCloud(15,0,1);Clouds.setCloud(255,255,1);
        s.sun().setApparentBrightness(1.25); s.sun().setEnableTextureModification(false);
        float[] a=SkyExtras.pack(s); require(a.length==4109); require(a[1]==1); require(Math.abs(a[4]-71.806)<0.001); require(a[13]==32769); require(a[4108]==32768); require(a[14]==0);require(Math.abs(a[6]-10*Math.pow(1.25,2.2))<0.001);
        s.sky().setCloudsEnabled(false); s.setWaterShadingStrategy(WaterShadingStrategy.STILL); a=SkyExtras.pack(s);require(a[1]==0);require(a[13]==0);require(a[11]==0);System.out.println("SkyExtras: actual Chunky Scene, cloud bitmask boundaries, origin conversion, apparent radiance, disabled clouds and still water passed");
    }
}
