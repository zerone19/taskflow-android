#!/usr/bin/env bash
# Build before launching the isolated emulator to limit peak RAM usage.
set -euo pipefail
cd "$(dirname "$0")/.."
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
if [[ -z "$sdk" && -r local.properties ]]; then
    sdk=$(sed -n 's/^sdk.dir=//p' local.properties | head -1)
fi
sdk=${sdk:-"$HOME/Android/Sdk"}
adb="$sdk/platform-tools/adb"
emu="$sdk/emulator/emulator"
port=${EMULATOR_PORT:-5582}
serial="emulator-$port"
if [[ ! -x "$adb" || ! -x "$emu" ]]; then
    echo "Periksa lokasi SDK Android di ANDROID_HOME." >&2
    exit 1
fi
avd=${AVD_NAME:-$("$emu" -list-avds | head -1)}
[[ -n "$avd" ]] || { echo "AVD tidak ditemukan." >&2; exit 1; }

./gradlew assembleDebug assembleDebugAndroidTest "$@"
if "$adb" devices | awk '{print $1}' | grep -Fxq "$serial"; then
    echo "Port sudah dipakai. Pilih EMULATOR_PORT lain." >&2
    exit 1
fi
mkdir -p build
"$emu" -avd "$avd" -port "$port" -read-only -no-window -no-snapshot -no-audio \
    -gpu off -feature -Vulkan -camera-back none -camera-front none >build/ui-emulator.log 2>&1 &
pid=$!
cleanup() {
    if kill -0 "$pid" 2>/dev/null; then
        kill -TERM "$pid" 2>/dev/null || true
        wait "$pid" || true
    fi
}
trap cleanup EXIT
device() { "$adb" -s "$serial" "$@"; }
deadline=$((SECONDS + 360))
until [[ $(device shell getprop sys.boot_completed 2>/dev/null | tr -d '\r') == 1 ]]; do
    if ! kill -0 "$pid" 2>/dev/null || ((SECONDS >= deadline)); then
        echo "Emulator gagal boot. Periksa build/ui-emulator.log." >&2
        exit 1
    fi
    sleep 3
done
echo "Emulator $avd siap."
device shell input keyevent KEYCODE_WAKEUP
device shell wm dismiss-keyguard
device install -r -t app/build/outputs/apk/debug/app-debug.apk
device install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
run_suite() {
    local args=()
    if [[ -n "${TEST_CLASS:-}" ]]; then args=(-e class "$TEST_CLASS"); fi
    if [[ "${TEST_DELIVERY:-0}" == 1 ]]; then
        if (( $(device shell getprop ro.build.version.sdk | tr -d '\r') >= 33 )); then
            device shell pm grant com.taskflow.app android.permission.POST_NOTIFICATIONS
        fi
        args+=(-e testDelivery true)
    fi
    device shell am instrument -w "${args[@]}" com.taskflow.app.test/androidx.test.runner.AndroidJUnitRunner \
        | tee build/ui-tests.log
}
# A cold emulator may reach sys.boot_completed before the system is responsive.
device shell am wait-for-broadcast-idle
run_suite
if grep -q 'shortMsg=Process crashed' build/ui-tests.log; then
    device logcat -d -s ActivityManager AndroidRuntime >build/ui-startup.log
    if grep -E 'com.taskflow.app/.*failed to complete startup' build/ui-startup.log >/dev/null &&
        ! grep -q '^com.taskflow.app.*:' build/ui-tests.log; then
        echo "Android menghentikan proses saat startup sebelum tes pertama. Mencoba sekali lagi."
        sleep 10
        run_suite
    fi
fi
grep -Eq '^OK \([1-9][0-9]* tests?\)' build/ui-tests.log
