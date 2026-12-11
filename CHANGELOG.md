# Changelog (snapshot 495 fork)

## 0.4.1 Mob Compatibility Test 1 — owner validated

Fix inherited field lookup for companion Modded Assets Scene subclasses. Original NoSuchFieldException reproduced and ten reflection regression checks passed. Only two field lookup call sites, a helper and plugin metadata changed; 171 remaining archive entries unchanged. No kernel or OIDN changes. Owner subsequently passed all fourteen paired live checks with Modded Assets 0.2.0 Mob Test 2, including GPU rendering without exceptions, responsive previews and OIDN export. No obvious issues reported.

## 0.4.1 Export Test 1 — experimental, on main

Fix stale editable-scene SPP during right-click OIDN export by reading the protected render-manager buffer. User verified paused context-menu export, side-panel export, ordinary PNG and matching results. Completed-render export without manual pause and resuming after export are not yet verified. Reaching target SPP may leave the UI reporting active rendering; manually pause before exporting. No rendering kernel changes. Stable 0.4.0 remains the rollback baseline.

## 0.4.0 — stable local baseline

Metadata-only promotion of validated RC2. All 172 non-metadata archive entries unchanged. User passed all eight functional tests; A3 rendering previously validated. Performance comparisons pending.

## 0.4.0 RC2

Denoising tab, executable picker/discovery, CPU/CUDA/automatic device selection, persistent configuration, blend slider, installation test, dedicated export and RMS image-change diagnostics. No renderer changes from RC1.

## 0.4.0 RC1

Optional external OIDN HDR PNG export before tone mapping; original samples retained. Renderer identical to 0.3.10.

## 0.3.10 / 0.3.9

Vegetation cutout policy restored sharpness without regressing glass. Coloured transparency, direct-light filtering and layered preview introduced in 0.3.9.

## 0.3.8 / 0.3.7

Corrected duplicate sky intensity scaling, independent apparent/lighting exposure and float sky radiance. Biome vegetation colours, dry foliage, diffuse clouds and cloud shadows, FAST direct sunlight and material initialisation fixes.

## 0.3.6 / 0.3.5 / 0.3.4

CPU-inspired specular water reflectivity, biome water tint, robust surface coordinates; real Simplex wave derivatives and parallel cloud/water corrections, emitter setting support; initial cloud geometry, reflections, wave approximation and apparent sun radiance.

## 0.3.3 / 0.3.2 / 0.3.1

Water Fresnel reflections and sun importance sampling; separate water occupancy and attenuation; camera origin fix and robust octree traversal.

See stage READMEs for actual tests, limitations and historical experimental builds. This chronology covers the local fork only; upstream history remains in Git.
