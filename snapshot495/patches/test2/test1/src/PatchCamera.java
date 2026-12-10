import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;

/** Reproducible, narrow bytecode patch for the uploaded OpenCL 0.3.0 class. */
public class PatchCamera {
    private static final String OWNER = "dev/thatredox/chunkynative/opencl/renderer/scene/ClCamera";
    private static final String SCENE = "Lse/llbit/chunky/renderer/scene/Scene;";
    public static void main(String[] args) throws Exception {
        byte[] input = Files.readAllBytes(Path.of(args[0]));
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(OWNER)) throw new IllegalArgumentException("Wrong class");
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] inserted = {0};
        reader.accept(new ClassVisitor(Opcodes.ASM8, writer) {
            @Override public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                MethodVisitor mv = super.visitMethod(access, name, desc, signature, exceptions);
                if (!name.equals("lambda$generate$0") || !desc.equals("(ZIILse/llbit/chunky/renderer/scene/Camera;DD[FI)V")) return mv;
                return new MethodVisitor(Opcodes.ASM8, mv) {
                    @Override public void visitMethodInsn(int opcode, String owner, String method, String descriptor, boolean itf) {
                        super.visitMethodInsn(opcode, owner, method, descriptor, itf);
                        if (opcode == Opcodes.INVOKEVIRTUAL && owner.equals("se/llbit/math/Vector3") && method.equals("sub") && descriptor.equals("(Lse/llbit/math/Vector3i;)V")) {
                            super.visitVarInsn(Opcodes.ALOAD, 4); // camera
                            super.visitVarInsn(Opcodes.ALOAD, 11); // ray, already in octree-local coordinates
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitFieldInsn(Opcodes.GETFIELD, OWNER, "scene", SCENE);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "dev/thatredox/chunkynative/opencl/renderer/scene/Snapshot495CameraFix", "fix", "(Lse/llbit/chunky/renderer/scene/Camera;Lse/llbit/math/Ray;" + SCENE + ")V", false);
                            inserted[0]++;
                        }
                    }
                };
            }
        }, 0);
        if (inserted[0] != 1) throw new IllegalStateException("Expected exactly one insertion, got " + inserted[0]);
        Files.write(Path.of(args[1]), writer.toByteArray());
        System.out.println("Inserted one parallel ray fix, immediately after world-origin subtraction.");
    }
}
