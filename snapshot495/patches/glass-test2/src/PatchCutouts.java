import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;
public class PatchCutouts {
 public static void main(String[] args)throws Exception {
  ClassNode c=new ClassNode(); new ClassReader(Files.readAllBytes(Path.of(args[0]))).accept(c,0);
  String expected="dev/thatredox/chunkynative/common/export/primitives/PackedMaterial";
  if(!c.name.equals(expected))throw new IllegalStateException(c.name);
  c.fields.add(new FieldNode(Opcodes.ACC_PRIVATE,"vegetationCutout","Z",null,null));
  int ctor=0,pack=0;
  for(MethodNode m:c.methods){
   if(m.name.equals("<init>") && (m.desc.startsWith("(Lse/llbit/chunky/resources/Texture;Lse/llbit/chunky/model/Tint;Lse/llbit/chunky/world/Material;") || m.desc.startsWith("(Lse/llbit/chunky/world/Material;Lse/llbit/chunky/model/Tint;"))){
    int slot=m.desc.startsWith("(Lse/llbit/chunky/world/Material;")?1:3;
    for(AbstractInsnNode n:m.instructions.toArray())if(n.getOpcode()==Opcodes.RETURN){
     InsnList ins=new InsnList();ins.add(new VarInsnNode(Opcodes.ALOAD,0));ins.add(new VarInsnNode(Opcodes.ALOAD,slot));
     ins.add(new MethodInsnNode(Opcodes.INVOKESTATIC,"dev/thatredox/chunkynative/common/export/primitives/CutoutPolicy","isVegetation","(Lse/llbit/chunky/world/Material;)Z",false));
     ins.add(new FieldInsnNode(Opcodes.PUTFIELD,c.name,"vegetationCutout","Z"));m.instructions.insertBefore(n,ins);ctor++;
    }
   }
   if(m.name.equals("pack"))for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode call && call.owner.equals("it/unimi/dsi/fastutil/ints/IntArrayList") && call.name.equals("add")&&call.desc.equals("(I)Z")){
    InsnList ins=new InsnList();ins.add(new VarInsnNode(Opcodes.ALOAD,0));ins.add(new FieldInsnNode(Opcodes.GETFIELD,c.name,"vegetationCutout","Z"));ins.add(new InsnNode(Opcodes.ICONST_3));ins.add(new InsnNode(Opcodes.ISHL));ins.add(new InsnNode(Opcodes.IOR));m.instructions.insertBefore(n,ins);pack++;break;
   }
  }
  if(ctor!=2||pack!=1)throw new IllegalStateException("hooks "+ctor+"/"+pack);
  ClassWriter w=new ClassWriter(ClassWriter.COMPUTE_MAXS);c.accept(w);Files.write(Path.of(args[1]),w.toByteArray());
 }
}
