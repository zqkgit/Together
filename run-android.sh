#!/bin/bash
# 一键启动 Android 模拟器 + 编译安装启动 app
# 用法：./run-android.sh
set -e

SDK="$HOME/Library/Android/sdk"
EMULATOR="$SDK/emulator/emulator"
ADB="$SDK/platform-tools/adb"
AVD="Medium_Phone_API_35"
PKG="com.together.app"

# 1. 清理可能残留的快照锁（避免 snapshot pending timeout）
echo "🧹 清理 AVD 锁文件..."
rm -f "$HOME/.android/avd/$AVD.avd/"*.lock 2>/dev/null || true

# 2. 已有设备在线则跳过启动
if "$ADB" devices | grep -qw "emulator"; then
  echo "✅ 已有模拟器在线，跳过启动"
else
  echo "🚀 启动模拟器 $AVD ..."
  "$EMULATOR" -avd "$AVD" -no-snapshot -no-boot-anim > /tmp/emulator.log 2>&1 &
  EMU_PID=$!
  echo "   （模拟器窗口稍后弹出，PID=$EMU_PID，日志在 /tmp/emulator.log）"
fi

# 3. 等待开机完成（最多 180 秒）
echo "⏳ 等待模拟器开机..."
"$ADB" wait-for-device
for i in $(seq 1 60); do
  if [ "$("$ADB" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; then
    echo "✅ 开机完成"
    break
  fi
  sleep 3
done

# 4. 编译安装
cd "$(dirname "$0")/TogetherCode/Together_android"
echo "🔨 编译安装 app..."
./gradlew installDebug

# 5. 启动 app（resolve-activity 返回的已是完整 component，不要再拼包名）
echo "📱 启动 $PKG ..."
ACTIVITY=$("$ADB" shell cmd package resolve-activity --brief \
  -a android.intent.action.MAIN -c android.intent.category.LAUNCHER "$PKG" \
  | tail -1 | tr -d '\r')
if [ -z "$ACTIVITY" ]; then
  echo "❌ 未找到 launcher activity"
  exit 1
fi
"$ADB" shell am start -n "$ACTIVITY"
echo "✅ 完成。app 已启动，接口地址自动用 http://10.0.2.2:3001 连接 Mac 后端"