#!/bin/bash
set -eu
N=${N:-native}
B=${B:-build/core}
L=$B/llama
g++ -std=c++17 -O2 -I$N -I$N/llama.cpp/include -I$N/llama.cpp/tools/mtmd -I$N/llama.cpp/ggml/include -I$N/template -I$N/llama.cpp/vendor engine.cpp "$B/libdocai_template.a" "$L/tools/mtmd/libmtmd.a" "$L/src/libllama.a" "$L/ggml/src/libggml.a" "$L/ggml/src/libggml-cpu.a" "$L/ggml/src/libggml-base.a" "$L/vendor/hash/libvendor-hash.a" -pthread -lm -ldl -s -o "$OUT/docai-engine"
