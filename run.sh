#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT_DIR"

FX_REPO="$HOME/.m2/repository/org/openjfx"
FX_VERSION="21.0.2"

case "$(uname -s)-$(uname -m)" in
  Darwin-arm64)
    FX_PLATFORM="mac-aarch64"
    ;;
  Darwin-x86_64)
    FX_PLATFORM="mac"
    ;;
  Linux-x86_64)
    FX_PLATFORM="linux"
    ;;
  *)
    echo "Arquitetura nao suportada automaticamente: $(uname -s)-$(uname -m)"
    exit 1
    ;;
esac

FX_MODULE_PATH="$FX_REPO/javafx-base/$FX_VERSION/javafx-base-$FX_VERSION-$FX_PLATFORM.jar:$FX_REPO/javafx-controls/$FX_VERSION/javafx-controls-$FX_VERSION-$FX_PLATFORM.jar:$FX_REPO/javafx-graphics/$FX_VERSION/javafx-graphics-$FX_VERSION-$FX_PLATFORM.jar:$FX_REPO/javafx-fxml/$FX_VERSION/javafx-fxml-$FX_VERSION-$FX_PLATFORM.jar"

for jar in ${FX_MODULE_PATH//:/ }; do
  if [ ! -f "$jar" ]; then
    echo "Biblioteca JavaFX nao encontrada: $jar"
    echo "Instale ou baixe o JavaFX $FX_VERSION para $FX_PLATFORM antes de executar."
    exit 1
  fi
done

mkdir -p "$ROOT_DIR/out"
mkdir -p "$ROOT_DIR/.javafx-cache"
find "$ROOT_DIR/src/main/java" -name "*.java" > "$ROOT_DIR/out/sources.txt"

javac --release 21 \
  --module-path "$FX_MODULE_PATH" \
  --add-modules javafx.controls,javafx.fxml \
  -d "$ROOT_DIR/out" \
  @"$ROOT_DIR/out/sources.txt"

if [ "${1:-}" = "--compile-only" ]; then
  echo "Compilacao concluida com sucesso."
  exit 0
fi

JAVA_WARNING_OPTS=()
if java --help-extra 2>&1 | grep -q -- "--sun-misc-unsafe-memory-access"; then
  JAVA_WARNING_OPTS+=(--sun-misc-unsafe-memory-access=allow)
fi

APP_CLASSPATH="$ROOT_DIR/out:$ROOT_DIR/src/main/resources"
if [ -n "${ORION_EXTRA_CLASSPATH:-}" ]; then
  APP_CLASSPATH="$APP_CLASSPATH:$ORION_EXTRA_CLASSPATH"
fi

java \
  -Djavafx.cachedir="$ROOT_DIR/.javafx-cache" \
  --enable-native-access=javafx.graphics \
  "${JAVA_WARNING_OPTS[@]}" \
  --module-path "$FX_MODULE_PATH" \
  --add-modules javafx.controls,javafx.fxml \
  -cp "$APP_CLASSPATH" \
  br.com.sistemaempresa.Launcher
