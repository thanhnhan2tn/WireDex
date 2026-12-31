#!/usr/bin/env bash
set -euo pipefail

project="$(cd "$(dirname "$0")" && pwd)"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$sdk" ]]; then
    echo 'Set ANDROID_HOME to an SDK with platform 36 and build-tools 36.0.0.' >&2
    exit 1
fi
if [[ -n "${JAVA_HOME:-}" ]]; then
    export PATH="$JAVA_HOME/bin:$PATH"
fi

tools="$sdk/build-tools/36.0.0"
android_jar="$sdk/platforms/android-36/android.jar"
if [[ ! -x "$tools/aapt2" || ! -f "$android_jar" ]]; then
    echo 'Missing Android SDK platform 36 or build-tools 36.0.0.' >&2
    exit 1
fi

source="$project/app/src/main"
build="$project/build"
mkdir -p "$build"
scratch="$(mktemp -d "$build/assemble.XXXXXX")"
trap 'rm -rf "$scratch"' EXIT
mkdir -p "$scratch"/{generated,classes,dex}

manifest="$source/AndroidManifest.xml"
apk_name="Wired-Desktop.apk"
link_args=()
if [[ "${1:-}" == "--dock-test" ]]; then
    manifest="$scratch/AndroidManifest.xml"
    apk_name="WireDex-Dock-Test.apk"
    sed -e 's/io.github.thanhnhan2tn.wireddesktop.shizuku/io.github.thanhnhan2tn.wireddesktop.docktest.shizuku/' \
        -e 's/io.github.thanhnhan2tn.wireddesktop.workspace/io.github.thanhnhan2tn.wireddesktop.docktest.workspace/' \
        -e 's/android:label="@string\/app_name"/android:label="WireDex Dock Test"/' \
        "$source/AndroidManifest.xml" > "$manifest"
    link_args+=(--rename-manifest-package io.github.thanhnhan2tn.wireddesktop.docktest)
fi

"$tools/aapt2" compile --dir "$source/res" -o "$scratch/resources.zip"
"$tools/aapt2" link -I "$android_jar" --manifest "$manifest" ${link_args[@]+"${link_args[@]}"} \
    --java "$scratch/generated" -o "$scratch/unsigned.apk" "$scratch/resources.zip"
"$tools/aidl" --lang=java -I"$source/aidl" --out="$scratch/generated" \
    "$source/aidl/io/github/thanhnhan2tn/wireddesktop/IExternalMouse.aidl"

javac --release 8 -classpath "$android_jar:$project/lib/*" -d "$scratch/classes" \
    "$source"/java/io/github/thanhnhan2tn/wireddesktop/*.java \
    "$scratch"/generated/io/github/thanhnhan2tn/wireddesktop/*.java
jar cf "$scratch/classes.jar" -C "$scratch/classes" .
"$tools/d8" --min-api 29 --lib "$android_jar" --output "$scratch/dex" \
    "$scratch/classes.jar" "$project"/lib/*.jar
zip -qj "$scratch/unsigned.apk" "$scratch/dex/classes.dex"
mkdir -p "$scratch/META-INF"
cp "$project/lib/SHIZUKU-LICENSE.txt" "$scratch/META-INF/SHIZUKU-LICENSE.txt"
(cd "$scratch" && zip -q unsigned.apk META-INF/SHIZUKU-LICENSE.txt)
"$tools/zipalign" -f 4 "$scratch/unsigned.apk" "$scratch/aligned.apk"

keystore="$build/debug.keystore"
if [[ ! -f "$keystore" ]]; then
    keytool -genkeypair -keystore "$scratch/debug.keystore" -storepass android -keypass android \
        -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 3650 \
        -dname 'CN=Wired Desktop Debug,O=Android,C=US'
    mv -n "$scratch/debug.keystore" "$keystore"
fi

"$tools/apksigner" sign --ks "$keystore" --ks-key-alias androiddebugkey \
    --ks-pass pass:android --key-pass pass:android \
    --out "$scratch/Wired-Desktop.apk" "$scratch/aligned.apk"
"$tools/apksigner" verify "$scratch/Wired-Desktop.apk"
mv "$scratch/Wired-Desktop.apk" "$build/$apk_name"
echo "$build/$apk_name"
