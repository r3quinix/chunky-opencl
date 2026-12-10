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
| CPU | 1400x990 | 512 | 551 | N/A | Not recorded | User-reported run |
| GPU | 1400x990 | 512 | 128 | 2 | Not recorded | User-reported run |
| GPU | 4961x3508 | 512/1024 | | | | |

Equal-SPP speedup = CPU render seconds / GPU render seconds. End-to-end GPU time = render + denoise/export time (include equivalent ordinary export time for CPU comparisons). Quality-adjusted speedup should compare images judged acceptably similar, even at different SPP.

## First measured result — 0.4.0

The user reported a 1400 × 990, 512 SPP comparison: CPU 551 s, GPU 128 s, OIDN 2 s. On the documented test desktop, this corresponds to:

- Equal-SPP render speedup: 4.30× (76.8% less rendering time).
- GPU render plus reported OIDN processing: 130 s; 4.24× versus CPU rendering alone (ordinary export time not recorded).
- OIDN processing overhead: 1.56% of GPU render time.
- Nominal pixel-sample throughput: CPU 1.29 M/s; GPU 5.54 M/s.

Single user-reported comparison, not a repeated or independently reproduced benchmark. CPU thread/branch counts, OIDN device and blend, peak VRAM, exact scene settings, export overhead and image-quality equivalence were not reported with this timing. The results should not be extrapolated to other scenes or presented as a quality-matched speedup.

## Updated timing — 0.4.1 Export Test 1

The user subsequently updated the GPU render time to **28 s**. Assuming this refers to the same 1400 × 990, 512 SPP benchmark and CPU reference of 551 s, that is 19.68× equal-SPP speedup, 94.92% less render time and 25.34 million nominal pixel-samples/s. If OIDN remains 2 s, GPU render plus denoising is 30 s (18.37× versus CPU render alone). The denoising time was not re-reported for this run. Retain the original 128 s measurement above; the reason for the timing difference is unknown. The hotfix did not modify rendering code, so do not attribute the speedup to it. Confirm fresh samples, matched scene/settings, timing basis, renderer, target SPP and repeatability before using the new number as a representative benchmark.
