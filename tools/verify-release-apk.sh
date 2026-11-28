#!/usr/bin/env bash
# Verify the APK and its signing identity before either publisher can expose it.
set -euo pipefail

APK=${1:?Usage: verify-release-apk.sh path/to/zoupitv.apk}
SDK=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}
APKSIGNER=$(find "$SDK/build-tools" -name apksigner -type f | sort -V | tail -1)
[[ -n $APKSIGNER ]] || { echo 'No apksigner found in Android build-tools.' >&2; exit 1; }
EXPECTED=${ZOUPITV_CERT_SHA256:-2fef93b80521f561d8a544131fea30d40fbfaa16ba455b3f96fb4182cc766f8a}

# apksigner labels signers by number, SDK range, or scheme (build-tools 37+).
# Multiple scheme
# entries may repeat the same certificate; every reported signer must be trusted.
OUTPUT=$("$APKSIGNER" verify --print-certs "$APK")
# Verification prints public certificate metadata only; retain it for diagnostics.
printf '%s\n' "$OUTPUT"
CERTS=$(printf '%s\n' "$OUTPUT" |
    sed -nE 's/^(Signer .*|V[0-9.]+ Signer[^:]*:) certificate SHA-256 digest: ([[:xdigit:]]{64})[[:space:]]*$/\2/p' |
    tr 'A-F' 'a-f' | sort -u)
if [[ -z $CERTS ]]; then
    echo 'Could not read a signing certificate SHA-256 digest from apksigner.' >&2
    exit 1
fi
# Certificate fingerprints are public metadata, never signing secrets.
printf 'APK signing certificate SHA-256:\n%s\n' "$CERTS"
if [[ $CERTS != "$EXPECTED" ]]; then
    echo 'Refusing to publish an APK with a different signing certificate.' >&2
    exit 1
fi
