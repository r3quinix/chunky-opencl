# Snapshot 495 patch-based implementation

This directory contains the readable source for the validated binary patch series against upstream OpenCL 0.3.0 and Chunky 2.5.0-SNAPSHOT.495.g5acb6c2. The root Gradle project remains upstream source, not a native port of these changes. Each stage retains its original source and tests; redundant nested ZIPs and duplicate licence files have been expanded/omitted in favour of readable files and the root GPLv3 licence.

## Build from original JARs

Requirements: Python 3, JDK 21 (tested with 21.0.12.1), Linux shell, exact original plugin and Chunky core. The original input checksums are in `SHA256SUMS.txt`. Acquire them from the upstream projects or your existing installations; do not substitute arbitrary versions. JavaFX API signature stand-ins in RC2 are historical compile-only helpers, never included in the plugin. Set `JAVAFX_CP` to a real JavaFX classpath to compile against it; differing class output will fail the strict entry checks and requires separate validation. No live JavaFX/GPU validation is performed by this build.

```sh
python3 snapshot495/rebuild.py ORIGINAL_PLUGIN.jar CHUNKY_CORE.jar OUTPUT.jar
```

The rebuild checks each input and each generated stage's member-content fingerprint against the reference JARs. Because ZIP timestamps and compression can differ, it substitutes only the hash of the already verified preceding output in a temporary copy of a historical build script. It refuses to overwrite inputs or accept unknown content. The original patch scripts remain unchanged. The exact original release file hash is recorded in `SHA256SUMS.txt`; a rebuilt archive may have a different whole-file hash while all members match. `water-test4` replaces rather than depends on `water-test3`; `test2` includes the first camera patch. The tested chain skips the superseded standalone test3.

## Tests and maintenance

Review stage-specific README and test scripts. Run the relevant `test.sh` with its documented inputs; the build automatically runs the embedded Java tests in the historical stages. Clang OpenCL syntax checks and host C++ tests are separate. RC2 export checks use substitute executables and are not a substitute for live OIDN or JavaFX testing. See [AGENTS.md](../AGENTS.md) and [BENCHMARK.md](BENCHMARK.md).

The stable release was validated locally; a native source consolidation must reconcile the upstream render-region kernel ABI, use a suitable Chunky dependency, and re-run the visual acceptance suite. Keep the baseline intact until then.
