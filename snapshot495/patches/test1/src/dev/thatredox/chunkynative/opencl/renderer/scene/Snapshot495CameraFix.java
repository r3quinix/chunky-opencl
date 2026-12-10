package dev.thatredox.chunkynative.opencl.renderer.scene;

import se.llbit.chunky.renderer.projection.ParallelProjector;
import se.llbit.chunky.renderer.projection.ProjectionMode;
import se.llbit.chunky.renderer.scene.Camera;
import se.llbit.chunky.renderer.scene.Scene;
import se.llbit.math.Ray;

/** Apply the same parallel-ray adjustment as snapshot 495 Scene.rayTrace. */
public final class Snapshot495CameraFix {
    private Snapshot495CameraFix() {}
    public static void fix(Camera camera, Ray ray, Scene scene) {
        if (camera.getProjectionMode() == ProjectionMode.PARALLEL) {
            ParallelProjector.fixRay(ray, scene);
        }
    }
}
