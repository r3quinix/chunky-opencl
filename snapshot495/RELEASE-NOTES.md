# Chunky OpenCL 0.4.0 — snapshot 495 local release

Released from the user-tested 0.4.0 RC2 binary. Only `plugin.json` differs from RC2. This is an unofficial local modification of ThatRedox / chunky-dev's OpenCL Plugin 0.3.0 (GPL-3.0), not an official upstream release. Target: Chunky `2.5.0-SNAPSHOT.495.g5acb6c2`.

## Installation

1. Close Chunky and its launcher. Back up the active RC2 JAR outside the active plugins directory.
2. Copy `chunky-opencl-0.4.0-snapshot495.jar` into the active plugins directory. Keep only one OpenCL plugin version active.
3. Launch Chunky normally. Enable the plugin in the launcher if necessary. Select the OpenCL renderer. Reset accumulated samples if changing renderer or scene.
4. For optional denoising, install a compatible OIDN Linux distribution separately. Open Denoising, select the executable and device, set strength, test installation and save settings. Existing RC2 settings remain compatible. Pause or complete a render before exporting. Use ordinary PNG for a transparent sky; OIDN export is opaque RGB.

## Changes since upstream 0.3.0

- Snapshot-specific camera and octree fixes for parallel and perspective projections.
- Water occupancy, attenuation, reflections, Simplex wave normals and approximate biome water colours.
- Cloud rendering, reflections and shadows; scene vegetation colours, including dry foliage tint; direct sunlight sampling and floating-point sky textures with corrected indirect lighting.
- Straight-through coloured transmission for glass, with vegetation cutouts kept separate.
- Optional HDR colour-only OIDN PNG export before tone mapping, with persistent controls, device selection, installation test, blending and diagnostics. Original samples are retained.

## Validation

User reported all eight RC2 acceptance tests good on the local desktop: interface, discovery, device selection, test installation, settings persistence, direct export, low-SPP denoising and normal rendering. Denoising effect visible at 32 SPP. Earlier tests reported A3 rendering and very close CPU/GPU visual appearance on Cabot 1, with water, clouds, vegetation and glass improved. These are scene- and machine-specific observations, not a cross-platform certification.

Release promotion verified all 172 non-metadata ZIP entries byte-for-byte unchanged from RC2. Final JAR integrity and RC2 HDR/configuration test suite passed using test substitute denoiser processes. No live GPU or OIDN execution in the build environment. No new executable code is included.

## Known limitations

Snapshot 495 only; other versions untested. Water geometry, biome atlas and lighting are approximations, not exact CPU equivalence. Full optical refraction/caustics not implemented. Denoising uses HDR colour only, no albedo or normals. A3 export may need extra Java heap and native memory. Comparative speed, VRAM and quality-versus-time still unmeasured. See the RC2 source README for details.

## Source history

The accompanying source bundle contains the historical patch archives (including original build scripts, tests, and GPL license), plus a metadata-only promotion script. It is not yet a clean standalone upstream source fork. Historical build scripts may require exact intermediate JARs and original core/plugin binaries; the complete from-scratch chain was not rerun for this release. A future source-native consolidation should be reviewed and tested separately before public distribution. Upstream project: https://github.com/chunky-dev/chunky-opencl.
