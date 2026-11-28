#!/usr/bin/env bash
set -e

mkdir -p out filestore exports outbox logs

echo "Compiling Aero JDBC Console application..."
find src -name "*.java" > sources.txt
javac -encoding UTF-8 -d out -cp "lib/*" @sources.txt
rm -f sources.txt
echo "[OK] Compilation successful. Output in out/"
