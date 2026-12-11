#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
base=$(realpath "$1"); fixed=$(realpath "$2"); core=$(realpath "$3")
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
javac --release 17 -cp "$base:$core" -d "$work" src/TestReflection.java
java -cp "$work:$base:$core" TestReflection original
java -cp "$work:$fixed:$core" TestReflection
