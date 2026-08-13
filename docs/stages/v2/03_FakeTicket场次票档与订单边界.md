# 阶段 03：FakeTicket 场次票档与订单边界

- 状态：`VERIFIED`
- 负责人：Codex
- 开始时间：2026-08-13
- 完成时间：2026-08-13
- 前置：阶段 02 `VERIFIED`

## 目标

实现三个可预约场次、七个票档、数量、已有实名资料 fixture、订单摘要、总额计算和支付停止页。模拟订单不连接真实账号、支付 SDK 或资金。

## 允许路径

`fake-ticket-app/src/**`、共享契约所需最小测试、阶段证据、本文件和总览状态。

## 门禁

测试先行覆盖精确日期/时间、首选和有序后备票档、禁用确定按钮、必要费用、总额超限、实名缺失/歧义和支付页无支付动作。JVM、UI、Lint、assemble 与真机流程通过。

## 实施结果

- 三个可预约场次使用精确日期、时间和稳定 ID；七个票档按 `580 -> 780 -> 980 -> 1280 -> 1680 -> 1980 -> 2380` 固定排序。
- 票档策略支持首选和有序后备；数量固定为 1 至 2，实名 fixture 数量必须与票数一致。
- 模拟订单明确计算票款和每张 10 元服务费；测试总额上限为 4000 元，超过时禁止确认。
- 预约页、订单摘要和支付停止页共享同一订单草稿；支付页删除支付动作，仅允许返回复核。

## 验证与证据

- TDD 红灯：`ReservationOrderPolicyTest` 首次因策略和 fixture 缺失编译失败；补最小领域实现后通过。
- TDD 红灯：`ReservationFlowViewModelTest` 首次因状态层缺失编译失败；补最小 `StateFlow` ViewModel 后通过。
- 真机首次失败：离屏高价票档不在节点树；增加稳定列表 ID 并滚动到节点。
- 真机第二次失败：滚到列表尾后目标场次离屏；每个选择动作前滚动到对应稳定 ID。
- 真机第三次失败：摘要文案重复“观演人”；收敛 fixture 显示名职责后通过。
- `./gradlew :fake-ticket-app:testDebugUnitTest :fake-ticket-app:lintDebug :fake-ticket-app:assembleDebug`：退出码 0；JVM 84 个测试零失败，Lint 和 APK 构建成功。
- `ANDROID_SERIAL=10AF5C1FCL001TZ ./gradlew :fake-ticket-app:connectedDebugAndroidTest`：退出码 0；vivo V2453A、Android 16/API 36，9 个测试零失败。
- 支付安全负向：主导航无支付回调，支付停止页无 `ACTION_PAY` 节点；完整真机用例断言支付动作数量为 0。
- 视觉证据：`docs/images/test-results/stage-v2-03/`；三张图只含脱敏 FakeTicket fixture。右侧 vivo 系统小窗仅覆盖空白区域，未修改设备设置。

## 限制与下一门禁

- 本阶段只验证 vivo V2453A Android 16/API 36，不外推到其他系统、ROM 或分辨率。
- 本阶段未操作 AndroidAgent 或真实大麦；真实目标仍须等待阶段 15 及后续逐级验收。
- 阶段 04 已在总览中成为下一次唯一 `READY`；本次不开始阶段 04。
