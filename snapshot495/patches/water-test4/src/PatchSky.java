import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;
public class PatchSky {
    public static void main(String[] args)throws Exception {
        ClassNode cn=new ClassNode(); new ClassReader(Files.readAllBytes(Path.of(args[0]))).accept(cn,0);
        int count=0;
        for(MethodNode m:cn.methods) {
            if(cn.name.endsWith("/ClSky") && m.name.equals("<init>")) {
                for(AbstractInsnNode n:m.instructions.toArray()) if(n instanceof LdcInsnNode l && Long.valueOf(4).equals(l.cst)) {
                    AbstractInsnNode end=n.getNext();
                    while(end!=null && !(end instanceof MethodInsnNode mi && mi.owner.equals("org/jocl/Pointer") && mi.name.equals("to") && mi.desc.equals("([F)Lorg/jocl/Pointer;"))) end=end.getNext();
                    if(end==null)throw new IllegalStateException("no pointer");
                    // Replace size and array creation, keeping the original Pointer.to invocation.
                    InsnList r=new InsnList();r.add(new LdcInsnNode(4L*(13+4096+8)));r.add(new VarInsnNode(Opcodes.ALOAD,1));r.add(new MethodInsnNode(Opcodes.INVOKESTATIC,"dev/thatredox/chunkynative/opencl/renderer/scene/SkyExtras","pack","(Lse/llbit/chunky/renderer/scene/Scene;)[F",false));
                    m.instructions.insertBefore(n,r);
                    for(AbstractInsnNode p=n;p!=end;){AbstractInsnNode next=p.getNext();m.instructions.remove(p);p=next;}
                    count++;break;
                }
            }
            if(cn.name.endsWith("/ClSceneLoader") && m.name.equals("load")) {
                for(AbstractInsnNode n:m.instructions.toArray()) if(n instanceof MethodInsnNode mi && mi.owner.endsWith("/SkyState") && mi.name.equals("equals")) {
                    InsnList r=new InsnList();r.add(new InsnNode(Opcodes.POP));r.add(new InsnNode(Opcodes.ICONST_0));m.instructions.insert(n,r);count++;
                }
            }
        }
        if(count!=1)throw new IllegalStateException(cn.name+" hooks="+count);
        ClassWriter cw=new ClassWriter(ClassWriter.COMPUTE_MAXS);cn.accept(cw);Files.write(Path.of(args[1]),cw.toByteArray());
    }
}
