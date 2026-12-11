# Chunky OpenCL — snapshot 495 fork

Unofficial GPLv3 fork of [Chunky OpenCL](https://github.com/chunky-dev/chunky-opencl), originally by ThatRedox and contributors. GPU path tracing for Minecraft scenes using OpenCL 1.2+.

## Version 0.4.0 (snapshot 495)

The tested local release targets **Chunky `2.5.0-SNAPSHOT.495.g5acb6c2`**, originally based on the upstream 0.3.0 plugin JAR. Tested on Linux Mint with an RTX 4080. Other snapshots, platforms and devices are not yet validated. This is not an official upstream release.

Improvements include parallel and perspective camera fixes, robust octree traversal, water attenuation and reflections, Simplex waves, biome tints, clouds and shadows, floating-point sky radiance, direct sunlight sampling, coloured glass transmission and optional OIDN HDR export with persistent UI controls.

## Installation

- Obtain the snapshot-specific JAR (build instructions below). Close Chunky and remove/back up older OpenCL plugin JARs outside the active plugin directory.
- In the launcher, open Advanced Settings > Manage plugins, add the JAR and save. Start Chunky and select the ChunkyCL renderer in the render controls. Start fresh samples when changing renderer.
- On Linux ensure an OpenCL ICD loader and a working vendor driver are installed (e.g. `ocl-icd-libopencl1`, `clinfo` on Debian/Ubuntu/Mint). Check `clinfo` for your device. The NVIDIA driver must expose OpenCL.
- Optional: download the complete [OIDN distribution](https://github.com/RenderKit/oidn/releases), including its libraries. In the Denoising tab select the `oidnDenoise` executable, device (CPU/CUDA/automatic) and blend strength; test installation and save. Pause or complete the render, then choose Export denoised PNG. Ordinary PNG export remains unchanged. Denoising uses colour-only linear HDR and produces opaque RGB. Compare at 32 SPP and 100% strength to verify the effect; high-SPP results may differ little.

## Build and development

**The upstream Gradle source at the repository root is retained for reference; its build is not the tested 0.4.0 renderer.** The exact tested changes live under [`snapshot495/`](snapshot495/README.md) as readable staged patch sources, Java helpers, OpenCL kernels, tests and build scripts. The original upstream HEAD includes render-region changes that must be reconciled before replacing its native sources. Do not mix its kernel argument layout with the older 0.3.0 binary.

Use the verified patch build on the exact upstream 0.3.0 plugin and snapshot 495 core JAR:

```sh
python3 snapshot495/rebuild.py /path/to/chunky-opencl-0.3.0.jar /path/to/chunky-core-2.5.0-SNAPSHOT.495.g5acb6c2.jar /path/to/output.jar
```

See [build details](snapshot495/README.md), [release notes](snapshot495/RELEASE-NOTES.md), [benchmark protocol](snapshot495/BENCHMARK.md), [changelog](CHANGELOG.md) and [agent guidance](AGENTS.md). The rebuild checks archive-entry contents against the tested baseline; ZIP timestamps/compression may differ. For historical upstream development information see [upstream README](https://github.com/chunky-dev/chunky-opencl/blob/d5621bc996498cb71208383bd6c6994c4d33151f/README.md).

## Limitations

Approximate water/biome geometry and lighting, no full optical refraction or caustics, colour-only export denoising, no live denoised preview. Full GPU performance and broader compatibility are pending; no claims of a universal speedup. The separate upstream Denoising Plugin is not validated with this fork. A3 rendering has been user-tested, but monitor Java heap and VRAM.

## Copyright and licence

ChunkyCL copyright (c) 2021–2024 ThatRedox and contributors. Modifications distributed under GPLv3; see [LICENSE](LICENSE). Preserve upstream notices and third-party terms. Uses [Chunky](https://github.com/chunky-dev/chunky), [JOCL](http://www.jocl.org/), and OpenCL headers from [LLVM](https://llvm.org). Optional external [Intel Open Image Denoise](https://github.com/RenderKit/oidn) is separately installed and licensed; it is not bundled.

## Validated mob compatibility patch

If using Chunky Modded Assets 0.2.0 Mob Test 2 with the mob scene factory enabled, install [0.4.1 Mob Compatibility Test 1](snapshot495/patches/0.4.1-mob-compat-test1/README.md). Earlier OpenCL builds fail on inherited scene fields. This companion is based on Export Test 1; all kernels and denoising code unchanged. Owner validated the paired Modded Assets Mob Test 2 build on 2026-12-11: all fourteen checks passed, including GPU rendering/preview, three animal models, scene persistence, reload deduplication, existing armour/blocks and OIDN. This is the current validated companion build for mob scenes on snapshot 495; older stable baselines remain available.
