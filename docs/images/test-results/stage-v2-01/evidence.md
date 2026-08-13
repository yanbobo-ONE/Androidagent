# 阶段 01 脱敏证据索引

日期：2026-08-13

工作目录：`/Users/yanbo/project/android-agent`

最终结论：`VERIFIED`

## 命令结果

| 检查 | 命令摘要 | 退出码 | 结果 |
| --- | --- | ---: | --- |
| Gradle 环境 | `./gradlew --version` | 0 | Gradle 8.11.1，JVM 17.0.20 |
| 工程结构 | `./gradlew projects --console=plain` | 0 | 仅 `:fake-ticket-app` 与 `:android-agent` |
| 实际任务 | 根项目与两模块 `tasks --all` | 0 | 所需测试、Lint、构建、connected task 存在；`wrapper` 仅在根项目 |
| 双模块 JVM 测试 | 两模块 `testDebugUnitTest --rerun-tasks` | 0 | 69 + 82 个测试通过，无失败/错误/跳过 |
| Debug 与测试 APK 构建 | 两模块 `assembleDebug`、`assembleDebugAndroidTest` | 0 | 四个 APK 生成成功 |
| Lint 红态 | AndroidAgent `lintDebug --rerun-tasks`（修复前） | 1 | 7 个 `NewApi` errors |
| Lint 绿态 | 两模块 `lintDebug --rerun-tasks`（修复后） | 0 | FakeTicket 0 errors；AndroidAgent 0 errors |
| FakeTicket 真机测试 | 固定 vivo 序列号运行 `connectedDebugAndroidTest` | 1 | 真机拒绝 ADB 安装；0 个测试执行 |
| FakeTicket 真机重验 | 允许安装后重新运行同一命令 | 人工终止 | 安装成功并启动 1 个测试，但长期挂起且未正常完成 |
| tracing 依赖红绿 | 四条 debug 运行时配置与 `javap` | 0 | 1.0.0 缺少 runner 所需方法；升级后四条配置均为 1.1.0 |
| tracing 修复后真机重验 | 固定 vivo 运行 FakeTicket `connectedDebugAndroidTest` | 1 | tracer 正常注册；ActivityScenario 启动前挂起，诊断清理导致 instrumentation 终止 |
| vivo 兼容启动最终重验 | 固定 vivo 分别运行两模块 `connectedDebugAndroidTest` | 0 / 0 | 两模块各 1 个测试通过，无失败/错误/跳过 |
| release 证书门禁 | `:android-agent:preReleaseBuild --rerun-tasks` | 1（预期） | 缺少 release 允许摘要时阻断构建 |
| 调试签名一致性 | `apksigner verify --print-certs` 与生成字段比较 | 0 | 一致；摘要值未保存 |
| 错误签名负向 | `TargetAppIdentityVerifierTest` | 0 | 未批准摘要以 `SIGNATURE_MISMATCH` 拒绝 |
| 人工冷启动与旋转 | 两主 APK 安装、冷启动、`ROTATION_0/1` UI 核对 | 0 | 两应用前台包和首屏文字正确；设备设置已恢复 |

## 首次失败与修复证据

AndroidAgent Lint 首次报告 `AccessibilityScreenshotSource.kt` 在 `minSdk = 26` 下直接调用 API 28/29/30 接口，共 7 个 `NewApi` errors。为受 API 30 分支保护的私有实现增加最低 API 注解后，同一命令和双模块 Lint 均通过。最终完整本地报告位于：

- `android-agent/build/reports/lint-results-debug.html`
- `android-agent/build/intermediates/lint_intermediate_text_report/debug/lintReportDebug/lint-results-debug.txt`

最终 FakeTicketApp Lint 为 0 errors、6 warnings；AndroidAgent 为 0 errors、47 warnings。

## 真机阻塞证据

vivo V2453A（Android 16 / API 36）安装 FakeTicketApp Debug APK 时返回 `INSTALL_FAILED_ABORTED: User rejected permissions`。Gradle 报告 `Finished 0 tests`，没有把安装失败计作测试通过。

- `fake-ticket-app/build/reports/androidTests/connected/debug/index.html`
- `fake-ticket-app/build/outputs/androidTest-results/connected/debug/`

## 未执行项

AndroidAgent 真机测试、两个应用的人工启动与旋转验证未执行。第二次重验时 FakeTicketApp 安装已经成功，但启动测试长期挂起，规范要求停止。

## 真机重验失败证据

第二次执行中 AndroidJUnitRunner 发现并启动 `showsHomeScreenAfterLaunch`，但长期停留在 0/1 completed。设备日志出现 `androidx.tracing.Trace.forceEnableAppTracing()` 的 `NoSuchMethodError`，当前运行时依赖树解析为 `androidx.tracing:tracing:1.0.0`。为释放残留测试进程，人工中断 Gradle 并仅停止自研 FakeTicketApp 及测试包；UTP 随会话结束完成包清理，当前设备已找不到这两个包。因此该次执行不能视为测试通过。

- `fake-ticket-app/build/outputs/androidTest-results/connected/debug/V2453A - 16/test-result.textproto`
- `fake-ticket-app/build/outputs/androidTest-results/connected/debug/V2453A - 16/testlog/test-results.log`
- `fake-ticket-app/build/outputs/androidTest-results/connected/debug/V2453A - 16/logcat-com.yanbo.faketicket.MainActivityTest-showsHomeScreenAfterLaunch.txt`

本文件不包含设备序列号、证书摘要、原始截图、节点树、OCR 原文、账号或个人信息。

## tracing 修复后的剩余失败

两个模块的 Debug 主运行时和测试运行时已统一解析 `androidx.tracing:tracing:1.1.0`；真机日志确认 AndroidX tracer 正常注册，不再出现 `forceEnableAppTracing()` 的 `NoSuchMethodError`。

本轮静态重验中 FakeTicketApp Lint 为 0 errors / 6 warnings，AndroidAgent 为 0 errors / 50 warnings。

随后 FakeTicket 真机测试仍长期停留在 0/1 completed。设备没有收到 ActivityScenario 发出的 FakeTicket Activity 启动请求，前台保持 AndroidAgent；ADB 手动启动 FakeTicket MainActivity 可在 624 ms 内完成。为匹配规则 intent 而执行的自研包 `force-stop` 终止了 instrumentation，因此最终 `Process crashed` 是诊断动作结果，不是应用自行崩溃结论。

- `fake-ticket-app/build/reports/androidTests/connected/debug/index.html`
- `fake-ticket-app/build/outputs/androidTest-results/connected/debug/V2453A - 16/test-result.textproto`
- `fake-ticket-app/build/outputs/androidTest-results/connected/debug/V2453A - 16/logcat-com.yanbo.faketicket.MainActivityTest-showsHomeScreenAfterLaunch.txt`

## 最终通过证据

vivo V2453A（Android 16 / API 36）上，启动测试改为通过 AndroidJUnitRunner 的 `UiAutomation` 发出明确的自研 launcher component，避开厂商对 `Instrumentation.startActivitySync()` 的冻结行为。FakeTicketApp 与 AndroidAgent 的 connected XML 均为 `tests=1`、`failures=0`、`errors=0`、`skipped=0`。

两个主 APK 重新安装后，FakeTicketApp 冷启动为 516 ms，AndroidAgent 冷启动为 633 ms；两个应用在 `ROTATION_0` 与 `ROTATION_1` 下分别保留“首页”和“Agent 控制台”，且前台包正确。设备已恢复锁定竖屏，临时 UI dump 已删除。

最终本地报告：

- `fake-ticket-app/build/reports/androidTests/connected/debug/index.html`
- `android-agent/build/reports/androidTests/connected/debug/index.html`
- `fake-ticket-app/build/reports/tests/testDebugUnitTest/index.html`
- `android-agent/build/reports/tests/testDebugUnitTest/index.html`
- `fake-ticket-app/build/reports/lint-results-debug.html`
- `android-agent/build/reports/lint-results-debug.html`

安全负向包括：错误签名摘要以 `SIGNATURE_MISMATCH` 拒绝；release 缺少显式摘要时构建预检查按预期失败；Debug APK 公开证书与 build-generated 允许值格式正确且一致；仓库敏感文件扫描无匹配。真实大麦不属于阶段 01 验收，本轮没有对其页面执行读取、输入或点击。
