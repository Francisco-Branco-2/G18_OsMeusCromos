#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"
# JAVAFX_LIB pode apontar para a pasta lib de um SDK JavaFX para o teu sistema.
FX_LIB="${JAVAFX_LIB:-$PWD/lib/linux}"
if [ ! -d "$FX_LIB" ]; then
  echo "Define JAVAFX_LIB com a pasta lib do JavaFX SDK." >&2
  exit 1
fi
# As classes compiladas são temporárias. Os dados ficam na pasta do projeto.
classes=$(mktemp -d)
trap 'rm -rf -- "$classes"' EXIT
javac --release 17 -encoding UTF-8 --module-path "$FX_LIB" --add-modules javafx.controls,javafx.fxml -d "$classes" src/main/java/pt/ubi/cromos/*.java
cp -R src/main/resources/. "$classes/"
java --module-path "$FX_LIB" --add-modules javafx.controls,javafx.fxml -cp "$classes" pt.ubi.cromos.Main
