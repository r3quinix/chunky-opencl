import se.llbit.math.SimplexNoise;
import java.lang.reflect.*;
import java.util.*;
public class NoiseReference {
 public static void main(String[] args)throws Exception {
  if(args.length>0 && args[0].equals("tables")) {
   Field p=SimplexNoise.class.getDeclaredField("perm"),g=SimplexNoise.class.getDeclaredField("grad3lut");p.setAccessible(true);g.setAccessible(true);
   int[] perm=(int[])p.get(null);float[][] grad=(float[][])g.get(null);
   System.out.println("static NOISE_CONSTANT int noisePerm[256]={"+String.join(",",Arrays.stream(perm).limit(256).mapToObj(Integer::toString).toList())+"};");
   System.out.print("static NOISE_CONSTANT int noiseGrad[16][3]={");for(float[] v:grad)System.out.printf(Locale.ROOT,"{%d,%d,%d},",(int)v[0],(int)v[1],(int)v[2]);System.out.println("};");return;
  }
  Random r=new Random(495);SimplexNoise n=new SimplexNoise();
  for(int i=0;i<2500;i++){float x=(r.nextFloat()-.5f)*1500,y=(r.nextFloat()-.5f)*1500,z=(r.nextFloat()-.5f)*12;n.calculate(x,y,z);System.out.printf(Locale.ROOT,"%.9g %.9g %.9g %.9g %.9g %.9g%n",x,y,z,n.ddx,n.ddy,n.ddz);}
 }
}
