#!/usr/bin/env bash
# Build a signed release and publish it to the home-LAN self-update feed.
#
#   tools/publish-lan.sh            # build, verify, upload, flip version.json
#   tools/publish-lan.sh --no-build # publish the APK already in app/build
#
# Configure the deployment through environment variables or the ignored
# .publish.local.env at the repository root.
# Installed apps poll version.json there (BuildConfig.UPDATE_MANIFEST_URL)
# and offer the update when its versionCode is higher than their own.
#
# Safety checks, in order — any failure stops before devices can see anything:
#   1. The APK's signing cert matches the key every install was signed with.
#   2. Its versionCode is strictly higher than what the feed already offers
#      (a forgotten bump would otherwise "publish" an update nobody gets).
#   3. version.json is written last and moved into place atomically, so a
#      device never sees a manifest pointing at a half-uploaded APK.
#
# Overrides (env): ZOUPITV_PUBLISH_HOST (ssh alias), ZOUPITV_PUBLISH_DIR,
# ZOUPITV_UPDATE_BASE_URL, ZOUPITV_CERT_SHA256, ZOUPITV_KEEP (old APKs to keep).
set -euo pipefail

cd "$(dirname "$0")/.."

# shellcheck source=/dev/null
[[ ! -f .publish.local.env ]] || source ./.publish.local.env
HOST=${ZOUPITV_PUBLISH_HOST:?Set ZOUPITV_PUBLISH_HOST in the environment or .publish.local.env}
DIR=${ZOUPITV_PUBLISH_DIR:?Set ZOUPITV_PUBLISH_DIR in the environment or .publish.local.env}
BASE_URL=${ZOUPITV_UPDATE_BASE_URL:?Set ZOUPITV_UPDATE_BASE_URL in the environment or .publish.local.env}
export ZOUPITV_UPDATE_MANIFEST_URL="$BASE_URL/version.json"
# SHA-256 of the release cert (CN=Pickwick Home) every installed copy carries.
CERT_SHA256=${ZOUPITV_CERT_SHA256:-2fef93b80521f561d8a544131fea30d40fbfaa16ba455b3f96fb4182cc766f8a}
KEEP=${ZOUPITV_KEEP:-3}
export ANDROID_HOME=${ANDROID_HOME:-$HOME/Android/Sdk}

OUT=app/build/outputs/apk/release
APK=$OUT/zoupitv.apk
META=$OUT/output-metadata.json

if [[ ${1:-} != --no-build ]]; then
    ./gradlew --console=plain assembleRelease
fi
[[ -f $APK && -f $META ]] || { echo "No release APK at $APK — build first." >&2; exit 1; }

read -r CODE NAME < <(python3 -c '
import json, sys
e = json.load(open(sys.argv[1]))["elements"][0]
print(e["versionCode"], e["versionName"])' "$META")

# 1. Signature.
APKSIGNER=$(ls -d "$ANDROID_HOME"/build-tools/*/apksigner | sort -V | tail -1)
GOT=$("$APKSIGNER" verify --print-certs "$APK" | sed -n 's/^Signer #1 certificate SHA-256 digest: //p')
if [[ $GOT != "$CERT_SHA256" ]]; then
    echo "Refusing to publish: APK cert $GOT ≠ expected $CERT_SHA256." >&2
    echo "Devices would reject this update (signature mismatch)." >&2
    exit 1
fi

# 2. Version must move forward.
LIVE=$(curl -fsS "$BASE_URL/version.json" 2>/dev/null \
    | python3 -c 'import json,sys; print(json.load(sys.stdin)["versionCode"])' 2>/dev/null || echo 0)
if (( CODE <= LIVE )); then
    echo "Refusing to publish: versionCode $CODE ≤ feed's $LIVE." >&2
    echo "Bump versionCode and versionName in app/build.gradle.kts." >&2
    exit 1
fi

SHA=$(sha256sum "$APK" | cut -d' ' -f1)
FILE=zoupitv-$CODE.apk
MANIFEST=$(python3 -c '
import json, sys
code, name, url, sha = sys.argv[1:]
print(json.dumps({"versionCode": int(code), "versionName": name,
                  "apkUrl": url, "sha256": sha}, indent=2))' \
    "$CODE" "$NAME" "$BASE_URL/$FILE" "$SHA")

echo "Publishing ZoupiTV $NAME ($CODE) → $BASE_URL/$FILE"

# 3. Upload the APK, prove devices can download it at the advertised URL,
#    and only then flip the manifest atomically.
ssh "$HOST" "mkdir -p '$DIR' && cat > '$DIR/.$FILE.part'" < "$APK"
ssh "$HOST" "set -e; cd '$DIR'
    echo '$SHA  .$FILE.part' | sha256sum -c --quiet
    chmod 644 '.$FILE.part' && mv '.$FILE.part' '$FILE'"
SERVED=$(curl -fsS "$BASE_URL/$FILE" | sha256sum | cut -d' ' -f1 || true)
if [[ $SERVED != "$SHA" ]]; then
    echo "Refusing to flip version.json: $BASE_URL/$FILE doesn't serve the uploaded APK." >&2
    echo "Check ZOUPITV_UPDATE_BASE_URL matches ZOUPITV_PUBLISH_DIR on $HOST." >&2
    exit 1
fi
ssh "$HOST" "set -e; cd '$DIR'
    cp '$FILE' .zoupitv.apk.part && mv .zoupitv.apk.part zoupitv.apk
    cat > .version.json.part <<'JSON'
$MANIFEST
JSON
    chmod 644 .version.json.part && mv .version.json.part version.json
    ls -1t zoupitv-*.apk | tail -n +$((KEEP + 1)) | xargs -r rm -f"

# Read back what devices will see.
curl -fsS "$BASE_URL/version.json"
curl -fsS -o /dev/null -w "APK: HTTP %{http_code}, %{size_download} bytes, %{content_type}\n" "$BASE_URL/$FILE"
