import se.llbit.chunky.resources.BitmapImage;
import se.llbit.chunky.resources.Texture;
import dev.thatredox.chunkynative.opencl.renderer.export.textureexporter.DefaultTextureExporter;
public class TestTextureAlpha {
 public static void main(String[] args){
  BitmapImage bitmap=new BitmapImage(3,1);
  bitmap.setPixel(0,0,0x00ffffff); bitmap.setPixel(1,0,0x80ff2211); bitmap.setPixel(2,0,0xff112233);
  Texture tex=new Texture(bitmap);
  byte[] data=new DefaultTextureExporter(tex).getTexture();
  if((data[3]&255)!=0||Math.abs((data[7]&255)-128)>1||(data[11]&255)!=255) throw new AssertionError("Texture alpha not preserved");
  System.out.println("Actual Chunky Texture -> OpenCL exporter preserves transparent, stained and opaque alpha");
 }
}
