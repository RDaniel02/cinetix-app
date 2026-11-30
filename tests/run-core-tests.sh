#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir "$work/classes"
find src/main/java -name '*.java' ! -path '*/gui/*' ! -name Main.java > "$work/sources.txt"
echo "Core source count: $(wc -l < "$work/sources.txt")"
javac --release 17 -encoding UTF-8 -d "$work/classes" @"$work/sources.txt"
javac --release 17 -encoding UTF-8 -cp "$work/classes" -d "$work/classes" tests/CoreRegression.java
java "$@" -cp "$work/classes" CoreRegression
