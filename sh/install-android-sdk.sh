#!/usr/bin/env bash
set -euo pipefail

# ====== 用户配置区 ======
ANDROID_SDK_ROOT="${HOME}/android/sdk"        # 安装路径
ANDROID_API_LEVEL=34                           # 目标 Android 平台版本
BUILD_TOOLS_VERSION="34.0.0"                   # Build-Tools 版本
# ========================

# 1. 安装基础依赖（Java 是 sdkmanager 运行的前提）
sudo pacman -S --needed --noconfirm curl unzip jdk17-openjdk

# 2. 下载 cmdline-tools 本体（从腾讯云镜像）
mkdir -p "${ANDROID_SDK_ROOT}"
cd "${ANDROID_SDK_ROOT}"
curl -fL -C - -o clt.zip \
  "https://mirrors.cloud.tencent.com/AndroidSDK/commandlinetools-linux-13114758_latest.zip"

# 3. 解压并整理目录结构（sdkmanager 要求 cmdline-tools/latest/bin 布局）
unzip -q clt.zip
mkdir -p cmdline-tools/latest
mv cmdline-tools/* cmdline-tools/latest/ 2>/dev/null || true
rmdir cmdline-tools 2>/dev/null || true

# 4. 配置环境变量
export ANDROID_HOME="${ANDROID_SDK_ROOT}"
export PATH="${ANDROID_SDK_ROOT}/cmdline-tools/latest/bin:${PATH}"
export JAVA_HOME="${JAVA_HOME:-$(dirname $(dirname $(readlink -f $(which java))))}"

# 5. 强制后续组件也从腾讯云镜像下载
export SDK_TEST_BASE_URL="https://mirrors.cloud.tencent.com/AndroidSDK/"

# 6. 安装组件（yes 自动接受许可证）
yes | sdkmanager --install \
  "platform-tools" \
  "platforms;android-${ANDROID_API_LEVEL}" \
  "build-tools;${BUILD_TOOLS_VERSION}"

# 7. 输出环境配置提示
echo "Android SDK 已安装到: ${ANDROID_SDK_ROOT}"
echo "请将以下内容加入 ~/.bashrc 或 ~/.zshrc："
echo "export ANDROID_HOME=${ANDROID_SDK_ROOT}"
echo "export PATH=${ANDROID_SDK_ROOT}/cmdline-tools/latest/bin:\$PATH"