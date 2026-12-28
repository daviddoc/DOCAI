#!/bin/bash
set -eu
cmake -S native -B out/host -G Ninja -DCMAKE_BUILD_TYPE=Release
cmake --build out/host --target mtmd docai_template -j3
L=out/host/llama
g++ -std=c++17 -O2 -fPIC -shared -Inative/llama.cpp/include -Inative/llama.cpp/tools/mtmd -Inative/llama.cpp/ggml/include -Inative/template -Inative/llama.cpp/vendor native/engine.cpp out/host/libdocai_template.a "$L/tools/mtmd/libmtmd.a" "$L/src/libllama.a" "$L/ggml/src/libggml.a" "$L/ggml/src/libggml-cpu.a" "$L/ggml/src/libggml-base.a" "$L/vendor/hash/libvendor-hash.a" -Wl,--exclude-libs,ALL -Wl,--no-undefined -pthread -lm -ldl -I"$JAVA_HOME/include" -I"$JAVA_HOME/include/linux" -o out/host/libdocia.so
javac -d out/host src/{Engine,Parts,GenerationCheck,ModelIdle}.java tests/{MultiBatch,Budgets,Advanced,Prime,Warm,Capitales,Gemma4,Context,Reuse,IdleTest,Persona,Persist}.java
g++ tests/loop.cpp -o out/testloop
out/testloop
java -cp out/host es.doca.ia.IdleTest
