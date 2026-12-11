# Agent guide: Chunky OpenCL fork

## Current baseline and scope

- Stable local baseline: 0.4.0-snapshot495, derived from RC2 with only plugin metadata changed. Exact target core: 2.5.0-SNAPSHOT.495.g5acb6c2. Original binary: OpenCL 0.3.0. Do not assume newer snapshots work.
- User validated RC2 on Linux Mint / Ryzen 5 7600 / RTX 4080 / 32 GB RAM, including both camera types, water, clouds, foliage, glass, denoising UI and A3 rendering. Low-SPP denoising visibly works. Visual parity is scene-specific, not exact physical equivalence.
- The upstream root Gradle project is not the production implementation. Use snapshot495/patches and snapshot495/rebuild.py. Upstream HEAD d5621bc includes render-region changes incompatible with a blind kernel swap. Port into native source as a separate, reviewable project; preserve the validated baseline.

## Working method

- Owner instruction: commit future changes directly to `main` in this fork; do not create feature branches or pull requests unless explicitly requested. Use small commits, preserve rollback points, and distinguish experimental builds from stable releases. Never force-push or publish upstream without approval.

1. Read README, release notes, changelog, and relevant stage README/build/tests. Identify the exact classes and kernel ABI before making changes. Keep experimental changes isolated; preserve known-good rendering and export paths.
2. Do not silently change unrelated settings, ray depth, tone mapping, reflection models, or renderer sampling. Work in small versioned releases and document assumptions, trade-offs and remaining limitations. Ask before broad architectural changes or publishing upstream PRs/releases.
3. Verify SHA-256 of original inputs. Historical scripts check exact prior JAR hashes; rebuild.py checks per-entry content fingerprints and adjusts only the trusted derived input hash in a temporary working copy. Never disable checks for arbitrary JARs. Do not overwrite original inputs. Keep previous working JAR outside the active plugin directory.
4. Use real JDK/JavaFX and native dependencies when available. Historical JavaFX/FastUtil stand-ins are compile/test-only, must never ship, and do not establish runtime validation. OpenCL syntax tests and synthetic host tests do not prove GPU correctness. Run actual device tests when available and report what was not tested. Preserve normal PNG and sample buffers when denoising.
5. Compare JAR entries and check ZIP integrity; run applicable test.sh scripts and Java unit/regression tests. For metadata-only releases assert all executable entries unchanged. Do not claim tests not run.
6. Test CPU vs GPU with identical loaded chunks, camera, sky, exposure/tone mapping, water, ray depth, and fresh samples. Compare parallel and perspective preview/path tracing, cloud shadows/reflections, water glints, foliage, glass/tinted shadows, emitters, sky, fireflies, sharpness, SPP and timing. Test normal/denoised exports at 32 SPP and A3 (4961x3508). Record GPU driver, heap/VRAM, CPU branch/thread count. Equal SPP is not equal work; benchmark time to similar quality.
7. Preserve GPLv3, upstream credits and third-party notices; do not commit personal worlds, scene files, credentials, local absolute paths, OIDN binaries or unnecessary generated files. Keep user-controlled source and build notes in the fork. No upstream push without explicit request.

## Current export hotfix

- 0.4.1 Export Test 1 is on main as an experimental follow-up to stable 0.4.0. User confirmed paused context-menu export, side-panel export, ordinary PNG and matching denoised images. Completed-render export without manual pause and resuming after export remain unvalidated. Both routes currently require explicit PAUSED state for UI export; target SPP can be reached while the interface still reports RENDERING. Pause manually without discarding samples. Investigate completion state and final HDR buffer publication before relaxing the guard. Keep the existing paused path working.

## Implementation map

- test1/test2: camera fix and octree slab traversal. water-test1: water occupancy exporter, Java ASM hooks and kernel attenuation. water-test2: Fresnel reflection and diffuse sun sampling. water-test4 (supersedes test3): clouds, native Simplex wave derivatives, parallel corrections, emitter settings. water-test5: water tint atlas and reflectivity. lighting-test1/2: vegetation atlas, FAST sunlight visibility, cloud diffuse shading and shadows, RGBA32F sky and corrected light scaling. glass-test1/2: partial-alpha coloured transmission and explicit cutout policy. 0.4.0-rc1/rc2: optional external OIDN and persistent JavaFX panel. Latest kernel snapshot is glass-test2/kernel; its build script replaces material.h only; earlier stages provide other kernel changes.
- Current limitations: approximate water and 2D biome atlas; no full refraction/caustics; no albedo/normal OIDN buffers, no live denoising; broader platform compatibility and performance still unmeasured.
- Future priorities: standalone native source consolidation (separate validation), compatibility with newer core, benchmark data, feature-assisted denoising. Avoid destabilising 0.4.0 without specific evidence.

## Mob scene compatibility

- The Modded Assets 0.2.0 Mob Test 1 custom Scene subclass triggered OpenCL `NoSuchFieldException: entities` in AbstractSceneLoader. `Reflection.getFieldValue` and nullable counterpart now resolve nearest declarations through the class hierarchy in patch `0.4.1-mob-compat-test1`. Preserve missing/type/null behavior and all other code. Required companion for Mob Test 2 when its mob scene factory is active. Original exception reproduced, ten synthetic reflection checks passed, 171 other entries unchanged; full live GPU/preview/scene test pending. Rollback disable mobs and use 0.4.1 Export Test 1 or stable 0.4.0. Do not claim animal support validated yet.

## Mob compatibility acceptance — 2026-12-11

- Owner passed all 14 paired live checks using OpenCL 0.4.1 Mob Compatibility Test 1 and Modded Assets 0.2.0 Mob Test 2. GPU rendering without exceptions, responsive CPU/GPU previews, three imported adult animals, scene save/reopen and deduplication, existing armour/blocks and OIDN all passed. No obvious issues reported. Use this exact paired build as the current validated rollback point for mob scenes; retain previous non-mob baselines. No executable changes in acceptance update. Automatic completed-render export without manually pausing and resumed rendering after export are still separate unverified issues. Do not modify renderer for catalogue expansion without evidence of a specific need.
