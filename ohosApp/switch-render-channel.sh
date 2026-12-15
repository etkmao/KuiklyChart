#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR=$(cd "$(dirname "$0")" || exit 1; pwd)
ENTRY_DIR="${SCRIPT_DIR}/entry"
OH_PACKAGE_FILE="${ENTRY_DIR}/oh-package.json5"
OHPMRC_FILE="${SCRIPT_DIR}/.ohpmrc"

OPEN_RENDER_PKG='@kuikly-open/render'
OPEN_RENDER_VERSION='2.30.0'
INTERNAL_RENDER_PKG='@kuikly/render'
INTERNAL_RENDER_VERSION='2.30.0-beta'

OPEN_REGISTRY='registry=https://ohpm.openharmony.cn/ohpm/'
INTERNAL_REGISTRY='registry=https://ohpm.openharmony.cn/ohpm/,https://mirrors.tencent.com/#/private/ohpm/'
INTERNAL_SCOPE_REGISTRY='@kuikly:registry=https://mirrors.tencent.com/#/private/ohpm/'

RUN_INSTALL='false'
TARGET_CHANNEL=''

usage() {
  echo "Usage: switch-render-channel.sh -c <open|internal> [-i true|false]"
  echo "  -c, --channel   target render channel"
  echo "  -i, --install   run 'ohpm install' after replace (default: false)"
}

while [[ "$#" -gt 0 ]]; do
  case "$1" in
  -c|--channel)
    shift
    TARGET_CHANNEL="${1:-}"
    ;;
  -i|--install)
    shift
    RUN_INSTALL="${1:-false}"
    ;;
  -h|--help)
    usage
    exit 0
    ;;
  *)
    echo "Unknown arg: $1"
    usage
    exit 1
    ;;
  esac
  shift
done

if [[ -z "${TARGET_CHANNEL}" ]]; then
  echo "channel is required"
  usage
  exit 1
fi

if [[ "${TARGET_CHANNEL}" != "open" && "${TARGET_CHANNEL}" != "internal" ]]; then
  echo "channel must be open or internal"
  exit 1
fi

if [[ ! -f "${OH_PACKAGE_FILE}" ]]; then
  echo "missing file: ${OH_PACKAGE_FILE}"
  exit 1
fi

if [[ ! -f "${OHPMRC_FILE}" ]]; then
  echo "missing file: ${OHPMRC_FILE}"
  exit 1
fi

replace_all_files() {
  local from="$1"
  local to="$2"

  find "${ENTRY_DIR}/src/main/ets" -type f -name "*.ets" -exec sed -i '' "s#${from}#${to}#g" {} +
  sed -i '' "s#${from}#${to}#g" "${ENTRY_DIR}/src/main/cpp/CMakeLists.txt"
}

if [[ "${TARGET_CHANNEL}" == "internal" ]]; then
  replace_all_files "${OPEN_RENDER_PKG}" "${INTERNAL_RENDER_PKG}"
  sed -i '' "s#\"${INTERNAL_RENDER_PKG}\": '[^']*'#\"${INTERNAL_RENDER_PKG}\": '${INTERNAL_RENDER_VERSION}'#g" "${OH_PACKAGE_FILE}"
  sed -i '' "s#\"${OPEN_RENDER_PKG}\": '[^']*'#\"${INTERNAL_RENDER_PKG}\": '${INTERNAL_RENDER_VERSION}'#g" "${OH_PACKAGE_FILE}"
  printf "%s\n%s\n" "${INTERNAL_REGISTRY}" "${INTERNAL_SCOPE_REGISTRY}" > "${OHPMRC_FILE}"
  echo "Switched OHOS render channel to internal"
else
  replace_all_files "${INTERNAL_RENDER_PKG}" "${OPEN_RENDER_PKG}"
  sed -i '' "s#\"${OPEN_RENDER_PKG}\": '[^']*'#\"${OPEN_RENDER_PKG}\": '${OPEN_RENDER_VERSION}'#g" "${OH_PACKAGE_FILE}"
  sed -i '' "s#\"${INTERNAL_RENDER_PKG}\": '[^']*'#\"${OPEN_RENDER_PKG}\": '${OPEN_RENDER_VERSION}'#g" "${OH_PACKAGE_FILE}"
  printf "%s\n" "${OPEN_REGISTRY}" > "${OHPMRC_FILE}"
  echo "Switched OHOS render channel to open"
fi

if [[ "${RUN_INSTALL}" == "true" ]]; then
  (cd "${ENTRY_DIR}" && ohpm install)
fi

echo "Done."
