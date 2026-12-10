# ChunkyCL 0.3.1 snapshot495 test2
Experimental local compatibility patch, based on ChunkyCL 0.3.0 (ThatRedox and contributors), GPLv3. Original project and complete upstream source: https://github.com/chunky-dev/chunky-opencl. This archive contains changed source and a reproducible patcher for the supplied binary, not a full upstream checkout. See LICENSE.

Retains test1's Java parallel-ray correction and replaces kernel/octree.h with an experimental float32-stable slab entry and absolute-distance leaf traversal. The scaled probe avoids rounding back onto the upper octree boundary; the increased iteration budget permits more than 256 leaf crossings. No changes to water, tint, shading, Java scene export, or other kernels. The revised traversal applies to both preview and path tracing, including perspective. Very near voxel corners or extremely large coordinates can still have precision issues; visual equivalence and performance are not established.

## Build
With Python 3 and JDK 21, run:
`python3 build.py ORIGINAL_PLUGIN.jar CHUNKY_CORE.jar OUTPUT.jar`
The test1 patcher verifies the original camera class hash, compiles the helper and inserts one call. Test2 modifies the kernel resource and plugin metadata. Inputs remain unchanged.

## Verification
- Both kernel entrypoints syntax checked with clang OpenCL 1.2 and -Werror (the loader strips the editor-only opencl.h include).
- Python/Numpy float32 regression model: 7 synthetic traversal checks and upper-boundary rounding demonstration (`python3 test_traversal.py`). This is a model, not GPU execution.
- JAR CRC and content comparison passed: only octree.h and plugin.json differ from test1.
- OpenCL loader detected zero platforms in build environment. No live GPU test, visual comparison or performance benchmark.

## Test
Remove all previous OpenCL plugin JARs from the active plugins directory, install test2 and restart Chunky. Compare same scene and camera in CPU and GPU modes. Reset old accumulation, do not resume grey samples. Water remains unsupported and dry foliage warning remains. To roll back, restore test1 or original plugin.
