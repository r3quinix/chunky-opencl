import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;
public class PatchWater {
    static final String ABS="dev/thatredox/chunkynative/common/export/AbstractSceneLoader";
    static final String CL="dev/thatredox/chunkynative/opencl/renderer/ClSceneLoader";
    static final String HELPER="dev/thatredox/chunkynative/common/export/WaterExport";
    static final String SCENE="Lse/llbit/chunky/renderer/scene/Scene;";
    static final String ARGS="[II[ILdev/thatredox/chunkynative/common/export/ResourcePalette;";
    public static void main(String[] args) throws Exception {
        ClassReader cr=new ClassReader(Files.readAllBytes(Path.of(args[0])));
        String name=cr.getClassName();
        if (!name.equals(ABS)&&!name.equals(CL)) throw new IllegalArgumentException(name);
        ClassWriter cw=new ClassWriter(cr,ClassWriter.COMPUTE_MAXS);
        int[] n={0};
        cr.accept(new ClassVisitor(Opcodes.ASM8,cw) {
            @Override public MethodVisitor visitMethod(int access,String method,String desc,String signature,String[] exceptions) {
                MethodVisitor mv=super.visitMethod(access,method,desc,signature,exceptions);
                if (name.equals(ABS)&&method.equals("load")&&desc.equals("(ILse/llbit/chunky/renderer/ResetReason;"+SCENE+")Z")) {
                    return new MethodVisitor(Opcodes.ASM8,mv) {
                        @Override public void visitMethodInsn(int op,String owner,String m,String d,boolean itf) {
                            if (op==Opcodes.INVOKEVIRTUAL&&owner.equals(ABS)&&m.equals("loadOctree")&&d.equals("("+ARGS+")Z")) {
                                super.visitVarInsn(Opcodes.ALOAD,3);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC,HELPER,"load","(L"+ABS+";"+ARGS+SCENE+")Z",false); n[0]++;
                            } else super.visitMethodInsn(op,owner,m,d,itf);
                        }
                    };
                }
                if (name.equals(CL)&&method.equals("loadOctree")&&desc.equals("("+ARGS+")Z")) {
                    return new MethodVisitor(Opcodes.ASM8,mv) {
                        @Override public void visitVarInsn(int op,int v) {
                            if(op==Opcodes.ASTORE&&v==5) {
                                super.visitVarInsn(Opcodes.ILOAD,2);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC,HELPER,"pack","([II)[I",false); n[0]++;
                            }
                            super.visitVarInsn(op,v);
                        }
                    };
                }
                return mv;
            }
        },0);
        if(n[0]!=1) throw new IllegalStateException(name+" hooks: "+n[0]);
        Files.write(Path.of(args[1]),cw.toByteArray());
        System.out.println(name+": inserted one hook");
    }
}
