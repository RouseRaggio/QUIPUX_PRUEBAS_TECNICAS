#!/usr/bin/env bash
# Compila original y refactor en carpetas temporales, ejecuta ambos y compara byte a byte.
set -u
base="$(cd "$(dirname "$0")" && pwd)"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/orig" "$tmp/ref"
javac -d "$tmp/orig" "$base/original/Equipo.java" || exit 2
javac -d "$tmp/ref" "$base"/src/equipo/*.java || exit 2
java -cp "$tmp/orig" Equipo > "$tmp/orig.txt" || exit 2
java -cp "$tmp/ref" equipo.Main > "$tmp/ref.txt" || exit 2
if cmp -s "$tmp/orig.txt" "$tmp/ref.txt"; then
    echo "Salida idéntica"
    exit 0
fi
echo "Las salidas difieren (original vs refactor):"
diff "$tmp/orig.txt" "$tmp/ref.txt"
exit 1
