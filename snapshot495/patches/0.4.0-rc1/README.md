# Chunky OpenCL 0.4.0 RC1 — snapshot 495

This candidate retains all rendering classes, kernels and resources from user-tested 0.3.10 exactly. It changes the plugin entry point (a subclass that calls the original attach), metadata, and adds an optional denoised RGB PNG export. The OIDN runtime is not bundled. No source changes to the core JAR.

## Install and use on Linux
1. Close Chunky; move the existing OpenCL JAR out of the plugins directory. Install this JAR instead.
2. Download a Linux x86-64 OIDN 2.x binary distribution from https://www.openimagedenoise.org/downloads.html or https://github.com/RenderKit/oidn/releases . Extract the complete distribution (including its libraries). Arrange the directories so that `~/.chunky/oidn/bin/oidnDenoise` is executable, or use `CHUNKY_OIDN=/absolute/path/to/oidnDenoise` when starting the launcher. Confirm `~/.chunky/oidn/bin/oidnDenoise -h` works. Do not copy just the executable out of its distribution.
3. Launch Chunky. The console reports whether the OIDN export was registered. Without the executable, normal rendering/export is unaffected.
4. Render normally, with opaque sky. Pause or complete the render, then save a normal PNG under a distinct filename. In Save frame's format chooser select `OIDN denoised PNG (opaque RGB, final render)` and save a second file (extension `.oidn.png`). Keep Advanced > Output mode at PNG if you do not want automatic snapshot exports to invoke denoising. Use the manual save-frame format chooser instead.
5. Optional environment variables at launch: `CHUNKY_OIDN_DEVICE=cpu` (default), `cuda`, or `default`; `CHUNKY_OIDN_BLEND=0.8` (default, 80% denoised / 20% raw linear HDR), 0 to 1. CUDA requires a compatible OIDN build and driver. Start with CPU. No live denoising and no albedo/normal auxiliary buffers. The scene sample buffer is not changed; tone mapping runs on a separate bitmap after filtering. The RGB export does not support transparent sky or preserve special panoramic metadata. Export errors appear in Chunky's log; a failed save may leave an empty or incomplete output file, so use a distinct filename.

## Build and test
JDK 21, Python 3, bash; exact base and core hashes verified.
```
python3 build.py chunky-opencl-0.3.10-snapshot495-glass-test2.jar chunky-core-2.5.0-SNAPSHOT.495.g5acb6c2.jar chunky-opencl-0.4.0-snapshot495-rc1.jar
bash test.sh chunky-core-2.5.0-SNAPSHOT.495.g5acb6c2.jar chunky-opencl-0.4.0-snapshot495-rc1.jar a3
```
Tests cover little-endian PFM round-trip and row orientation, HDR >1, blend, no mutation, invalid input/dimensions/truncation, subprocess launch with spaces and failure, real Chunky export format registry and PNG writer, and 4961x3508 synthetic file transfer. They use a fake copy-through subprocess, not the OIDN binary. All old JAR entries except plugin metadata verified byte-identical. No actual OIDN denoising, Chunky full-scene/UI, or OpenCL device test available here. The export uses temporary disk for two HDR files and extra RAM for a separate double buffer and bitmap, plus OIDN memory. It may block during export, and is limited to a ten-minute subprocess timeout. The source archive includes the preceding incremental source archive for reproducibility, not a consolidated upstream repository. The original GPL license is included.
