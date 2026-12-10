# Chunky OpenCL 0.3.10 – Glass Test 2
Incremental experimental vegetation cutout fix, based on 0.3.9 Glass Test 1, for Chunky core 2.5.0-SNAPSHOT.495.g5acb6c2.

## Build and test
JDK 21, Python 3, Clang/Clang++, unzip. Exact base/core SHA256 checked by build.py.
```
python3 build.py /path/to/chunky-opencl-0.3.9-snapshot495-glass-test1.jar /path/to/chunky-core-2.5.0-SNAPSHOT.495.g5acb6c2.jar /path/to/chunky-opencl-0.3.10-snapshot495-glass-test2.jar
bash test.sh /path/to/chunky-core-2.5.0-SNAPSHOT.495.g5acb6c2.jar /path/to/chunky-opencl-0.3.10-snapshot495-glass-test2.jar
```

## Change
The previous general partial-alpha transmission branch can make vegetation texels behave like tinted glass. Restore pre-glass binary cutout behavior for named vegetation (including untinted leaves) and biome-tinted materials. Fully transparent texels still reject intersections; remaining vegetation texels are opaque. The new bit 3 in packed material flags is set for vegetation by both Material-aware PackedMaterial constructors; existing 6-int layout remains intact. Both AABB and quad model exporters use those constructors. Other material paths, including stained glass, retain the previous colored transmission. No sharpening, denoising, water/sky/camera changes.

## Verification
Java 21 build; 16 vegetation/non-vegetation name-policy tests and 2 packed flag/layout tests (actual patched bytecode, isolated test-only FastUtil IntArrayList stand-in, not included in output). 10 host-native material cutout/alpha tests on packed constant colors, 10 existing glass tests, 3 existing glass octree intersection tests, 25 existing host geometry/lighting tests and 2500 Java-reference Simplex comparisons passed. OpenCL 1.2 syntax and JAR integrity checks passed. No real atlas, full scene or GPU device integration validation; visual cause is a hypothesis until tested. Classification uses common block names and biome tint types; unusual modded materials and texture packs may differ. Restores old vegetation behavior rather than implementing physically accurate leaf scattering. Test-only stand-in is not an actual FastUtil integration test. Previous source ZIP included for provenance. Original license retained.
