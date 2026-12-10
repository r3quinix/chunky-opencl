import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;
public class PatchClasses {
 public static void main(String[] args)throws Exception{
  ClassNode cn=new ClassNode();new ClassReader(Files.readAllBytes(Path.of(args[0]))).accept(cn,0);
  int count=0;
  if(cn.name.endsWith("/ClSky")){
   for(MethodNode m:cn.methods)if(m.name.equals("<init>"))for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof LdcInsnNode l && Long.valueOf(213084L).equals(l.cst)){l.cst=4L*(4119+128*128*3+8+128*128*12);count++;}
  }else if(cn.name.endsWith("/PackedMaterial")){
   for(MethodNode m:cn.methods)if(m.name.equals("getTint")){
    // Explicitly handle the new enum value before the original switch.
    InsnList ins=new InsnList();LabelNode next=new LabelNode();
    ins.add(new VarInsnNode(Opcodes.ALOAD,0));ins.add(new JumpInsnNode(Opcodes.IFNULL,next));
    ins.add(new VarInsnNode(Opcodes.ALOAD,0));ins.add(new FieldInsnNode(Opcodes.GETFIELD,"se/llbit/chunky/model/Tint","type","Lse/llbit/chunky/model/Tint$TintType;"));
    ins.add(new FieldInsnNode(Opcodes.GETSTATIC,"se/llbit/chunky/model/Tint$TintType","BIOME_DRY_FOLIAGE","Lse/llbit/chunky/model/Tint$TintType;"));
    ins.add(new JumpInsnNode(Opcodes.IF_ACMPNE,next));ins.add(new LdcInsnNode(4<<24));ins.add(new InsnNode(Opcodes.IRETURN));ins.add(next);ins.add(new FrameNode(Opcodes.F_SAME,0,null,0,null));
    m.instructions.insert(ins);count++;
   }
  }else throw new IllegalStateException("Wrong input");
  if(count!=1)throw new IllegalStateException("Unexpected hooks: "+count);
  ClassWriter w=new ClassWriter(ClassWriter.COMPUTE_MAXS);cn.accept(w);Files.write(Path.of(args[1]),w.toByteArray());
 }
}
