#!/usr/bin/env bash
# Builds the Vibe Music APK on an Android phone, inside Termux: installs everything it needs, then builds.
#   bash build-apk-termux.sh
# Run it again after a project update: it pulls the new source and rebuilds, without downloading the tools again.
set -euo pipefail

REPO_URL="https://github.com/iMaBoLi/VibeMusic.git"
GRADLE_VERSION="8.9"
CMDLINE_TOOLS_ZIP="commandlinetools-linux-11076708_latest.zip"
PLATFORM="platforms;android-35"
BUILD_TOOLS="build-tools;36.0.0"
TOOLS_DIR="${TOOLS_DIR:-$HOME/.vibemusic-build}"
export ANDROID_HOME="${ANDROID_HOME:-$TOOLS_DIR/android-sdk}"

# Colors and animation only on a real terminal; logs and pipes get plain text.
if [ -t 1 ] && [ -z "${NO_COLOR:-}" ]; then
    BOLD=$'\033[1m' DIM=$'\033[2m' RESET=$'\033[0m'
    PINK=$'\033[38;5;205m' PURPLE=$'\033[38;5;135m' CYAN=$'\033[38;5;87m'
    GREEN=$'\033[38;5;84m' RED=$'\033[38;5;203m' YELLOW=$'\033[38;5;221m'
    FANCY=1
else
    BOLD="" DIM="" RESET="" PINK="" PURPLE="" CYAN="" GREEN="" RED="" YELLOW="" FANCY=0
fi
TOTAL_STEPS=5
STEP=0
LOG=""

banner() {
    printf '%s\n' "" \
        "${PURPLE}  ╭──────────────────────────────────────────────╮${RESET}" \
        "${PURPLE}  │${RESET}                                              ${PURPLE}│${RESET}" \
        "${PURPLE}  │${RESET}     ${PINK}${BOLD}🎧  V I B E   M U S I C${RESET}                  ${PURPLE}│${RESET}" \
        "${PURPLE}  │${RESET}     ${CYAN}APK Builder${RESET} ${DIM}· Termux edition${RESET}             ${PURPLE}│${RESET}" \
        "${PURPLE}  │${RESET}                                              ${PURPLE}│${RESET}" \
        "${PURPLE}  ╰──────────────────────────────────────────────╯${RESET}"
}

# A step header with an overall progress bar.
step() {
    STEP=$((STEP + 1))
    local width=30 done_part bar="" i
    done_part=$((width * (STEP - 1) / TOTAL_STEPS))
    for ((i = 0; i < width; i++)); do
        if ((i < done_part)); then bar+="█"; else bar+="░"; fi
    done
    printf '\n%s[%d/%d]%s %s%s%s\n      %s%s%s %d%%\n' "$PINK$BOLD" "$STEP" "$TOTAL_STEPS" "$RESET" \
        "$BOLD" "$*" "$RESET" "$PURPLE" "$bar" "$RESET" $((100 * (STEP - 1) / TOTAL_STEPS))
}

clock() { printf '%02d:%02d' $(($1 / 60)) $(($1 % 60)); }

# run "message" command...: the output goes to the log while a spinner and a timer run.
run() {
    local message="$1" start=$SECONDS pid i=0 status=0
    local frames=("⠋" "⠙" "⠹" "⠸" "⠼" "⠴" "⠦" "⠧" "⠇" "⠏")
    shift
    printf '\n### %s\n' "$message" >>"$LOG"
    "$@" >>"$LOG" 2>&1 </dev/null &
    pid=$!
    if ((FANCY)); then
        while kill -0 "$pid" 2>/dev/null; do
            printf '\r      %s%s%s %s %s%s%s ' "$CYAN" "${frames[i++ % 10]}" "$RESET" "$message" \
                "$DIM" "$(clock $((SECONDS - start)))" "$RESET"
            sleep 0.1
        done
    else
        printf '      ... %s\n' "$message"
    fi
    wait "$pid" || status=$?
    ((FANCY)) && printf '\r\033[K'
    if ((status != 0)); then
        printf '      %s✗ %s%s\n' "$RED" "$message" "$RESET"
        die "The command failed (exit code $status)."
    fi
    printf '      %s✓%s %s %s(%s)%s\n' "$GREEN" "$RESET" "$message" "$DIM" "$(clock $((SECONDS - start)))" "$RESET"
}

ok() { printf '      %s✓%s %s\n' "$GREEN" "$RESET" "$*"; }

memory_mb() { awk '/MemTotal/ { print int($2 / 1024) }' /proc/meminfo; }

cpu_count() {
    local cpus
    cpus=$(nproc)
    ((cpus > 2)) && cpus=2
    echo "$cpus"
}

die() {
    trap - ERR
    printf '\n%s✗ Error:%s %s\n' "$RED$BOLD" "$RESET" "$*" >&2
    if [ -n "$LOG" ] && [ -s "$LOG" ]; then
        printf '\n%sLast lines of the log:%s\n' "$YELLOW" "$RESET" >&2
        tail -n 25 "$LOG" >&2
        printf '\n%sFull log: %s%s\n' "$DIM" "$LOG" "$RESET" >&2
    fi
    printf '\n%sIf Android killed the build ("signal 9"), close other apps, keep Termux open and run it again.%s\n' "$DIM" "$RESET" >&2
    exit 1
}
trap 'die "Build stopped at line $LINENO."' ERR

# Everything runs inside main, so "curl ... | bash" reads the whole script before starting.
main() {
    banner
    [ -n "${TERMUX_VERSION:-}" ] || [[ "${PREFIX:-}" == *com.termux* ]] ||
        die "This script is made for Termux. On Ubuntu use build-apk.sh."
    case "$(uname -m)" in
        aarch64 | x86_64) ;;
        *) die "A 64-bit phone is needed (this one: $(uname -m))." ;;
    esac

    mkdir -p "$TOOLS_DIR" "$ANDROID_HOME"
    LOG="$TOOLS_DIR/build.log"
    : >"$LOG"
    local started=$SECONDS free_mb
    free_mb=$(df -Pk "$TOOLS_DIR" | awk 'NR == 2 { print int($4 / 1024) }')
    printf '\n  %sAndroid %s · %s · %s MB RAM · %s MB free%s\n' "$DIM" \
        "$(getprop ro.build.version.release 2>/dev/null || echo "?")" "$(uname -m)" "$(memory_mb)" "$free_mb" "$RESET"
    if [ ! -d "$ANDROID_HOME/platforms" ] && ((free_mb < 5000)); then
        die "About 5 GB of free storage is needed for the first build."
    fi

    # Keep the phone awake while building.
    if command -v termux-wake-lock >/dev/null; then
        termux-wake-lock </dev/null || true
        trap 'termux-wake-unlock </dev/null || true' EXIT
    fi
    # Ask for storage access now, so the APK can be copied to Downloads at the end.
    if [ ! -d "$HOME/storage/downloads" ] && command -v termux-setup-storage >/dev/null; then
        printf '\n  %sTap "Allow" if Android asks for access to files.%s\n' "$YELLOW" "$RESET"
        termux-setup-storage </dev/null || true
        sleep 5
    fi

    step "Termux packages and Java 17"
    export JAVA_HOME="$PREFIX/lib/jvm/java-17-openjdk"
    if [ -x "$JAVA_HOME/bin/javac" ] && command -v git curl unzip aapt2 >/dev/null; then
        ok "Already installed"
    else
        run "Updating the package list" apt-get update
        run "Installing Java 17, aapt2, git, curl and unzip" env DEBIAN_FRONTEND=noninteractive \
            apt-get install -y -o Dpkg::Options::=--force-confold openjdk-17 aapt2 git curl unzip
    fi
    export PATH="$JAVA_HOME/bin:$PATH"

    step "Android SDK"
    local sdkmanager="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
    if [ ! -f "$sdkmanager" ]; then
        run "Downloading the command line tools" \
            curl -fL --retry 3 -o "$TOOLS_DIR/cmdline-tools.zip" "https://dl.google.com/android/repository/$CMDLINE_TOOLS_ZIP"
        rm -rf "$ANDROID_HOME/cmdline-tools"
        mkdir -p "$ANDROID_HOME/cmdline-tools"
        unzip -q "$TOOLS_DIR/cmdline-tools.zip" -d "$ANDROID_HOME/cmdline-tools"
        mv "$ANDROID_HOME/cmdline-tools/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
        rm "$TOOLS_DIR/cmdline-tools.zip"
    fi
    if [ -d "$ANDROID_HOME/platforms/${PLATFORM#*;}" ] &&
        [ -d "$ANDROID_HOME/build-tools/${BUILD_TOOLS#*;}" ]; then
        ok "Already installed"
    else
        # "yes" ends with a broken pipe once sdkmanager is done, which is not a failure.
        run "Accepting the SDK licenses" bash -c 'yes | sh "$1" --sdk_root="$2" --licenses' _ "$sdkmanager" "$ANDROID_HOME"
        run "Installing platform 35 and build tools" sh "$sdkmanager" --sdk_root="$ANDROID_HOME" "$PLATFORM" "$BUILD_TOOLS"
    fi

    step "Gradle $GRADLE_VERSION"
    local gradle="$TOOLS_DIR/gradle-$GRADLE_VERSION/bin/gradle"
    if [ ! -f "$gradle" ]; then
        run "Downloading Gradle" \
            curl -fL --retry 3 -o "$TOOLS_DIR/gradle.zip" "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"
        run "Unpacking Gradle" unzip -qo "$TOOLS_DIR/gradle.zip" -d "$TOOLS_DIR"
        rm "$TOOLS_DIR/gradle.zip"
    else
        ok "Already installed"
    fi

    step "Project source"
    local script_dir project
    script_dir="$(cd "$(dirname "${BASH_SOURCE[0]:-.}")" && pwd)"
    if [ -f "$script_dir/app/build.gradle.kts" ]; then
        project="$script_dir"
    else
        project="$HOME/VibeMusic"
        [ -d "$project/.git" ] || run "Cloning the repository" git clone --depth 1 "$REPO_URL" "$project"
    fi
    if [ -d "$project/.git" ]; then
        local before after script_before
        before=$(git -C "$project" rev-parse --short HEAD)
        script_before=$(git -C "$project" rev-parse HEAD:build-apk-termux.sh 2>/dev/null || true)
        run "Checking for updates" git -C "$project" pull --ff-only
        after=$(git -C "$project" rev-parse --short HEAD)
        if [ "$before" = "$after" ]; then
            ok "Source is up to date ($after)"
        else
            ok "Updated: $before → $after"
            # If the update changed this script, continue with the new one.
            if [ -f "${BASH_SOURCE[0]:-}" ] && [ "$script_dir" = "$project" ] &&
                [ "$script_before" != "$(git -C "$project" rev-parse HEAD:build-apk-termux.sh 2>/dev/null || true)" ]; then
                exec bash "$project/build-apk-termux.sh"
            fi
        fi
    fi
    ok "Project folder: $project"

    step "Building the APK (the first build takes a few minutes)"
    local ram cpus heap
    ram=$(memory_mb)
    cpus=$(cpu_count)
    heap=$((ram / 3))
    ((heap < 768)) && heap=768
    ((heap > 1536)) && heap=1536
    ok "Using ${heap} MB of memory and ${cpus} CPU"
    # Android has no glibc, so Gradle's native helpers are turned off.
    export GRADLE_OPTS="-Xmx64m -XX:+UseSerialGC -Dorg.gradle.native=false"
    local jvm="-Xmx${heap}m -XX:MaxMetaspaceSize=512m -XX:ReservedCodeCacheSize=192m"
    jvm+=" -XX:+UseSerialGC -XX:ActiveProcessorCount=$cpus -Dfile.encoding=UTF-8 -Dorg.gradle.native=false"
    local out="$project/app/build/outputs/apk/release"
    rm -f "$out"/*.apk
    # One task at a time and a low priority keep the server responsive.
    run "Compiling Vibe Music" nice -n 10 sh "$gradle" -p "$project" assembleRelease --no-daemon \
        --max-workers=1 --no-parallel --no-watch-fs "-Dorg.gradle.jvmargs=$jvm" \
        -Pkotlin.compiler.execution.strategy=in-process \
        "-Pandroid.aapt2FromMavenOverride=$PREFIX/bin/aapt2"

    local apk
    apk=$(find "$out" -maxdepth 1 -name '*.apk' | head -n 1)
    [ -n "$apk" ] || die "The build finished but no APK was found."
    local copy="$HOME/storage/downloads/${apk##*/}"
    if cp "$apk" "$copy" 2>/dev/null; then
        apk="/sdcard/Download/${apk##*/}"
    else
        copy="$apk"
    fi

    local line="${PURPLE}  ──────────────────────────────────────────────${RESET}"
    printf '\n      %s%s%s 100%%\n' "$GREEN" "██████████████████████████████" "$RESET"
    printf '\n%s\n  %s🎉 APK is ready!%s\n%s\n' "$line" "$GREEN$BOLD" "$RESET" "$line"
    printf '  📦 File : %s\n' "${apk##*/}"
    printf '  📏 Size : %s\n' "$(du -h "$copy" | cut -f1)"
    printf '  ⏱  Time : %s\n' "$(clock $((SECONDS - started)))"
    printf '  🔑 SHA-256 : %s\n' "$(sha256sum "$copy" | cut -d' ' -f1)"
    printf '\n  📍 Path:\n  %s%s%s\n%s\n' "$CYAN$BOLD" "$apk" "$RESET" "$line"
    if [[ "$apk" == /sdcard/* ]]; then
        printf '  📲 To install: open Files → Downloads and tap the APK.\n'
    else
        printf '  📲 No storage access. Run termux-setup-storage, then this script again.\n'
    fi
}

main "$@"; exit
