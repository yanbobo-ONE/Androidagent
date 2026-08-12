# 阶段 01 脱敏证据索引

日期：2026-08-12

工作目录：`/Users/yanbo/project/android-agent`

最终结论：`FAILED`

## 命令结果

| 检查 | 命令摘要 | 退出码 | 结果 |
| --- | --- | ---: | --- |
| Gradle 环境 | `./gradlew --version` | 0 | Gradle 8.11.1，JVM 17.0.20 |
| 工程结构 | `./gradlew projects --console=plain` | 0 | 仅 `:fake-ticket-app` 与 `:android-agent` |
| 实际任务 | 根项目与两模块 `tasks --all` | 0 | 所需测试、Lint、构建、connected task 存在；`wrapper` 仅在根项目 |
| 双模块 JVM 测试 | 两模块 `testDebugUnitTest --rerun-tasks` | 0 | 69 + 79 个测试通过 |
| Debug 构建 | 两模块 `assembleDebug` | 0 | 两个 APK 生成成功 |
| Lint | 两模块 `lintDebug` 串行重验 | 1 | FakeTicket 0 errors；AndroidAgent 7 errors |
| release 证书门禁 | `:android-agent:preReleaseBuild --rerun-tasks` | 1（预期） | 缺少 release 允许摘要时阻断构建 |
| 调试签名一致性 | `apksigner verify --print-certs` 与生成字段比较 | 0 | 一致；摘要值未保存 |

## 失败证据

AndroidAgent Lint 报告 `AccessibilityScreenshotSource.kt` 在 `minSdk = 26` 下直接调用 API 28/29/30 接口，共 7 个 `NewApi` errors、47 个 warnings。完整本地报告位于：

- `android-agent/build/reports/lint-results-debug.html`
- `android-agent/build/intermediates/lint_intermediate_text_report/debug/lintReportDebug/lint-results-debug.txt`

FakeTicketApp Lint 为 0 errors、6 warnings，报告位于 `fake-ticket-app/build/reports/lint-results-debug.html`。

## 未执行项

已通过 `adb devices -l` 确认 vivo V2453A（Android 16 / API 36）和模拟器在线。由于 Lint 硬门禁失败，未执行 APK 安装、启动、旋转、instrumented test 或任何屏幕动作。

本文件不包含设备序列号、证书摘要、原始截图、节点树、OCR 原文、账号或个人信息。
