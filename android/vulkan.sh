#!/bin/bash
set -eu
V="$(realpath -m "${VKROOT:-out/vk/usr}")"
if [[ ! -f "$V/include/vulkan/vulkan.hpp" || ! -e "$V/share/cmake/SPIRV-Headers/SPIRV-HeadersConfig.cmake" ]]; then
  mkdir -p out/vk
  curl -fsSL "https://deb.debian.org/debian/pool/main/v/vulkan-loader/libvulkan-dev_1.4.363.0-1_amd64.deb" -o out/vk/v.deb
  curl -fsSL "https://deb.debian.org/debian/pool/main/s/spirv-headers/spirv-headers_1.6.1+1.4.363.0-1_all.deb" -o out/vk/s.deb
  echo "c2f672862dac160e37d27c23b3823733eeafbf4d4d20153e1c42c2e0eba8847e  out/vk/s.deb" | sha256sum -c
  echo "518e000aa44620ed45e3c842b81488e019b9794e234746366ece31f01221702c  out/vk/v.deb" | sha256sum -c
  for f in out/vk/{v,s}.deb; do dpkg-deb -x "$f" out/vk; done
  V="$(realpath out/vk/usr)"
fi
N="$ANDROID_HOME/ndk/26.3.11579264"
export PATH="$N/shader-tools/linux-x86_64:$PATH"
export CMAKE_ARGS="-DGGML_VULKAN=ON -DVulkan_INCLUDE_DIR=$V/include -DVulkan_GLSLC_EXECUTABLE=$N/shader-tools/linux-x86_64/glslc -DSPIRV-Headers_DIR=$V/share/cmake/SPIRV-Headers -DGGML_VULKAN_SPIRV_INCLUDE_DIR=$V/include"
bash native.sh
