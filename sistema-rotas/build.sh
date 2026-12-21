#!/usr/bin/env bash
# Compila para out/ (JDK 11+)
set -e
cd "$(dirname "$0")"
rm -rf out && mkdir out
javac -encoding UTF-8 -d out $(find src -name '*.java')
echo "Compilado em out/"
