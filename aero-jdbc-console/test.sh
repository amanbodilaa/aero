#!/usr/bin/env bash
set -e

mkdir -p out-test

echo "Compiling test classes..."
find test -name "*.java" > test_sources.txt
javac -encoding UTF-8 -d out-test -cp "out;lib/*" @test_sources.txt
rm -f test_sources.txt

echo ""
echo "========================================================"
echo "  Running JUnit 5 Test Suite for Aero JDBC Console"
echo "========================================================"
java -Dfile.encoding=UTF-8 -cp "out:out-test:lib/*" org.junit.platform.console.ConsoleLauncher --scan-class-path --disable-banner --details=tree "$@"
