#!/bin/bash
# Costruisce ponte_arm.nexe con il kit NaCl ufficiale Samsung (Pepper 47). Da eseguire su Linux x86-64 con python2.7.
# uso: costruisci.sh cartella-di-lavoro uscita.nexe     Ricetta di FFmpeg e del kit: dal progetto AirTizen (MIT).
set -euo pipefail
Q="$(cd "$(dirname "$0")" && pwd)"; mkdir -p "$1"; L="$(cd "$1" && pwd)"; U="$(realpath -m "$2")"; cd "$L"
S="$L/pepper_47"; B="$S/toolchain/linux_pnacl/bin"; export PNACLPYTHON="${PNACLPYTHON:-$(command -v python2.7)}"
if [ ! -x "$B/clang" ]; then
  curl -fL --retry 3 --proto '=https' -o kit.zip https://developer.samsung.com/smarttv/file/b7e3cb3a-9b3d-4651-9404-3980dac50cdf
  echo "c6fe7bfbc1bf0981d018bea47e62574a9c7575d1b102281a8f728e00a09bab2e  kit.zip" | sha256sum -c -
  unzip -q -o kit.zip 'pepper_47/toolchain/linux_pnacl/*' 'pepper_47/include/*' 'pepper_47/lib/clang-newlib_arm/*' 'pepper_47/tools/*' 'pepper_47/LICENSE' 'pepper_47/NOTICE' -x 'pepper_47/toolchain/linux_pnacl/x86_64-nacl/*' 'pepper_47/toolchain/linux_pnacl/mipsel-nacl/*'
  rm kit.zip
fi
R=3a0867c2bfda4a4d4309ca1a8cbdc6175e67f587
if [ ! -f ff/lib/libavcodec.a ]; then
  [ -s ff.tgz ] || curl -fL --retry 3 -o ff.tgz https://codeload.github.com/FFmpeg/FFmpeg/tar.gz/$R
  echo "83220fe0807da10df19714176f02ec3d3812ef0e055f69e940d01b3ad1379cdb  ff.tgz" | sha256sum -c -
  tar xzf ff.tgz; mkdir -p ffb; cd ffb
  ../FFmpeg-$R/configure --prefix="$L/ff" --cc="$B/arm-nacl-clang" --ar="$B/arm-nacl-ar" --ranlib="$B/arm-nacl-ranlib" --target-os=none --arch=arm --cpu=generic --enable-cross-compile \
    --extra-cflags='-include stdint.h' --disable-everything --disable-autodetect --disable-programs --disable-doc --disable-network --disable-asm --disable-avdevice --disable-avfilter --disable-avformat \
    --disable-swscale --disable-swresample --enable-pthreads --disable-w32threads --disable-os2threads --enable-decoder=h264 --enable-static --disable-shared || { tail -40 ffbuild/config.log; exit 1; }
  make -j"$(nproc)" install; cd ..
fi
"$B/arm-nacl-clang" -O2 -Wall -include stdint.h -ffunction-sections -fdata-sections -I"$S/include" -Iff/include -c "$Q/immagine.c" -o immagine.o
"$B/arm-nacl-clang++" -O2 -Wall -std=gnu++11 -ffunction-sections -fdata-sections -I"$S/include" -c "$Q/ponte.cc" -o ponte.o
"$B/arm-nacl-clang++" -Wl,--gc-sections -o "$U" ponte.o immagine.o -Lff/lib -lavcodec -lavutil -L"$S/lib/clang-newlib_arm/Release" -lppapi_cpp -lppapi -lpthread -lm
"$S/tools/ncval" "$U"; "$B/arm-nacl-strip" --strip-debug "$U"; "$S/tools/ncval" "$U"; ls -la "$U"
