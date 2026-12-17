#!/usr/bin/env bash
set -euo pipefail
: "${CLARITY_KEYSTORE:?Provide the existing release keystore path}"
: "${CLARITY_PASSWORD_FILE:?Provide the private keystore password file path}"
export PATH="$PWD/android-15:$PATH"
J=android-35/android.jar
actual=$(keytool -exportcert -alias clarity -keystore "$CLARITY_KEYSTORE" -storepass:file "$CLARITY_PASSWORD_FILE" | sha256sum | cut -d' ' -f1)
expected=$(cat signing.sha256)
[[ "$actual" == "$expected" ]] || { echo "Wrong release certificate" >&2; exit 1; }
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir "$tmp/classes" "$tmp/dex"
mkdir -p sdk
for n in api provider shared aidl; do
  if [[ ! -f sdk/$n.aar ]]; then
    curl -fsSL "https://repo.maven.apache.org/maven2/dev/rikka/shizuku/$n/13.1.5/$n-13.1.5.aar" -o "sdk/$n.aar"
  fi
done
sha256sum -c shizuku.sha256
for n in api provider shared aidl; do unzip -p "sdk/$n.aar" classes.jar > "$tmp/$n.jar"; done
java -jar ecj.jar -1.8 -proc:none -nowarn -classpath "$J:$tmp/api.jar:$tmp/provider.jar:$tmp/shared.jar:$tmp/aidl.jar" -d "$tmp/classes" Main.java Monitor.java Updates.java Demo.java Voice.java Comparison.java Scan.java ScanService.java VoiceSessions.java Curve.java
d8 --min-api 31 --lib "$J" --output "$tmp/dex" "$tmp/classes"/com/plasticbuild/clarityprobe/*.class "$tmp"/*.jar
aapt2 compile --dir res -o "$tmp/res.zip"
aapt2 link -A assets -I "$J" --manifest AndroidManifest.xml -o "$tmp/base.apk" "$tmp/res.zip"
zip -jq "$tmp/base.apk" "$tmp/dex/classes.dex"
zipalign -f 4 "$tmp/base.apk" "$tmp/aligned.apk"
apk="Clarity-$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' AndroidManifest.xml).apk"
apksigner sign --ks "$CLARITY_KEYSTORE" --ks-key-alias clarity --ks-pass "file:$CLARITY_PASSWORD_FILE" --out "$apk" "$tmp/aligned.apk"
apksigner verify --print-certs "$apk" | grep -F "certificate SHA-256 digest: $expected"
aapt dump badging "$apk" | sed -n '1,14p'
