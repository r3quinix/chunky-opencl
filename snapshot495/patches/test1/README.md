# ChunkyCL 0.3.1 snapshot495 test1
Experimental local patch of the user-supplied OpenCL 0.3.0 JAR, upstream https://github.com/chunky-dev/chunky-opencl (GPL-3.0). Original author: ThatRedox. See upstream for original source and license. This package contains the new helper source and reproducible patch tool, not a full upstream source checkout.

## Change
For CPU-generated camera rays only, after subtracting scene origin, call the exact snapshot's `ParallelProjector.fixRay(ray, scene)` if projection is PARALLEL, before converting to floats and uploading rays. This mirrors `Scene.rayTrace` in the supplied Chunky core. All OpenCL kernels and existing native libraries are unchanged. Plugin metadata labels this a snapshot 495 experiment.

## Rebuild
With JDK 21 (tested) and Python 3, run:
`python3 build.py /path/to/chunky-opencl-0.3.0.jar /path/to/chunky-core-2.5.0-SNAPSHOT.495.g5acb6c2.jar /path/to/output.jar`
The patcher checks the original class hash and exact insertion count. The new helper is compiled for Java 17 against the supplied core. No special JVM flags are required to run the patched plugin; the build tool alone uses the JDK's internal ASM.

## Verification and limitations
Helper compilation, class disassembly and JAR integrity/content comparison passed. No GPU/OpenCL runtime test was performed (no device in the build environment). No claim that this resolves all grey-screen cases, nor that perspective rendering is fixed. Use a fresh render and compare CPU, GPU preview and GPU path tracer with the same camera. Keep the original JAR outside the plugin folder for rollback.
