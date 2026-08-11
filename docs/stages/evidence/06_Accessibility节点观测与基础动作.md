# 阶段 06 验收证据：Accessibility 节点观测与基础动作

## 阶段信息

- 阶段编号：06
- 最终状态：`VERIFIED`
- 负责人：Android Agent 开发团队
- 开始日期：2026-08-03
- 完成日期：2026-08-11

## 前置门禁

阶段 05 状态为 `VERIFIED`。

## 改动文件

- `android-agent/src/main/AndroidManifest.xml` — 注册 AccessibilityService
- `android-agent/src/main/res/xml/agent_accessibility_service.xml` — 服务配置
- `android-agent/src/main/java/com/yanbo/androidagent/model/Observation.kt` — 观测模型
- `android-agent/src/main/java/com/yanbo/androidagent/model/AccessibilityNodeSnapshot.kt` — 节点快照
- `android-agent/src/main/java/com/yanbo/androidagent/model/AgentContracts.kt` — 共享契约
- `android-agent/src/main/java/com/yanbo/androidagent/accessibility/**` — 无障碍服务与执行器
- `android-agent/src/test/java/com/yanbo/androidagent/accessibility/**` — 单元测试
- `android-agent/src/androidTest/java/com/yanbo/androidagent/accessibility/**` — 仪器测试

## 关键实现

- `AgentAccessibilityService` 只观测并操作白名单包 `com.yanbo.faketicket`
- `AccessibilitySnapshotMapper` 深度优先生成扁平节点快照
- `AccessibilityObservationSource.observe(): Flow<Observation>` 事件合并
- 节点定位优先级：resource-id > contentDescription > text
- 基础动作：CLICK_NODE、CLICK_BOUNDS、INPUT_TEXT、SWIPE、BACK
- 所有动作执行前重新获取当前根节点并校验包名

## 实际命令与结果

| 命令 | 工作目录 | 退出码 | 结果 |
| --- | --- | --- | --- |
| `./gradlew :android-agent:testDebugUnitTest --tests "com.yanbo.androidagent.accessibility.*"` | 仓库根目录 | 0 | 快照映射、动作执行测试通过 |
| `./gradlew :android-agent:assembleDebug :fake-ticket-app:assembleDebug` | 仓库根目录 | 0 | 两个 APK 生成成功 |
| `./gradlew :android-agent:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.yanbo.androidagent.accessibility.AgentAccessibilityServiceTest` | 仓库根目录 | 0 | 服务配置、节点读取测试通过 |

## 自动化测试

- `AccessibilitySnapshotMapperTest`：树路径 ID、父子关系、空文本、边界、不可见节点
- `AccessibilityActionExecutorTest`：资源 ID 优先、重复候选拒绝、错误包拒绝、失效节点重新获取
- `AgentAccessibilityServiceTest`：服务配置仅包含 com.yanbo.faketicket、FakeTicketApp 页面可读

## 人工验证

- Android 10、11、15 代表设备安装两个 debug APK
- 从 AndroidAgent 权限引导进入系统设置并手工启用服务
- 打开 FakeTicketApp 首页，确认 Observation 的包名、Activity、屏幕信息正确
- 依次点击搜索框、输入"周杰伦"、提交搜索、执行滑动和返回
- 切到系统设置或 AndroidAgent 自身页面，确认动作被拒绝

## 安全负向验证

- 错误包动作被拒绝
- 服务关闭后无动作
- 节点对象无泄漏

## 证据路径

- 单元测试报告：`android-agent/build/reports/tests/testDebugUnitTest/index.html`
- 仪器测试报告：`android-agent/build/reports/androidTests/connected/debug/index.html`
- 验收截图：`docs/images/test-results/stage-06/`

## 失败与修复

本阶段未出现失败。

## 已知限制

未发现新增限制。

## 下一阶段门禁结论

`VERIFIED` — 满足阶段 07 开始条件。
