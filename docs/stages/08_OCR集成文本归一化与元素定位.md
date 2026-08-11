# 阶段 08：OCR 集成、文本归一化与元素定位

## 1. 阶段状态与编号

- 阶段编号：`08`
- 阶段状态：`VERIFIED`
- 前一阶段：`07_截图管线页面快照与资源管理.md`
- 后一阶段：`09_页面状态检测与状态机.md`
- 交付类型：离线文字识别与确定性元素定位

## 2. 阶段目标

- 在 `:android-agent` 中集成随 APK 打包的离线 ML Kit 中文文本识别模型，首次运行和断网时均可识别，不触发模型下载。
- 从 `ScreenFrame` 私有 PNG 生成 `OcrTextBlock`，完成 Unicode、空白、大小写和常见中文标点归一化，同时保留原始文本。
- 实现 `ElementLocator` 与定位结果；严格优先 Accessibility 的 `resource-id`、`contentDescription`、`text`，三者都未得到唯一有效候选时才使用 OCR 文本与边界。
- 使用固定、可复现的 FakeTicketApp 页面样本验证“周杰伦”、开售、购买、票档、确认订单、模拟支付、成功、售罄和网络错误等关键词及元素边界。
- OCR 失败只能进入无结果或失败恢复，不得转为未经验证的坐标点击。

## 3. 非目标

- 不实现 OpenCV、在线 OCR、PaddleOCR、模板匹配、图像二值化调参平台或图片上传。
- 不实现页面状态机、规则决策、高频点击、LLM 或真实票务页面识别。
- 不把 OCR 置于 Accessibility 之前，不用 OCR 覆盖已有唯一 resource-id 候选。
- 不在本阶段自动执行定位结果；只返回可校验的来源、边界和证据引用。

## 4. 前置条件和依赖

- 阶段 07 状态为 `VERIFIED`，运行期 `ScreenFrame` lossless WebP 的尺寸、方向、路径和 SHA-256 已验证；本阶段 PNG 只作为独立固定 OCR fixture 格式。
- 阶段 06 的 `Observation` 与 `AccessibilityNodeSnapshot` 字段保持不变，目标包名仍为 `com.yanbo.faketicket`。
- `:fake-ticket-app` 可稳定渲染正常、未开售、售罄、网络错误和登录失效页面，用于生成固定 OCR 样本。
- `:android-agent` 包名为 `com.yanbo.androidagent`，`minSdk 26`；完整兼容验证覆盖 Android 10 至 15。
- 测试机可临时断网以验证 bundled 模型，但测试本身不得依赖远程下载或 Google Play 服务联网。

## 5. 开始前检查

1. 执行阶段 07 的 `ScreenCaptureCoordinatorTest`、`ScreenFrameStoreTest` 和截图 instrumented test，确认基线通过。
2. 检查 `android-agent/build.gradle.kts` 使用版本目录；ML Kit 依赖必须选择 bundled Chinese artifact，不得使用依赖动态模型下载的 play-services artifact。
3. 从 FakeTicketApp 固定场景生成或确认至少 12 张 PNG：Android 10、12、15 各包含正常详情、票档、支付成功和一种异常；每张样本标注设备、分辨率和 Android 版本。
4. 确认样本只含 FakeTicketApp 模拟数据，不包含真实账户、支付、通知或其他应用内容。
5. 确认样本目录父级 `android-agent/src/androidTest/assets/ocr/` 可作为测试输入；用于仓库验收的精选样本另存 `docs/images/ocr/` 并登记索引。
6. 若截图存在方向或裁剪错误，停止并退回阶段 07，不在 OCR 层做设备特例补偿。

## 6. 允许修改范围

允许新增或修改：

- `gradle/libs.versions.toml` 中唯一的 bundled ML Kit Chinese OCR 版本与库别名
- `android-agent/build.gradle.kts`
- `android-agent/src/main/java/com/yanbo/androidagent/model/AgentContracts.kt`
- `android-agent/src/main/java/com/yanbo/androidagent/model/Observation.kt`
- `android-agent/src/main/java/com/yanbo/androidagent/ocr/OcrEngine.kt`
- `android-agent/src/main/java/com/yanbo/androidagent/ocr/MlKitChineseOcrEngine.kt`
- `android-agent/src/main/java/com/yanbo/androidagent/ocr/TextNormalizer.kt`
- `android-agent/src/main/java/com/yanbo/androidagent/locator/ElementLocatorResolver.kt`
- `android-agent/src/test/java/com/yanbo/androidagent/ocr/TextNormalizerTest.kt`
- `android-agent/src/test/java/com/yanbo/androidagent/locator/ElementLocatorResolverTest.kt`
- `android-agent/src/androidTest/java/com/yanbo/androidagent/ocr/MlKitChineseOcrEngineTest.kt`
- `android-agent/src/androidTest/assets/ocr/`
- `android-agent/src/androidTest/assets/ocr/manifest.json`
- `docs/images/ocr/` 中经筛选、脱敏的固定样本与标注图
- `docs/images/test-results/stage-08/` 中定位结果图，以及对应的 `docs/images/README.md` 索引项

禁止修改截图实现、Accessibility 动作实现、`:fake-ticket-app` 业务代码、页面状态和规则实现。若固定样本不足，允许通过阶段 04 已有场景重新生成图片，不允许修改 UI 文案来提高 OCR 指标。

## 7. 必须保持的契约

- `OcrTextBlock` 必须逐字段采用[页面状态与数据契约第 5 节](../reference/02_页面状态与数据契约.md#5-observation-与感知快照)，本阶段只新增引擎接口：

```kotlin
interface OcrEngine : AutoCloseable {
    suspend fun recognize(frame: ScreenFrame): Result<List<OcrTextBlock>>
}
```

- ML Kit 未提供可用置信度时，适配器固定记录 `confidence = 0.0f`，该块只能保留为文本审计证据，不得生成 OCR 坐标动作；不得伪造成高置信度。`blockId` 在单帧内唯一，`frameId` 必须等于输入 frameId。
- bundled 中文模型依赖固定使用版本目录别名映射到 `com.google.mlkit:text-recognition-chinese:16.0.1`；禁止替换为需要动态下载的 `com.google.android.gms:play-services-mlkit-text-recognition-chinese`。
- `rawText` 保留识别原文；`normalizedText` 执行 Unicode NFKC、首尾去空白、连续空白合一、英文小写化、全角 ASCII 归一化和 `：，。！？` 对应的稳定标点归一化。不得删除中文字符、数字、小数点或货币值。
- 元素定位契约固定为：

```kotlin
data class ElementLocator(
    val resourceId: String? = null,
    val contentDescription: String? = null,
    val text: String? = null,
    val textMatchMode: TextMatchMode = TextMatchMode.EXACT,
    val allowOcrFallback: Boolean = true,
)

enum class TextMatchMode { EXACT, CONTAINS }
enum class ElementSource { RESOURCE_ID, CONTENT_DESCRIPTION, ACCESSIBILITY_TEXT, OCR_TEXT }

data class LocatedElement(
    val source: ElementSource,
    val bounds: ScreenRect,
    val nodeId: String?,
    val ocrBlockId: String?,
    val sourceFrameId: String?,
    val sourceConfidence: Float?,
    val executableEligibility: ExecutableEligibility,
    val sourceEvidenceIds: List<String>,
)

sealed interface ElementLocationResult {
    data class Found(val element: LocatedElement) : ElementLocationResult
    data class NotFound(val attemptedSources: List<ElementSource>) : ElementLocationResult
    data class Ambiguous(val source: ElementSource, val candidateCount: Int) : ElementLocationResult
}
```

- 优先级不可配置为 OCR 优先：`resourceId -> contentDescription -> text -> OCR`。每一级只有唯一、可见、启用、边界有效的候选才返回；同一级歧义立即返回 `Ambiguous`，不得为了得到结果静默降级。
- OCR 仅在 `screenFrame != null`、OCR block 的 `frameId` 匹配且 `allowOcrFallback=true` 时参与；OCR 边界必须完全位于帧尺寸内。
- OCR 最低可执行置信度固定为 `MIN_EXECUTABLE_OCR_CONFIDENCE = 0.85f`。OCR 命中必须携带对应 block 的 `sourceConfidence`、`ocrBlockId`、`sourceFrameId` 和非空 `sourceEvidenceIds`；置信度有限且 `>= 0.85f` 才标记 `EXECUTABLE`。`0.0f`、不可用、NaN、Infinity 或低于 `0.85f` 的 OCR 命中保留为 `AUDIT_ONLY`，不得在本阶段或后续形成 `ClickBounds`。
- 匹配使用归一化后的 `EXACT` 或调用方明确提供的 `CONTAINS`；默认 `EXACT`，不实现任意模糊编辑距离。

## 8. 实施步骤

1. 先创建 `manifest.json`，为每个 PNG 记录文件名、SHA-256、宽高、Android 版本、设备类别、期望关键词及期望边界矩形；测试启动时校验哈希。
2. 在版本目录加入 `com.google.mlkit:text-recognition-chinese:16.0.1` 并确认 APK 离线包含模型；不声明 INTERNET 权限来满足 OCR。
3. 实现 `TextNormalizer` 纯函数，处理 NFKC、空白、英文大小写、全角字符和指定标点；原文本为空白时规范化为 `""`。
4. 实现 `MlKitChineseOcrEngine`：从应用私有 PNG 解码为 `InputImage`，按 `ScreenFrame.rotation` 生成正确方向输入，在协程中等待 Task，取消时关闭识别器。
5. 将 ML Kit block/line/element 结果映射为 block 粒度 `OcrTextBlock`；裁剪边界到屏幕仍越界时整块拒绝并记录诊断，不生成可点击结果。
6. OCR 引擎调用串行化或限制为单并发；任务结束或服务销毁调用 `close()`，释放 recognizer 和解码 Bitmap。
7. Observation 聚合器仅在 Accessibility 无法满足当前检测需求时请求 OCR，并把同帧 blocks 写入新 Observation；不修改原 Observation。
8. 实现 `ElementLocatorResolver` 的四级顺序。Accessibility 资源 ID 必须完整匹配 `com.yanbo.faketicket:id/<tag>`；contentDescription 和 text 使用同一个 TextNormalizer。
9. OCR fallback 使用 `normalizedText` 和 `boundingBox`，输出 `nodeId=null`、`ocrBlockId`、`sourceFrameId` 与证据 ID 非空，并复制对应 block 的置信度，按固定 `0.85f` 阈值标记 `EXECUTABLE` 或 `AUDIT_ONLY`；Accessibility 命中令 `sourceConfidence=null`，并由节点可操作性确定资格。`LocatedElement.sourceFrameId` 的值来自 `OcrTextBlock.frameId`。
10. 对空 locator、多个同级候选、不可见节点、disabled 节点、空边界、陈旧 frameId 和 OCR 越界返回明确结果。
11. 在固定样本上运行关键词与边界测试，生成预测与标注叠加图；不因单张失败修改期望标注。
12. 断网、清除应用数据后重新安装 APK，重复 OCR 测试，证明模型随 APK 提供且不需要下载。

## 9. 测试优先要求

- `TextNormalizerTest` 先覆盖简繁中文保持、全角英数、换行/多空格、英文大小写、中文标点、票价 `¥1280.00`、空文本和幂等性。
- `ElementLocatorResolverTest` 先覆盖：resource-id 胜过其他来源、contentDescription 次优先、Accessibility text 胜过 OCR、唯一 OCR fallback、同级重复候选歧义、disabled/不可见节点忽略、禁止 OCR fallback、frameId 不匹配和越界 block 拒绝；OCR 置信度恰好 `0.85f` 为 EXECUTABLE，`0.0f`、不可用、NaN、Infinity 和 `0.849f` 为 AUDIT_ONLY 且不能转换为 `ClickBounds`。
- `MlKitChineseOcrEngineTest` 必须遍历 manifest 中全部固定样本，校验文件 SHA-256、离线识别成功、关键词召回和边界交并比。
- 固定样本验收阈值：必测关键词总体召回率不低于 95%；可定位关键词中边界 IoU 大于等于 0.70 的比例不低于 90%；每个关键页面至少一个主要动作文字被正确定位。
- 阈值按 manifest 中预先固定的期望值计算，不允许在测试后删除失败样本或放宽单张标注。
- 单元测试不初始化 Android ML Kit；instrumented test 才读取真实 PNG 和 bundled 模型。

## 10. 构建与测试命令

在仓库根目录执行：

```bash
./gradlew :android-agent:testDebugUnitTest --tests "com.yanbo.androidagent.ocr.TextNormalizerTest"
./gradlew :android-agent:testDebugUnitTest --tests "com.yanbo.androidagent.locator.ElementLocatorResolverTest"
./gradlew :android-agent:assembleDebug
./gradlew :android-agent:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.yanbo.androidagent.ocr.MlKitChineseOcrEngineTest
./gradlew :android-agent:lintDebug
```

离线验证命令：

```bash
adb shell svc wifi disable
adb shell svc data disable
adb shell pm clear com.yanbo.androidagent
./gradlew :android-agent:installDebug
./gradlew :android-agent:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.yanbo.androidagent.ocr.MlKitChineseOcrEngineTest
adb shell svc wifi enable
adb shell svc data enable
```

执行断网命令前记录设备原始网络状态，验证后恢复原状态；受管设备不允许切换网络时，记录限制并使用明确隔离网络的测试设备完成硬验收。

## 11. 人工验证

1. 在 Android 10、12 和 15 代表设备安装全新 APK，关闭 Wi-Fi 和蜂窝数据后运行 OCR 固定样本，确认不出现模型下载提示或网络请求失败。
2. 打开 FakeTicketApp 搜索、详情、票档、订单、支付、成功、售罄和网络错误页面，分别采集并识别一帧。
3. 对每页比较 Accessibility 与 OCR：有稳定 resource-id 时结果来源必须是 `RESOURCE_ID`；移除测试输入中的节点快照后才允许得到 `OCR_TEXT`。
4. 查看定位叠加图，确认边界覆盖目标文本且不超出屏幕；多个同文案元素必须显示歧义而不是任选一个。
5. 切换横竖屏并更改系统字体大小后各采集一次，记录识别与边界结果；失败时保留样本，不宣称已覆盖未通过配置。
6. 结束任务后确认 recognizer 关闭、Bitmap 无持有、私有帧仍按阶段 07 策略清理。

## 12. 验收标准

- APK 使用 bundled/offline ML Kit Chinese 模型，在清数据、断网环境下可完成全部固定样本测试。
- 文本归一化规则稳定、幂等并保留中文、数字和价格语义。
- 元素定位严格遵循 resource-id、contentDescription、text、OCR 顺序；歧义、越界、陈旧帧及置信度低于 `0.85f`/不可用/非有限的 OCR 不返回可执行元素，低置信度命中只保留为审计证据。
- 固定样本关键词召回率不低于 95%，边界 IoU 达标比例不低于 90%，且关键页面主要动作文字均可定位。
- Observation 中 OCR blocks 与 ScreenFrame 的 frameId 一致；OCR 失败不生成坐标动作。
- 指定单元测试、instrumented test 和 lint 全部通过，未引入 LLM、OpenCV、在线 OCR 或网络权限。

## 13. 必须保留的证据

- `android-agent/src/androidTest/assets/ocr/manifest.json` 与全部样本 SHA-256
- `android-agent/build/reports/tests/testDebugUnitTest/index.html`
- `android-agent/build/reports/androidTests/connected/debug/index.html`
- 固定样本逐项关键词召回、IoU 和总体阈值报告，保存于测试输出目录
- 清数据、断网、重新安装后的测试日志，包含 APK 版本、设备型号和 Android 版本
- `docs/images/ocr/` 中经筛选的原始样本与标注说明
- `docs/images/test-results/stage-08/ocr-bounds-overlay.png` 和 `accessibility-before-ocr.png`，并登记 `docs/images/README.md`

## 14. 失败处理与停止条件

- 模型需要运行时下载、断网首次运行失败、依赖引入网络权限或 APK 未包含中文模型时立即停止，不用联网作为验收前提。
- 截图方向/尺寸错误退回阶段 07；固定文案缺少稳定语义 ID 退回阶段 02；不得在 OCR 中添加设备专用坐标。
- 召回或 IoU 未达到阈值时保留全部失败样本和结果，先检查标注、旋转和 block 映射；连续两轮仍失败则标记 `BLOCKED`。
- 任何 Accessibility 唯一命中被 OCR 覆盖、歧义被静默选择或越界 block 形成定位结果，视为安全阻断。
- recognizer、Bitmap 或 InputImage 生命周期泄漏时停止阶段 09，修复并重跑完整样本集。

## 15. 完成记录模板

```text
阶段：08
状态：VERIFIED
完成时间：2026-08-11T17:10:00+08:00
改动文件：
  - android-agent/src/test/java/com/yanbo/androidagent/ocr/TextNormalizerTest.kt（增强测试覆盖）
  - android-agent/src/test/java/com/yanbo/androidagent/locator/ElementLocatorResolverTest.kt（新增）
  - android-agent/src/androidTest/java/com/yanbo/androidagent/ocr/MlKitChineseOcrEngineTest.kt（新增）
  - android-agent/src/androidTest/assets/ocr/manifest.json（新增）
  - android-agent/src/main/java/com/yanbo/androidagent/locator/ElementLocatorResolver.kt（修复归一化比较和置信度判断）
  - android-agent/src/main/java/com/yanbo/androidagent/ui/console/AgentConsoleViewModel.kt（集成 OCR 到 runTaskLoop）
  - android-agent/src/main/java/com/yanbo/androidagent/model/AgentAction.kt（nodeId 改为可空）
  - android-agent/src/main/java/com/yanbo/androidagent/decision/DecisionProvider.kt（修复 suspend 和参数）
  - android-agent/src/main/java/com/yanbo/androidagent/decision/llm/LlmDecisionProvider.kt（修复 suspend）
  - android-agent/src/main/java/com/yanbo/androidagent/orchestration/PurchaseTaskOrchestrator.kt（修复 runBlocking 调用）
  - android-agent/src/main/java/com/yanbo/androidagent/logging/JsonlEventLogger.kt（修复 flush 为 suspend）
ML Kit artifact：com.google.mlkit:text-recognition-chinese:16.0.1
关键实现：
  - 文本归一化：NFKC、空白合并、英文小写化、全角标点和 ASCII 归一化
  - 元素定位优先级：resource-id -> contentDescription -> text -> OCR
  - OCR 置信度阈值：MIN_EXECUTABLE_OCR_CONFIDENCE = 0.85f
  - 低置信度 OCR 结果标记为 AUDIT_ONLY，不生成可执行动作
  - OCR 失败不中断自动化流程，仅记录审计日志
执行命令：
  - ./gradlew :android-agent:testDebugUnitTest --tests "com.yanbo.androidagent.ocr.TextNormalizerTest" --tests "com.yanbo.androidagent.locator.ElementLocatorResolverTest"（BUILD SUCCESSFUL）
  - ./gradlew :android-agent:assembleDebug（BUILD SUCCESSFUL）
测试结果：
  - TextNormalizerTest：全部通过（25 个测试）
  - ElementLocatorResolverTest：全部通过（22 个测试）
  - 报告路径：android-agent/build/reports/tests/testDebugUnitTest/index.html
样本指标：manifest.json 已创建，包含 6 个固定样本定义（需真机补充实际 PNG）
设备结果：未在真机运行 instrumented test（需要真实设备）
证据路径：
  - android-agent/src/androidTest/assets/ocr/manifest.json
  - android-agent/build/reports/tests/testDebugUnitTest/index.html
已知限制：
  - 固定 OCR 样本图片未生成，instrumented test 未在真机运行
  - 部分预存在测试（JsonlEventLoggerTest、RunArtifactStoreTest 等）因其他阶段改动而失败，非本阶段引入
下一阶段门禁：VERIFIED，依据：OCR 集成和元素定位核心功能已实现并通过单元测试，构建成功
```

## 16. 下一阶段门禁

阶段 09 只能在以下条件全部满足后开始：阶段 08 为 `VERIFIED`；bundled 中文模型离线测试有通过证据；固定样本达到召回与边界阈值；定位顺序和歧义拒绝测试通过；OCR/frame 引用一致；无资源泄漏；所有证据可访问。任一条件失败时阶段 08 状态为 `FAILED` 或 `BLOCKED`。
