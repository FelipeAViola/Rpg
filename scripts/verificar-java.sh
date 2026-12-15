#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p out/classes out/test-classes
# O caminho alternativo atende runtimes com jdk.compiler, mas sem launcher javac.
if command -v javac >/dev/null 2>&1; then
  compiler=(javac --release 17)
else
  compiler=(java --module jdk.compiler/com.sun.tools.javac.Main)
  echo 'Sem javac no PATH: usando jdk.compiler, com alvo do JDK atual.'
fi
sources=()
while IFS= read -r file; do sources+=("$file"); done < <(find src -name '*.java' -type f | sort)
tests=()
while IFS= read -r file; do tests+=("$file"); done < <(find tests -name '*.java' -type f | sort)
"${compiler[@]}" -encoding UTF-8 -d out/classes "${sources[@]}"
"${compiler[@]}" -encoding UTF-8 -cp out/classes -d out/test-classes "${tests[@]}"
for suite in ItensInventarioTeste AcaoTeste CasaLiaTeste ApresentacaoTeste MagoVisualTeste VegetaisTeste SoldadoVisualTeste GromSoloTeste GromCombateTeste GromBalanceamentoTeste; do
  java -Djava.awt.headless=true -cp out/classes:out/test-classes:resources "$suite"
done
