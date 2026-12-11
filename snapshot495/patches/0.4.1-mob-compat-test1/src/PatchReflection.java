import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;

/** Patch only the two field lookup calls. Stack signature and all other code remain unchanged. */
public class PatchReflection {
    public static void main(String[] args) throws Exception {
        var reader = new ClassReader(Files.readAllBytes(Path.of(args[0])));
        var writer = new ClassWriter(reader, 0);
        int[] matches = {0};
        reader.accept(new ClassVisitor(Opcodes.ASM8, writer) {
            @Override public MethodVisitor visitMethod(int access,String name,String desc,String signature,String[] exceptions) {
                var target=super.visitMethod(access,name,desc,signature,exceptions);
                if(!name.equals("getFieldValue") && !name.equals("getFieldValueNullable")) return target;
                return new MethodVisitor(Opcodes.ASM8,target) {
                    @Override public void visitMethodInsn(int opcode,String owner,String method,String descriptor,boolean itf) {
                        if(opcode==Opcodes.INVOKEVIRTUAL && owner.equals("java/lang/Class") && method.equals("getDeclaredField") && descriptor.equals("(Ljava/lang/String;)Ljava/lang/reflect/Field;")) {
                            matches[0]++;
                            super.visitMethodInsn(Opcodes.INVOKESTATIC,"dev/thatredox/chunkynative/util/InheritedFields","find","(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/reflect/Field;",false);
                        } else super.visitMethodInsn(opcode,owner,method,descriptor,itf);
                    }
                };
            }
        },0);
        if(matches[0]!=2)throw new IllegalStateException("Expected exactly two reflection lookup sites; got "+matches[0]);
        Files.write(Path.of(args[1]),writer.toByteArray());
    }
}
