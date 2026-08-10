#!/bin/bash
# Android Agent 模拟器一键配置脚本
# 使用方法: bash setup-emulator.sh

echo "=== Android Agent 模拟器配置 ==="

# 1. 检查 ADB 连接
echo "检查 ADB 连接..."
adb devices || { echo "错误: 未检测到设备"; exit 1; }

# 2. 安装 APK
echo "安装 FakeTicketApp..."
adb install -r fake-ticket-app/build/outputs/apk/debug/fake-ticket-app-debug.apk

echo "安装 AndroidAgent..."
adb install -r android-agent/build/outputs/apk/debug/android-agent-debug.apk

# 3. 授权无障碍服务
echo "授权无障碍服务..."
adb shell settings put secure accessibility_enabled 1
adb shell settings put secure enabled_accessibility_services com.yanbo.androidagent/com.yanbo.androidagent.accessibility.AgentAccessibilityService

# 4. 验证授权
echo "验证授权状态..."
adb shell settings get secure accessibility_enabled
adb shell settings get secure enabled_accessibility_services

# 5. 启动应用
echo "启动 FakeTicketApp..."
adb shell am start -n com.yanbo.faketicket/.MainActivity

sleep 2

echo "启动 AndroidAgent..."
adb shell am start -n com.yanbo.androidagent/.MainActivity

echo "=== 配置完成 ==="
echo "请在 AndroidAgent 中点击'启动任务'按钮"
