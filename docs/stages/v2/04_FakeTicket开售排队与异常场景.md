# 阶段 04：FakeTicket 开售排队与异常场景

- 状态：`VERIFIED`
- 负责人：Codex
- 开始时间：2026-08-13
- 完成时间：2026-08-13
- 前置：阶段 03 `VERIFIED`

## 目标

实现可控未开售/开售、排队成功/失败/超时、售罄、网络错误、阻断弹窗、登录失效、风控、验证码和未知页 fixture，均可重置到固定初态。

## 允许路径

`fake-ticket-app/src/**`、测试专用场景入口、阶段证据、本文件和总览状态。

## 门禁

模型和 Compose 测试覆盖每个转换与重置；release 不暴露场景注入；排队 fixture 不依赖固定不可控网络。所有测试、Lint、assemble 和真机人工注入通过。

## 实现结果

- `FakeSaleClock`、七票档库存与场景控制器提供未开售、已开售、售罄及统一固定初态重置。
- 排队 fixture 覆盖等待到成功、失败、超时三个确定性结果；失败/超时暴露 `page_queue_failed`，所有状态暴露 `text_queue_status`。
- 独立页面覆盖网络错误、登录失效、风控、验证码和未知页；阻断场景使用带 `dialog_blocking` 与 `action_dismiss_dialog` 的真实 Compose 弹窗。
- Debug 构建允许从测试 Intent 注入已知枚举；Release 构建策略拒绝全部场景注入，未知值在所有构建中均拒绝。
- 全部 fixture 使用本地内存状态，不连接网络；每个场景均可经 `action_reset_scenario` 回到首页固定初态。

## 验证结果

工作目录均为仓库根目录。

- `./gradlew :fake-ticket-app:testDebugUnitTest :fake-ticket-app:testReleaseUnitTest :fake-ticket-app:lintDebug :fake-ticket-app:lintRelease :fake-ticket-app:assembleDebug :fake-ticket-app:assembleRelease`：退出码 0；Debug/Release 各 93 条单元测试通过，两种构建的 Lint 与 APK assemble 通过。
- `ANDROID_SERIAL=emulator-5554 ./gradlew :fake-ticket-app:connectedDebugAndroidTest`：退出码 0；Pixel 6 AVD、Android 14，12/12 条 instrumented test 通过，包含横竖屏恢复与阶段 04 三条 Compose fixture 测试。
- `ANDROID_SERIAL=10AF5C1FCL001TZ ./gradlew :fake-ticket-app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.yanbo.faketicket.FakeTicketScenarioFixtureTest`：退出码 0；vivo V2453A、Android 16/API 36，3/3 条阶段 04 真机测试通过。
- 显式安装 app/test APK 后执行 `adb ... shell am instrument ... FakeTicketScenarioFixtureTest#capturesSelectedStage04Evidence`：退出码 0，`OK (1 test)`；验证 Debug 手工场景注入并保留选定截图。
- Release 负向验证由 `ScenarioBuildPolicyTest` 在 `testReleaseUnitTest` 中执行：`BuildConfig.DEBUG=false` 时 `CAPTCHA` 等已知值仍返回 `null`。

## 失败修复

- vivo 首次安装在熄屏锁定状态返回 `INSTALL_FAILED_ABORTED: User rejected permissions`；解锁设备并由用户允许 USB 安装后，相同 APK 安装成功，随后真机用例通过。未绕过 Android 安全确认。
- 初版阻断场景只是普通页面，Compose 契约测试因 `dialog_blocking` 不存在失败；改为真实 `AlertDialog` 后关闭与重置用例通过。
- 首次全量模拟器回归有两条历史横屏用例触发 `performMeasureAndLayout called during measure layout`；日志确认恢复竖屏时系统 rotation 已变化但 Compose 仍在布局，在测试恢复 helper 加入 UI 空闲等待后 discovery 7/7、全量 12/12 通过。

## 证据与限制

- 脱敏截图与哈希见 [阶段证据](../../images/test-results/stage-v2-04/evidence.md)。
- 本阶段只验收 FakeTicketApp fixture，不包含 AndroidAgent 自动化链路，也没有执行真实大麦识别或动作。
- 真机结果仅代表 vivo V2453A、Android 16/API 36、1260x2800；Android 10 至 15 的兼容性仍待后续矩阵阶段验证。

## 下一阶段门禁

阶段 04 已 `VERIFIED`。阶段 05 可标为唯一 `READY`，但本任务在此停止，不自动开始阶段 05。
