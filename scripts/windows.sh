#!/bin/bash
set -euo pipefail
export T="$PWD/dist"
mkdir -p "$T/wheels"
cd desktop
curl -fsSL https://www.python.org/ftp/python/3.12.10/python-3.12.10-embed-amd64.zip -o "$T/python.zip"
python3 -m pip download --only-binary=:all: --platform win_amd64 --python-version 312 --implementation cp --abi cp312 --abi abi3 -d "$T/wheels" PySide6==6.12.1
bash cross.sh
python3 bundle_windows.py
unzip -tq "$T/windows.zip"
python3 -c 'import zipfile,os;assert not zipfile.ZipFile(os.environ["T"]+"/windows.exe").testzip()'
