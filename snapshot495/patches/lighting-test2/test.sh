#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
if [ "$#" != 2 ]; then echo 'Usage: bash test.sh CORE.jar PATCHED.jar' >&2; exit 1; fi
CORE=$(realpath "$1"); JAR=$(realpath "$2"); T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
javac -cp "$CORE" -d "$T" src/NoiseReference.java
java -cp "$T:$CORE" NoiseReference tables > "$T/noiseTables.h"
cmp kernel/noiseTables.h "$T/noiseTables.h"
clang++ -O2 -ffp-contract=off -Ikernel src/noise_test.cpp -o "$T/noise_test"
java -cp "$T:$CORE" NoiseReference | "$T/noise_test"
unzip -q "$JAR" 'kernel/*' -d "$T"; touch "$T/opencl.h"
clang -x cl -cl-std=CL1.2 -Werror -fsyntax-only "$T/kernel/rayTracer.cl"
cp src/geometry_test.cl "$T/kernel/test.cl"
clang -x cl -cl-std=CL1.2 -target x86_64-unknown-linux-gnu -O2 -ffunction-sections -fdata-sections -c "$T/kernel/test.cl" -o "$T/test.o"
clang++ -std=c++17 -O2 -Wl,--gc-sections src/geometry_test.cpp "$T/test.o" -o "$T/geometry_test"
"$T/geometry_test"
unzip -t "$JAR" | tail -1
