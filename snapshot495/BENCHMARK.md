# Cabot 1 benchmark procedure

Hardware under test: Ryzen 5 7600, RTX 4080, 32 GB RAM (user desktop). Compare Chunky's CPU path tracer against the local 0.4.0 OpenCL path tracer.

## Controlled settings

Save a separate copy of Cabot 1. Keep camera, loaded chunks, sky, sun strategy, emitters, water, ray depth, exposure, tone mapping and textures identical. Record the CPU thread count and branch count; GPU follows a different path-sampling implementation, so equal SPP is not equal computational effort. Disable any denoising for the raw render comparisons. Use fresh samples for each run and do not include scene loading/compilation in steady-state render times. Record loading/compilation separately if useful. Repeat timings twice if practicable.

Draft: 1400 x 990, ray depth 10. Run CPU and GPU at 32, 128 and 512 SPP (one continuous run per renderer, with checkpoint exports). Pause at each checkpoint if necessary. Export raw PNGs and optionally GPU denoised PNGs at 100% (32 SPP) and 80% (128/512 SPP); record export times separately. Compare matching crops at 100% zoom: roof edges, foliage, shaded walls, water glints and glass. A high-SPP CPU reference is useful but not an exact ground truth. Compare time to a chosen acceptable quality, not just equal-SPP speed.

Print stress test: 4961 x 3508, depth 12, 512 or 1024 SPP. Record peak VRAM and Java heap if available; confirm ordinary and denoised export independently. Record wall-clock time and any errors. `nvidia-smi` can display GPU memory usage (includes other workloads); use the same monitoring approach for both renderers.

| Renderer | Resolution | SPP | Render seconds | Denoise seconds | Peak VRAM | Notes |
|---|---|---:|---:|---:|---|---|
| CPU | 1400x990 | 32 | | N/A | | |
| GPU | 1400x990 | 32 | | | | |
| CPU | 1400x990 | 128 | | N/A | | |
| GPU | 1400x990 | 128 | | | | |
| CPU | 1400x990 | 512 | | N/A | | |
| GPU | 1400x990 | 512 | | | | |
| GPU | 4961x3508 | 512/1024 | | | | |

Equal-SPP speedup = CPU render seconds / GPU render seconds. End-to-end GPU time = render + denoise/export time (include equivalent ordinary export time for CPU comparisons). Quality-adjusted speedup should compare images judged acceptably similar, even at different SPP.
