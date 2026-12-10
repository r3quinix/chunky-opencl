# Chunky OpenCL 0.3.9 – Glass Test 1
Experimental incremental patch to 0.3.8-snapshot495-lighting-test2, targeting Chunky core 2.5.0-SNAPSHOT.495.g5acb6c2.

## Build and test
With JDK 17+ (tested with 21), Python 3, Clang/Clang++ and unzip:
```
python3 build.py /path/to/chunky-opencl-0.3.8-snapshot495-lighting-test2.jar /path/to/chunky-core-2.5.0-SNAPSHOT.495.g5acb6c2.jar /path/to/chunky-opencl-0.3.9-snapshot495-glass-test1.jar
bash test.sh /path/to/chunky-core-2.5.0-SNAPSHOT.495.g5acb6c2.jar /path/to/chunky-opencl-0.3.9-snapshot495-glass-test1.jar
```
The build verifies exact input hashes. The previous patch source archive is bundled for provenance and reproducibility. Upstream original plugin licensing is preserved; see LICENSE. This patch does not change Chunky itself.

## Changes
- Use partial-alpha surface opacity for stochastic diffuse vs straight-through coloured transmission after the existing metal/specular branches. Keep fully opaque textures opaque and fully transparent texture cutouts skipped. Correct packed constant alpha scaling and do not multiply opacity by a constant RGB tint's alpha.
- Respect the scene's fancierTranslucency and transmissivityCap via two appended scene buffer values. Use the CPU-inspired diffuse probability and transmission tint formula, but clamp each colour channel instead of the CPU renderer's more elaborate cap redistribution.
- Step through the transmitted side of the surface. Reject behind-origin full-block entry intersections so rays inside glass can continue to subsequent geometry.
- Filter direct sunlight through partially transparent surfaces. Use CPU-inspired alpha/RGB shadow attenuation, retain opaque/cloud blockers and segment water attenuation.
- Deterministic layered preview, including transparent surfaces in water reflections. No change to the water optical model, sky precision or previous camera fixes.

## Verification
Build compiled against the supplied core. OpenCL 1.2 syntax check, sky direction/HDR tests, actual PackedOctree water tint tests, biome atlas tests, 65,536 cloud mask cell comparison, 2,500 reference noise samples and previous geometry/lighting tests passed. New tests: 10 host-native material/ray advance cases, 3 actual octree and full-block intersection cases using packed constant colours (no real image atlas). JAR integrity passed. The optional TestTextureAlpha.java is included but could not be executed here because the core Texture class requires Apache Commons Math3 (FastMath), absent from supplied JARs. Source bytecode inspection shows the default texture exporter writes the RGBA alpha channel. No live GPU execution, real texture atlas integration, or visual testing was possible here.

## Limitations
Not a full dielectric implementation: transmission stays straight, no IOR transitions, exact glass Fresnel or caustics. Contiguous glass and panes can differ from CPU due to geometry/material-boundary handling and per-hit attenuation. Any partial-alpha texture can take the transmission path, so test vegetation and other cutout textures for regression. Preview and shadow paths limit transparent intersections to 64. Full render transmission uses existing ray depth budget. Direct shadows approximate the CPU algorithm and may differ in strict sun strategies. No denoising added.
