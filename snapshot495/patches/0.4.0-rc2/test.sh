#!/bin/bash
set -euo pipefail
root=$(cd "$(dirname "$0")" && pwd)
core=$(realpath "$1"); plugin=$(realpath "$2"); shift 2
classes=$(mktemp -d); trap 'rm -rf "$classes"' EXIT
javac --release 17 -cp "$plugin:$core" -d "$classes" "$root/src/TestHdrDenoise.java" "$root/src/TestDenoiseRc2.java"
java -Xverify:all -Xmx2G -cp "$classes:$plugin:$core" dev.thatredox.chunkynative.opencl.denoise.TestHdrDenoise "$@"
java -Xverify:all -cp "$classes:$plugin:$core" dev.thatredox.chunkynative.opencl.denoise.TestDenoiseRc2
