#!/usr/bin/env bash
# Builds the Vibe Music APK on a fresh Ubuntu machine: installs everything it needs, then builds.
#   bash build-apk.sh
set -euo pipefail

REPO_URL="https://github.com/iMaBoLi/VibeMusic.git"
GRADLE_VERSION="8.9"
CMDLINE_TOOLS_ZIP="commandlinetools-linux-11076708_latest.zip"
PLATFORM="platforms;android-35"
BUILD_TOOLS="build-tools;36.0.0"
TOOLS_DIR="${TOOLS_DIR:-$HOME/.vibemusic-build}"
export ANDROID_HOME="${ANDROID_HOME:-$TOOLS_DIR/android-sdk}"

step() { printf '\n\033[1;35m==> %s\033[0m\n' "$*"; }
die() { printf '\n\033[1;31mخطا: %s\033[0m\n' "$*" >&2; exit 1; }
trap 'die "ساخت متوقف شد (خط $LINENO). پیام‌های بالا دلیلش را نشان می‌دهند."' ERR

# Everything runs inside main, so "curl ... | bash" reads the whole script before starting.
main() {
    # Google ships the Android build tools for x86_64 only.
    [ "$(uname -m)" = "x86_64" ] || die "فقط روی پردازنده‌ی x86_64 کار می‌کند (این دستگاه: $(uname -m))."
    command -v apt-get >/dev/null || die "این اسکریپت برای اوبونتو و دبیان است."

    step "۱ از ۵: نصب بسته‌های پایه و Java 17"
    local sudo=""
    if [ "$(id -u)" -ne 0 ]; then
        command -v sudo >/dev/null || die "با کاربر root اجرا کنید یا sudo نصب کنید."
        sudo="sudo"
    fi
    $sudo apt-get update -qq </dev/null
    $sudo env DEBIAN_FRONTEND=noninteractive apt-get install -y -qq \
        ca-certificates curl unzip git openjdk-17-jdk-headless </dev/null
    export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
    export PATH="$JAVA_HOME/bin:$PATH"
    mkdir -p "$TOOLS_DIR" "$ANDROID_HOME"

    step "۲ از ۵: دانلود Android SDK"
    local sdkmanager="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
    if [ ! -x "$sdkmanager" ]; then
        curl -fL --retry 3 -o "$TOOLS_DIR/cmdline-tools.zip" "https://dl.google.com/android/repository/$CMDLINE_TOOLS_ZIP"
        rm -rf "$ANDROID_HOME/cmdline-tools"
        mkdir -p "$ANDROID_HOME/cmdline-tools"
        unzip -q "$TOOLS_DIR/cmdline-tools.zip" -d "$ANDROID_HOME/cmdline-tools"
        mv "$ANDROID_HOME/cmdline-tools/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
        rm "$TOOLS_DIR/cmdline-tools.zip"
    fi
    # "yes" ends with a broken pipe once sdkmanager is done, which is not a failure.
    (set +o pipefail; yes | "$sdkmanager" --licenses >/dev/null)
    "$sdkmanager" "platform-tools" "$PLATFORM" "$BUILD_TOOLS" </dev/null >/dev/null

    step "۳ از ۵: دانلود Gradle $GRADLE_VERSION"
    local gradle="$TOOLS_DIR/gradle-$GRADLE_VERSION/bin/gradle"
    if [ ! -x "$gradle" ]; then
        curl -fL --retry 3 -o "$TOOLS_DIR/gradle.zip" "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"
        unzip -qo "$TOOLS_DIR/gradle.zip" -d "$TOOLS_DIR"
        rm "$TOOLS_DIR/gradle.zip"
    fi

    step "۴ از ۵: آماده‌سازی سورس پروژه"
    local script_dir project
    script_dir="$(cd "$(dirname "${BASH_SOURCE[0]:-.}")" && pwd)"
    if [ -f "$script_dir/app/build.gradle.kts" ]; then
        project="$script_dir"
    else
        project="$HOME/VibeMusic"
        if [ -d "$project/.git" ]; then
            git -C "$project" pull --ff-only
        else
            git clone --depth 1 "$REPO_URL" "$project"
        fi
    fi
    echo "پوشه‌ی پروژه: $project"

    step "۵ از ۵: ساخت APK (بار اول چند دقیقه طول می‌کشد)"
    # Give Gradle about half of the memory, between 1 and 3 GB, so small servers do not run out.
    local heap
    heap=$(awk '/MemTotal/ { m = int($2 / 2048); if (m < 1024) m = 1024; if (m > 3072) m = 3072; print m }' /proc/meminfo)
    local out="$project/app/build/outputs/apk/release"
    rm -f "$out"/*.apk
    "$gradle" -p "$project" assembleRelease --no-daemon --max-workers=2 \
        "-Dorg.gradle.jvmargs=-Xmx${heap}m -Dfile.encoding=UTF-8" \
        -Pkotlin.compiler.execution.strategy=in-process </dev/null

    local apk
    apk=$(find "$out" -maxdepth 1 -name '*.apk' | head -n 1)
    [ -n "$apk" ] || die "ساخت تمام شد ولی فایل APK پیدا نشد."
    printf '\n\033[1;32m✅ APK ساخته شد:\033[0m\n%s\n(حجم: %s)\n' "$apk" "$(du -h "$apk" | cut -f1)"
}

main "$@"
