#!/bin/bash
set -eu
L=out/host/llama
g++ -std=c++17 -O2 -fPIC -shared -Inative/llama.cpp/include -Inative/llama.cpp/tools/mtmd -Inative/llama.cpp/ggml/include -Inative/template -Inative/llama.cpp/vendor native/engine.cpp out/host/libdocai_template.a "$L/tools/mtmd/libmtmd.a" "$L/src/libllama.a" "$L/ggml/src/libggml.a" "$L/ggml/src/libggml-cpu.a" "$L/ggml/src/libggml-base.a" "$L/vendor/hash/libvendor-hash.a" -Wl,--exclude-libs,ALL -Wl,--no-undefined -pthread -lm -ldl -I"$JAVA_HOME/include" -I"$JAVA_HOME/include/linux" -o out/host/libdocia.so
javac -d out/host src/{Engine,Parts,GenerationCheck,Tuning,ModelIdle,ChatPolicy}.java tests/{PrefixSafety,PrefillTest,Persist,Prime,Budgets,Reuse,IdleTest,ChatPolicyTest}.java
for t in PrefillTest Persist Prime Reuse Budgets IdleTest ChatPolicyTest;do
 java -ea -Djava.library.path=out/host -cp out/host es.doca.ia.$t "$1"
done
