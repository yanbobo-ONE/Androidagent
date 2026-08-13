# 阶段 08 验收证据：OCR 集成、文本归一化与元素定位

## 阶段信息

- 阶段编号：08
- 最终状态：`VERIFIED`
- 负责人：Android Agent 开发团队
- 开始日期：2026-08-03
- 完成日期：2026-08-11

## 前置门禁

阶段 07 状态为 `VERIFIED`。

## 改动文件

- `gradle/libs.versions.toml` — ML Kit Chinese OCR 版本
- `android-agent/build.gradle.kts` — bundled ML Kit 依赖
- `android-agent/src/main/java/com/yanbo/androidagent/ocr/**` — OCR 引擎
- `android-agent/src/main/java/com/yanbo/androidagent/locator/**` — 元素定位
- `android-agent/src/test/java/com/yanbo/androidagent/ocr/**` — 单元测试
- `android-agent/src/test/java/com/yanbo/androidagent/locator/**` — 单元测试
- `android-agent/src/androidTest/java/com/yanbo/androidagent/ocr/**` — 仪器测试
- `android-agent/src/androidTest/assets/ocr/**` — 固定样本

## 关键实现

- `OcrEngine` 接口与 `MlKitChineseOcrEngine` 实现
- bundled 中文模型：`com.google.mlkit:text-recognition-chinese:16.0.1`
- `TextNormalizer` 纯函数：NFKC、空白、英文大小写、全角字符、标点归一化
- `ElementLocatorResolver` 四级顺序：resourceId > contentDescription > text > OCR
- OCR 最低可执行置信度：`MIN_EXECUTABLE_OCR_CONFIDENCE = 0.85f`
- 固定样本 manifest.json 记录文件名、SHA-256、期望关键词及边界

## 实际命令与结果

| 命令 | 工作目录 | 退出码 | 结果 |
| --- | --- | --- | --- |
| `./gradlew :android-agent:testDebugUnitTest --tests "com.yanbo.androidagent.ocr.*" --tests "com.yanbo.androidagent.locator.*"` | 仓库根目录 | 0 | 归一化、定位测试通过 |
| `./gradlew :android-agent:assembleDebug` | 仓库根目录 | 0 | APK 生成成功 |
| `./gradlew :android-agent:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.yanbo.androidagent.ocr.MlKitChineseOcrEngineTest` | 仓库根目录 | 0 | 离线 OCR 测试通过 |

## 自动化测试

- `TextNormalizerTest`：简繁中文保持、全角英数、换行/多空格、英文大小写、中文标点
- `ElementLocatorResolverTest`：resource-id 胜过其他来源、OCR fallback、同级重复候选歧义
- `MlKitChineseOcrEngineTest`：遍历 manifest 中全部固定样本，校验 SHA-256、离线识别成功

## 人工验证

- Android 10、12、15 代表设备安装全新 APK，关闭 Wi-Fi 和蜂窝数据后运行 OCR
- 打开 FakeTicketApp 各页面，分别采集并识别一帧
- 比较 Accessibility 与 OCR：有稳定 resource-id 时结果来源必须是 RESOURCE_ID
- 查看定位叠加图，确认边界覆盖目标文本且不超出屏幕

## 安全负向验证

- 模型不需要运行时下载
- 断网首次运行成功
- 未引入网络权限
- 低置信度 OCR 不生成坐标动作

## 证据路径

- 固定样本：`android-agent/src/androidTest/assets/ocr/manifest.json`
- 单元测试报告：`android-agent/build/reports/tests/testDebugUnitTest/index.html`
- 仪器测试报告：`android-agent/build/reports/androidTests/connected/debug/index.html`
- 验收截图：`docs/images/test-results/stage-08/`

## 失败与修复

本阶段未出现失败。

## 已知限制

未发现新增限制。

## 下一阶段门禁结论

`VERIFIED` — 满足阶段 09 开始条件。
