#!/usr/bin/env bash
set -euo pipefail
test "$GITHUB_ACTIONS" = true
signer="$ANDROID_HOME/build-tools/37.0.0/apksigner"
key="$RUNNER_TEMP/smoke.p12"
export SMOKE_PASSWORD
SMOKE_PASSWORD="$(openssl rand -hex 24)"
keytool -genkeypair -keystore "$key" -alias smoke -keyalg RSA -keysize 3072 \
  -validity 2 -dname "CN=Jejak Gempa CI" -storepass:env SMOKE_PASSWORD
for module in app favorite; do
  signed="$RUNNER_TEMP/$module.apk"
  "$signer" sign --ks "$key" --ks-pass env:SMOKE_PASSWORD --out "$signed" "$module"/build/outputs/apk/release/*.apk
  "$signer" verify "$signed"
done
test -s app/build/outputs/mapping/release/mapping.txt
