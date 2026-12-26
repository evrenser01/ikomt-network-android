#!/usr/bin/env bash
set -euo pipefail

project_dir=$(cd "$(dirname "$0")" && pwd)
output=${1:?Pass the output APK path}
gradle=${IKOMT_GRADLE:-gradle}
: "${IKOMT_ANDROID_KEYSTORE:?Set IKOMT_ANDROID_KEYSTORE}"
: "${IKOMT_ANDROID_KEY_PASSWORD:?Set IKOMT_ANDROID_KEY_PASSWORD}"
"$gradle" -p "$project_dir" assembleRelease
apks=("$project_dir"/build/outputs/apk/release/*-release.apk)
[[ ${#apks[@]} -eq 1 && -f ${apks[0]} ]]
cp "${apks[0]}" "$output"
