# 阶段 06：Accessibility 节点观测与基础动作

## 1. 阶段状态与编号

- 阶段编号：`06`
- 阶段状态：`NOT_STARTED`
- 前一阶段：`05_Agent控制台任务配置与权限引导.md`
- 后一阶段：`07_截图管线页面快照与资源管理.md`
- 交付类型：AndroidAgent 感知与基础执行能力

## 2. 阶段目标

- 在 `:android-agent` 中实现 `AccessibilityService`，只观测并操作白名单包 `com.yanbo.faketicket`。
- 把当前窗口转换为不持有 `AccessibilityNodeInfo` 的不可变 `AccessibilityNodeSnapshot` 列表，并组装 `Observation`。
- 实现节点点击、受边界约束的坐标点击、文本输入、滑动和返回；执行前重新获取当前根节点并校验包名，禁止复用失效节点对象。
- 建立后续截图、OCR、状态机和规则引擎共同使用的数据契约。
- 在 Android 10 至 15 的代表设备或模拟器上验证授权、事件接收、节点读取和基础动作；工程继续保持 `minSdk 26`。

## 3. 非目标

- 不实现截图采集、MediaProjection、OCR、页面状态识别、规则决策或高频点击。
- 不开放未经包名和屏幕边界检查的坐标点击生产入口；阶段 10 接入 `ActionValidator` 前，bounds adapter 只供本阶段 instrumented test 验证。
- 不实现 LLM、联网决策、OpenCV、模板匹配或真实票务平台适配。
- 不通过 ADB 写入无障碍授权，不绕过系统确认页，不请求 Root。
- 不操作 `com.yanbo.faketicket` 之外的应用，即使节点文本或资源 ID 相同。

## 4. 前置条件和依赖

- 阶段 01 至 05 已通过门禁，`:fake-ticket-app` 和 `:android-agent` 均可构建安装。
- 模块名固定为 `:fake-ticket-app` 和 `:android-agent`；包名固定为 `com.yanbo.faketicket` 和 `com.yanbo.androidagent`。
- FakeTicketApp 已公开稳定语义标识，并通过 Compose `testTagsAsResourceId` 暴露为无障碍资源 ID。
- Agent 控制台已有无障碍能力检查和用户授权入口，未授权时不能启动任务。
- `compileSdk`、Kotlin、Compose 和协程版本沿用阶段 01 的版本目录，不在本阶段升级。

## 5. 开始前检查

1. 执行 `./gradlew :fake-ticket-app:assembleDebug :android-agent:assembleDebug`，确认基线构建成功。
2. 执行 `./gradlew :fake-ticket-app:testDebugUnitTest :android-agent:testDebugUnitTest`，确认已有单元测试无失败。
3. 检查 `android-agent/src/main/AndroidManifest.xml` 中的 applicationId 为 `com.yanbo.androidagent`，且 `minSdk` 为 26。
4. 按[稳定语义 ID 唯一清单](../reference/02_页面状态与数据契约.md#2-faketicket-稳定语义-id)检查 FakeTicketApp 关键控件，至少确认 `action_open_search`、`input_search`、`action_submit_search`、`result_concert_jay`、`action_buy`、`action_confirm_ticket`、`action_submit_order`、`action_pay` 和 `page_success`。
5. 在测试设备上手工开启 AndroidAgent 无障碍服务；仅用 `adb shell settings get secure enabled_accessibility_services` 读取结果，不用 ADB 修改设置。
6. 若基线构建或已有测试失败，记录原始失败并停止本阶段，不将基线问题混入本阶段改动。

## 6. 允许修改范围

允许新增或修改：

- `android-agent/src/main/AndroidManifest.xml`
- `android-agent/src/main/res/xml/agent_accessibility_service.xml`
- `android-agent/src/main/res/values/strings.xml`
- `android-agent/src/main/java/com/yanbo/androidagent/model/Observation.kt`
- `android-agent/src/main/java/com/yanbo/androidagent/model/AccessibilityNodeSnapshot.kt`
- `android-agent/src/main/java/com/yanbo/androidagent/model/AgentContracts.kt`
- `android-agent/src/main/java/com/yanbo/androidagent/accessibility/AgentAccessibilityService.kt`
- `android-agent/src/main/java/com/yanbo/androidagent/accessibility/AccessibilitySnapshotMapper.kt`
- `android-agent/src/main/java/com/yanbo/androidagent/accessibility/AccessibilityObservationSource.kt`
- `android-agent/src/main/java/com/yanbo/androidagent/accessibility/AccessibilityActionExecutor.kt`
- `android-agent/src/test/java/com/yanbo/androidagent/accessibility/AccessibilitySnapshotMapperTest.kt`
- `android-agent/src/test/java/com/yanbo/androidagent/accessibility/AccessibilityActionExecutorTest.kt`
- `android-agent/src/androidTest/java/com/yanbo/androidagent/accessibility/AgentAccessibilityServiceTest.kt`
- `docs/images/test-results/stage-06/` 中经筛选的验收截图，以及对应的 `docs/images/README.md` 索引项

禁止修改 `:fake-ticket-app` 业务行为、阶段 01 至 05 文档、真实支付逻辑、其他应用包名适配和网络依赖。若缺少 FakeTicketApp 语义 ID，停止并退回阶段 02 修复，不在本阶段临时按坐标适配。

## 7. 必须保持的契约

- 工程 `minSdk` 保持 26，完整兼容验收范围保持 Android 10 至 15。
- 唯一允许操作的目标包名为 `com.yanbo.faketicket`；`AccessibilityServiceInfo.packageNames` 和执行时包名检查必须同时生效。
- `ScreenRect`、`DisplaySnapshot`、`AccessibilityNodeSnapshot`、`ScreenFrame`、`OcrTextBlock`、`Observation`、`AgentState` 和 `AgentAction` 必须逐字段采用[页面状态与数据契约](../reference/02_页面状态与数据契约.md)，统一实现在 `android-agent/src/main/java/com/yanbo/androidagent/model/AgentContracts.kt`；不得建立临时同名类型或阶段专用副本。阶段 06 的默认 Observation 使用 `screenFrame = null`、空 `ocrTextBlocks`、`detectedState = UNKNOWN`、`stateConfidence = 0f` 和说明尚未检测的 `stateEvidence`。
- `Observation.foregroundPackage` 来自当前活动窗口，不能由任务配置伪造；节点 `rawText` 和 `contentDescription` 在写日志前按现有隐私策略截断。
- `nodeId` 是单次 Observation 内稳定的窗口 ID 加树路径标识，不承诺跨 Observation 稳定；不得序列化或长期持有 `AccessibilityNodeInfo`。
- 本阶段基础执行适配器覆盖 `CLICK_NODE`、`CLICK_BOUNDS`、`INPUT_TEXT`、`SWIPE` 和 `BACK`；所有动作均返回明确的成功、拒绝或系统执行失败结果。生产任务的 `CLICK_BOUNDS` 必须等阶段 10 接入 `ActionValidator` 后才可调用。

## 8. 实施步骤

1. 先创建共享模型及其构造测试，确保屏幕边界为左闭右开区间，节点树映射后不保留 Android 框架对象。
2. 在 manifest 注册仅供系统绑定的 `AgentAccessibilityService`，声明 `android.permission.BIND_ACCESSIBILITY_SERVICE`、`exported=false` 和 XML 元数据。
3. 在 XML 中启用窗口内容读取、view ID 报告和手势能力；事件类型至少覆盖窗口状态、窗口内容和视图文本变化；`packageNames` 只写 `com.yanbo.faketicket`。
4. 实现 `AccessibilitySnapshotMapper`，从 `rootInActiveWindow` 深度优先生成扁平节点快照；对空根、回收节点、不可见节点和异常属性读取返回可诊断结果，不崩溃服务。
5. 实现 `AccessibilityObservationSource.observe(): Flow<Observation>`；对突发事件做 100 至 200 毫秒合并，使用事件包名与当前根窗口包名双重确认。
6. 实现节点定位优先级：完整 `resource-id`，其次 `contentDescription`，再次规范化后的 `text`；同级多个候选时要求唯一可见且启用，否则拒绝动作。
7. 实现节点点击：重新读取根节点，按定位条件找到节点；优先 `ACTION_CLICK`，仅在节点不可点击时向上寻找最近可点击父节点。
8. 实现 bounds adapter：只接受完全位于当前屏幕的非空矩形，以中心点生成短 `dispatchGesture` 点击；调用前后都校验白名单包。本阶段不把该 adapter 暴露给生产任务入口。
9. 实现输入：要求目标节点可编辑，先聚焦，再通过 `ACTION_SET_TEXT` 输入；禁止把文本粘贴到非目标包。
10. 实现滑动：使用 `dispatchGesture`，起止坐标必须位于当前屏幕内，持续时间限制在 100 至 2000 毫秒。
11. 实现返回：调用 `performGlobalAction(GLOBAL_ACTION_BACK)` 前再次确认前台包名为白名单；返回系统设置页或其他包时只记录拒绝，不继续操作。
12. 服务断开、根窗口为空、前台包变化或用户停止时取消观察 Flow 和未完成手势，并向控制台暴露不可执行状态。
13. 完成单元测试、instrumented test 和人工设备验证，保留第 13 节证据。

## 9. 测试优先要求

- 先写 `AccessibilitySnapshotMapperTest`，覆盖树路径 ID、父子关系、空文本、边界、不可见节点和深树遍历，再实现 mapper。
- 先写 `AccessibilityActionExecutorTest`，用可替换的节点网关和手势网关覆盖：资源 ID 优先、contentDescription 次之、text 最后、重复候选拒绝、错误包拒绝、失效节点重新获取、输入非 editable 拒绝、bounds 空/越界拒绝和越界滑动拒绝。
- `AgentAccessibilityServiceTest` 至少覆盖服务配置仅包含 `com.yanbo.faketicket`、FakeTicketApp 页面可读、点击搜索框、输入“周杰伦”、执行一次滑动和返回。
- 测试不得把其他包加入临时白名单；错误包用测试替身或切到 AndroidAgent 自身页面验证零动作。
- 每个失败分支断言结构化原因，不只断言布尔值或“没有崩溃”。

## 10. 构建与测试命令

在仓库根目录执行：

```bash
./gradlew :android-agent:testDebugUnitTest --tests "com.yanbo.androidagent.accessibility.AccessibilitySnapshotMapperTest"
./gradlew :android-agent:testDebugUnitTest --tests "com.yanbo.androidagent.accessibility.AccessibilityActionExecutorTest"
./gradlew :fake-ticket-app:assembleDebug :android-agent:assembleDebug
./gradlew :fake-ticket-app:installDebug :android-agent:installDebug
./gradlew :android-agent:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.yanbo.androidagent.accessibility.AgentAccessibilityServiceTest
```

设备检查命令：

```bash
adb shell settings get secure enabled_accessibility_services
adb shell am start -W -n com.yanbo.faketicket/.MainActivity
adb shell dumpsys accessibility
adb logcat -d -s AndroidAgentAccessibility
```

不得使用 `adb shell settings put secure enabled_accessibility_services`。连接多台设备时，每条 `adb` 命令必须显式增加 `-s 实际设备序列号`。

## 11. 人工验证

1. 在 Android 10、11 和 15 各选择至少一个代表设备或模拟器；阶段 14 再扩展完整设备矩阵。
2. 安装两个 debug APK，从 AndroidAgent 权限引导进入系统设置并由用户手工启用服务。
3. 打开 FakeTicketApp 首页，确认 Observation 的包名、Activity、屏幕信息和关键节点 ID 正确。
4. 从 Agent 调试入口依次点击搜索框、输入“周杰伦”、提交搜索、通过仅测试入口执行一次屏幕内 bounds 点击、滑动结果页并返回；每次只执行一个动作并核对页面变化。
5. 切到系统设置或 AndroidAgent 自身页面，再发起点击、输入和滑动，确认全部被拒绝且目标页面没有触摸效果。
6. 关闭无障碍服务并强制停止 FakeTicketApp，确认观察流结束、控制台显示能力缺失且没有后台动作。

## 12. 验收标准

- `Observation` 和 `AccessibilityNodeSnapshot` 字段与第 7 节一致，快照中不存在 `AccessibilityNodeInfo` 引用。
- FakeTicketApp 关键语义节点可通过资源 ID 读取，节点点击、受限 bounds 点击、输入、滑动和返回均有成功测试。
- 错误包、重复节点、不可编辑节点、越界手势、空根窗口和服务断开均被确定性拒绝或安全结束。
- service 配置与运行时检查都只允许 `com.yanbo.faketicket`。
- 单元测试和指定 instrumented test 全部通过；Android 10 至 15 的代表验证结果不包含未经测试设备的兼容承诺。
- 未增加 LLM、OpenCV、网络服务、Root 或真实票务依赖。

## 13. 必须保留的证据

- `android-agent/build/reports/tests/testDebugUnitTest/index.html`
- `android-agent/build/outputs/androidTest-results/connected/` 下本阶段测试结果
- `android-agent/build/reports/androidTests/connected/debug/index.html`
- `adb shell dumpsys accessibility` 输出，保存到执行记录并标明设备型号、Android 版本和时间
- 错误包动作被拒绝的结构化日志，以及服务关闭后无动作的日志
- 经筛选截图：`docs/images/test-results/stage-06/accessibility-enabled.png`、`node-observation.png`、`wrong-package-rejected.png`
- 运行期原始日志保留在 AndroidAgent 应用私有目录；只有用于验收的截图复制到 `docs/images/test-results/stage-06/` 并登记 `docs/images/README.md`

## 14. 失败处理与停止条件

- 基线测试失败、FakeTicketApp 缺少稳定语义 ID、系统无法手工授权或测试设备不是受支持 API 时，停止并记录，不用坐标硬编码绕过。
- 任一错误包动作实际执行、服务关闭后仍有动作、节点对象泄漏或应用崩溃，视为安全阻断问题；立即停止本阶段及后续阶段。
- Android 10 至 15 某版本行为不一致时，保留设备/API/日志和最小复现；只修系统适配层，不放宽包名检查。
- 单元测试或 instrumented test 连续两次失败且原因不明确时，停止增加功能，保存完整报告并回到最小失败用例。
- 禁止以忽略测试、放宽白名单、增加睡眠等待或声明“设备差异”作为通过方式。

## 15. 完成记录模板

执行者完成后按以下字段填写实际值：

```text
阶段：06
状态：VERIFIED / FAILED / BLOCKED
完成时间：ISO-8601 时间
改动文件：逐行列出实际路径
关键实现：快照策略、包名双重校验、四类基础动作
执行命令：逐行列出实际命令
测试结果：通过数、失败数、报告路径
设备结果：设备型号、Android 版本、通过或失败
证据路径：日志、报告和筛选截图路径
已知限制：只记录已验证的限制；没有则写“无已知限制”
下一阶段门禁：VERIFIED / FAILED / BLOCKED，并写明依据
```

## 16. 下一阶段门禁

只有同时满足以下条件才可进入阶段 07：阶段状态记录为 `VERIFIED`；所有指定测试有通过证据；Android 10 至 15 代表环境完成基础动作验证；错误包零动作；服务关闭后零动作；共享 Observation 契约已落地；证据路径可访问。任一条件不满足时状态为 `FAILED` 或 `BLOCKED`，阶段 07 不得开始。
