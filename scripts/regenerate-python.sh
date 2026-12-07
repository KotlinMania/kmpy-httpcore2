#!/usr/bin/env bash
set -euo pipefail
root=$(cd -- "$(dirname -- "$0")/.." && pwd)
cli=${PYTHON_KOTLIN_ANTLR:-"$root/../python-kotlin-antlr/build/local-python-proof/python-kotlin-antlr.kexe"}
source_root="$root/tmp/httpcore2-2.18.0/httpcore2"
output_root="$root/src/common/commonMain/kotlin"
provenance_prefix="upstream-python: httpcore2 v2.18.0 httpcore2-2.18.0/httpcore2/"
modules=(
    __init__.py
    _api.py
    _async/__init__.py
    _async/connection.py
    _async/connection_pool.py
    _async/http11.py
    _async/http2.py
    _async/http_proxy.py
    _async/interfaces.py
    _async/socks_proxy.py
    _backends/__init__.py
    _backends/anyio.py
    _backends/auto.py
    _backends/base.py
    _backends/mock.py
    _backends/sync.py
    _backends/trio.py
    _exceptions.py
    _models.py
    _ssl.py
    _sync/__init__.py
    _sync/connection.py
    _sync/connection_pool.py
    _sync/http11.py
    _sync/http2.py
    _sync/http_proxy.py
    _sync/interfaces.py
    _sync/socks_proxy.py
    _synchronization.py
    _trace.py
    _types.py
    _utils.py
)
module=
check=false
while (($#)); do
    case $1 in
        --check) check=true; shift ;;
        --module)
            if [[ -z ${2:-} ]]; then
                echo 'Usage: regenerate-python.sh [--check] [--module <Python module>]' >&2
                exit 2
            fi
            found=false
            for m in "${modules[@]}"; do
                if [[ $m == "$2" ]]; then found=true; break; fi
            done
            $found || { echo "Unknown httpcore2 module: $2" >&2; exit 2; }
            module=$2; shift 2 ;;
        *) echo 'Usage: regenerate-python.sh [--check] [--module <Python module>]' >&2; exit 2 ;;
    esac
done
mkdir -p "$root/build"
scratch=$(mktemp -d "$root/build/regenerate-python.XXXXXXXX")
trap 'rm -rf -- "$scratch"' EXIT
"$cli" plan-modules io.github.kotlinmania.httpcore2 "${modules[@]}" > "$scratch/layout"
selected_outputs=()
while IFS=$'\t' read -r input package output kind; do
    [[ "$kind" == source ]] || { echo "Stub emission is not supported: $input" >&2; exit 2; }
    mkdir -p "$scratch/${output%/*}"
    if [[ -z $module || $module == "$input" ]]; then
        selected_outputs+=("$input"$'\t'"$output")
    fi
done < "$scratch/layout"
(("${#selected_outputs[@]}" > 0))
"$cli" translate-batch \
    --package-prefix io.github.kotlinmania.httpcore2 \
    --source-root "$source_root" \
    --external-root "h11:io.github.kotlinmania.h11=$root/../kmpy-h11/tmp/h11-0.16.0/h11" \
    --external-root "truststore:io.github.kotlinmania.truststore=$root/../kmpy-truststore/tmp/truststore-0.10.5/src/truststore" \
    --output-root "$scratch" \
    --provenance-prefix "$provenance_prefix" \
    "${modules[@]}"
for entry in "${selected_outputs[@]}"; do
    input=${entry%%$'\t'*}
    output=${entry#*$'\t'}
    dest="$output_root/$output"
    provenance="// $provenance_prefix$input"
    if [[ -e $dest || -L $dest ]]; then
        if [[ ! -f $dest || -L $dest ]] || [[ $(head -n 1 -- "$dest") != "$provenance" ]]; then
            echo "Refusing to replace a file without matching provenance: $dest" >&2
            exit 2
        fi
    fi
    if $check; then
        cmp "$scratch/$output" "$dest"
    else
        mkdir -p "$output_root/${output%/*}"
        mv -f -- "$scratch/$output" "$dest"
    fi
done
