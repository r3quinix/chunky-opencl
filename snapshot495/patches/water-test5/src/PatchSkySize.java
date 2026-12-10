import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;
public class PatchSkySize {
 public static void main(String[] args)throws Exception{
  ClassNode cn=new ClassNode();new ClassReader(Files.readAllBytes(Path.of(args[0]))).accept(cn,0);
  if(!cn.name.endsWith("/ClSky"))throw new IllegalStateException("Wrong input");
  int count=0;for(MethodNode m:cn.methods)if(m.name.equals("<init>"))for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof LdcInsnNode l && Long.valueOf(4117L*4).equals(l.cst)){l.cst=4L*(4119+128*128*3);count++;}
  if(count!=1)throw new IllegalStateException("Unexpected buffer size hooks: "+count);
  ClassWriter w=new ClassWriter(0);cn.accept(w);Files.write(Path.of(args[1]),w.toByteArray());
 }
}
