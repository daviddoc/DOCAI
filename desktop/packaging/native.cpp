#include <unistd.h>
#include <vector>
#include <filesystem>
#include <cstdio>
#include <string>
int main(int argc,char**argv){
    auto file=std::filesystem::read_symlink("/proc/self/exe").string();
    auto begin=std::to_string(std::filesystem::file_size(file)-PACKAGE_BYTES+1);
    setenv("DOC_NATIVE",file.c_str(),1);
    setenv("DOC_PAYLOAD",begin.c_str(),1);
    const char* script=R"DOC(
set -euo pipefail
umask 077
dir="${XDG_CACHE_HOME:-$HOME/.cache}/docai/native"
mkdir -p "$dir"
cd "$dir"
hash=)DOC" PACKAGE_SHA R"DOC(
if [[ ! -x "$hash/bin/docai" ]];then
 tmp=$(mktemp -d ./unpack.XXXXXXXX)
 trap 'rm -rf "$tmp"' EXIT
 tail -c "+$DOC_PAYLOAD" "$DOC_NATIVE" > "$tmp/pkg"
 echo "$hash  $tmp/pkg"|sha256sum -c --status -
 tar -xzf "$tmp/pkg" -C "$tmp"
 rm "$tmp/pkg"
 mv -T "$tmp" "$hash" || { test -x "$hash/bin/docai";rm -rf "$tmp"; }
fi
missing=$(ldd "$hash/bin/docai" |grep 'not found' || true)
if [[ -n "$missing" ]];then
 echo "Faltan dependencias. Instala Qt 6 WebEngine, SQLite y minizip o utiliza la AppImage. $missing" >&2
 if command -v kdialog >/dev/null;then kdialog --error "Faltan dependencias. Prueba la AppImage. $missing";fi
 exit 1
fi
exec "$PWD/$hash/bin/docai" "$@"
)DOC";
    std::vector<const char*> args={"/bin/bash","-c",script,file.c_str()};
    for(int i=1;i<argc;i++)args.push_back(argv[i]);
    args.push_back(nullptr);
    execv(args[0],const_cast<char**>(args.data()));
    perror("No se pudo iniciar DOC.AI");return 1;
}
