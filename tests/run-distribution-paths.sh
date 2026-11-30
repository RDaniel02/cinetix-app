#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir -p "$work/classes" "$work/other dir" "$work/portable dir" "$work/image dir/app" "$work/image dir/runtime"
javac --release 17 -d "$work/classes" src/main/java/bioskop/util/AppPaths.java tests/DistributionPathProbe.java
jar --create --file "$work/portable dir/CineTix.jar" --main-class DistributionPathProbe -C "$work/classes" .
cp "$work/portable dir/CineTix.jar" "$work/image dir/app/"
cd "$work/other dir"
java -cp "$work/classes" DistributionPathProbe "$PWD" D01-classes-working-directory
java -jar "$work/portable dir/CineTix.jar" "$work/portable dir" D02-portable-jar
java -jar "$work/image dir/app/CineTix.jar" "$work/image dir" D03-jpackage-layout-simulation
java "-Dcinetix.home=$work/custom home" -jar "$work/portable dir/CineTix.jar" "$work/custom home" D04-explicit-override
echo 'SUMMARY | 4 PASS | 0 FAIL | 4 TOTAL (path logic only)'
