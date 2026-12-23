#!/usr/bin/env bash
# Checks the built debug APK, release APK and AAB before they are published as artifacts.
# Needs: ANDROID_HOME, VERSION_NAME, VERSION_CODE, KEYSTORE_FILE, KEYSTORE_PASSWORD, KEY_ALIAS,
# BUNDLETOOL (path to the jar).
set -euo pipefail

APP_ID=io.github.tester947.colorflow
OUT=app/build/outputs
DEBUG_APK=$OUT/apk/debug/app-debug.apk
RELEASE_APK=$OUT/apk/release/app-release.apk
AAB=$OUT/bundle/release/app-release.aab
TOOLS=$ANDROID_HOME/build-tools/$(ls "$ANDROID_HOME/build-tools" | grep -E '^[0-9.]+$' | sort -V | tail -1)
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS

fail() { echo "::error::$1"; exit 1; }
expect() { [ "$2" = "$3" ] || fail "$1 is '$2', expected '$3'"; echo "ok  $1: $2"; }
attr() { sed -nE "s/.*$2='([^']*)'.*/\1/p" <<<"$1" | head -1; }

key_sha256=$(keytool -list -v -keystore "$KEYSTORE_FILE" -storepass:env KEYSTORE_PASSWORD \
    -alias "$KEY_ALIAS" 2>/dev/null | sed -nE 's/.*SHA256: (.*)/\1/p' | tr -d ':' | tr 'A-F' 'a-f')
[ -n "$key_sha256" ] || fail "The signing key could not be read"

check_apk() {
    local label=$1 apk=$2 badging package
    [ -s "$apk" ] || fail "$apk is missing"
    badging=$("$TOOLS/aapt2" dump badging "$apk")
    package=$(grep '^package:' <<<"$badging")
    expect "$label package" "$(attr "$package" ' name')" "$APP_ID"
    expect "$label version code" "$(attr "$package" versionCode)" "$VERSION_CODE"
    expect "$label version name" "$(attr "$package" versionName)" "$VERSION_NAME"
    expect "$label target SDK" "$(sed -nE "s/^targetSdkVersion:'(.*)'/\1/p" <<<"$badging")" 36
    "$TOOLS/zipalign" -c -P 16 4 "$apk" || fail "$label is not aligned for 16 KB pages"
    "$TOOLS/apksigner" verify "$apk" || fail "$label signature is not valid"
    echo "ok  $label signature and alignment"
    case $label in
        debug*) grep -q '^application-debuggable' <<<"$badging" || fail "The debug APK is not debuggable" ;;
        *) ! grep -q '^application-debuggable' <<<"$badging" || fail "The release APK is debuggable" ;;
    esac
}

check_apk "debug APK" "$DEBUG_APK"
check_apk "release APK" "$RELEASE_APK"
certs=$("$TOOLS/apksigner" verify --print-certs "$RELEASE_APK")
expect "release APK signing key" "$(sed -nE 's/.*SHA-256 digest: (.*)/\1/p' <<<"$certs" | head -1)" "$key_sha256"

[ -s "$AAB" ] || fail "$AAB is missing"
java -jar "$BUNDLETOOL" validate --bundle="$AAB" >/dev/null || fail "The AAB is not valid"
manifest() { java -jar "$BUNDLETOOL" dump manifest --bundle="$AAB" --xpath="$1"; }
expect "AAB package" "$(manifest /manifest/@package)" "$APP_ID"
expect "AAB version code" "$(manifest /manifest/@android:versionCode)" "$VERSION_CODE"
expect "AAB version name" "$(manifest /manifest/@android:versionName)" "$VERSION_NAME"
certs=$(keytool -printcert -jarfile "$AAB")
expect "AAB signing key" \
    "$(sed -nE 's/.*SHA256: (.*)/\1/p' <<<"$certs" | head -1 | tr -d ':' | tr 'A-F' 'a-f')" "$key_sha256"

for file in "$DEBUG_APK" "$RELEASE_APK" "$AAB"; do
    listing=$(unzip -l "$file")
    ! grep -qiE '\.(jks|keystore|p12)$|keystore\.properties' <<<"$listing" || fail "$file contains signing material"
done
echo "All build checks passed"
