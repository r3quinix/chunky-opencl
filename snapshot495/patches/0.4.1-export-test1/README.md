# 0.4.1 export test 1 (experimental, snapshot 495)

Based on user-validated 0.4.0. The canvas right-click Save image as -> OIDN PNG route can reject a completed 512 SPP render with `Render some samples before denoising`, whereas the Denoising tab succeeds. Inspection of the exact core shows that ChunkyFxController saves the editable scene; the render manager tracks SPP in a buffered scene. Scene.copyState shares sample storage, but SPP is copied as a scalar. The filename uses render manager SPP. Thus an editable scene's SPP can be stale.

Register the export adapter with a lazy render-controller supplier. When passed the editable scene, require PAUSED mode, check the actual render-manager SPP and copy the shared HDR buffer under withSampleBufferProtected. Check buffer identity, dimensions and length to reject a mismatched frame. Renderer-owned/headless snapshot calls retain the prior scene-local logic. Do not mutate the scene SPP or raw samples. The existing side-panel export and all rendering kernels remain unchanged. The context-menu export is still synchronous, and the core opens the target file before validation: use a new filename while testing. Ordinary PNG export is unaffected.

## Build and test

Use Java 17+ and Python 3. The exact base is the 0.4.0 snapshot495 release (or an entry-identical rebuild); core SHA-256 is verified. This is a separate experimental stage, not a promotion of the stable baseline.

```
python3 build.py chunky-opencl-0.4.0-snapshot495.jar chunky-core-2.5.0-SNAPSHOT.495.g5acb6c2.jar chunky-opencl-0.4.1-snapshot495-export-test1.jar
bash test.sh chunky-core-2.5.0-SNAPSHOT.495.g5acb6c2.jar chunky-opencl-0.4.1-snapshot495-export-test1.jar
```

Eight mock render-manager checks verify protected SPP access, snapshot copying, zero-sample refusal, preview/active-render refusal, stale buffer and dimension/length checks. The earlier RC2 test suite (PFM, HDR blend, subprocess and PNG pipeline, 16 settings/export checks) passed against the new JAR. Only DenoiseExport.class, OptionalDenoisePlugin.class and plugin.json differ from 0.4.0. No JavaFX stubs required for the two-class build. Live JavaFX/RTX and actual OIDN are not tested in the build environment.

## User acceptance

Pause at 32 SPP, export through both routes at the same settings, compare images and console diagnostics. Repeat after target SPP is reached. Verify ordinary PNG and resuming the render. Verify preview/no-sample export refuses with an appropriate error. If the new buffer check rejects a valid paused render, provide the exact message and use the Denoising tab as a workaround. Do not promote before user validation.

## User acceptance update

Passed: right-click export on paused render, side-panel denoised export, ordinary PNG, matching denoising results. Not tested: completed-render export without manual pause, resuming rendering after export. User reports target SPP can be reached while export still requires manually clicking Pause. This remains a completion-state issue; do not mark fully validated or remove the pause guard without checking that the HDR buffer is final. No additional binary changes in this documentation update.
