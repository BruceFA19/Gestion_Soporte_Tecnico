#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
command -v javac >/dev/null || { echo 'Debes instalar JDK 17 o posterior.'; exit 1; }
mkdir -p build data
javac -encoding UTF-8 -d build -sourcepath src src/web/ServidorWeb.java
printf '\nAbre en tu navegador: http://localhost:8080\nDetén el servidor con Ctrl+C.\n\n'
java -cp build web.ServidorWeb 8080
