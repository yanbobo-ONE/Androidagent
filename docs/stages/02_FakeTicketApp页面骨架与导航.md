# 阶段 02：FakeTicketApp 页面骨架与导航

## 阶段状态与编号

- 阶段编号：`02`
- 阶段状态：`NOT_STARTED`
- 执行顺序：依赖阶段 01 的第 2 个必做阶段
- 上一阶段：[阶段 01：工程初始化与质量基线](01_工程初始化与质量基线.md)
- 设计依据：[Android Agent 可执行文档体系设计](../superpowers/specs/2026-08-03-android-agent-executable-docs-design.md)

## 阶段目标

在 `:fake-ticket-app` 中实现所有确定性页面的 Compose 骨架、单一导航入口和稳定语义标识，使人工与自动化测试能不依赖坐标识别页面和主要控件。

必须定义 `FakeTicketPage` 的 13 个页面值：

```text
HOME
SEARCH
SEARCH_RESULTS
DETAIL
WAIT_SALE
BUY_READY
TICKET_SELECT
ORDER_CONFIRM
PAYMENT
SUCCESS
SOLD_OUT
NETWORK_ERROR
LOGIN_REQUIRED
```

前 10 个值构成正常业务导航链；后三个值是阶段 04 将注入的异常页面。本阶段先建立可到达的页面骨架和契约。阻断弹窗不是页面枚举值，而是覆盖当前页面的 `BlockingDialogState`。

## 非目标

- 不实现真实搜索过滤、演唱会数据仓库、票价计算、订单或支付逻辑。
- 不实现开售时钟、库存扣减、异常注入控制器或阻断弹窗行为。
- 不修改 `:android-agent` 的产品功能。
- 不实现 AccessibilityService、截图、OCR、状态检测或自动点击。
- 不接入 Navigation Deep Link、后端、PC、LLM 或 OpenCV。

## 前置条件和依赖

- 阶段 01 状态必须为 `VERIFIED`。
- `:fake-ticket-app` 必须能执行本地测试、Lint 和 Debug 构建。
- 必须使用阶段 01 完成记录确认过的 Gradle 任务名；若与本文示例不同，以确认后的任务名为准。
- `FakeTicketContract.TARGET_PACKAGE` 必须保持 `com.yanbo.faketicket`。
- 页面契约应与设计文档中的核心状态名称一一对应。

## 开始前检查

1. 阅读阶段 01 完成记录，确认实际 Gradle 任务名、依赖版本和未解决限制。
2. 启动当前 FakeTicketApp，确认基线没有启动崩溃。
3. 检查 `fake-ticket-app/src/main` 和测试目录现状，沿用现有主题、包结构和 Compose 测试规则。
4. 确认没有现成页面状态或语义 ID 与本阶段固定名称冲突。
5. 记录与本阶段无关的工作区修改，不得覆盖或回滚。

阶段 01 未通过、模块不能构建或固定包名不一致时，停止执行。

## 允许修改范围

允许新增或修改：

```text
fake-ticket-app/build.gradle.kts
fake-ticket-app/src/main/java/com/yanbo/faketicket/MainActivity.kt
fake-ticket-app/src/main/java/com/yanbo/faketicket/FakeTicketContract.kt
fake-ticket-app/src/main/java/com/yanbo/faketicket/navigation/**
fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/components/**
fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/screens/**
fake-ticket-app/src/test/java/com/yanbo/faketicket/navigation/**
fake-ticket-app/src/androidTest/java/com/yanbo/faketicket/**
fake-ticket-app/src/main/res/values/strings.xml
docs/stages/02_FakeTicketApp页面骨架与导航.md
docs/images/test-results/stage-02/**
```

仅在缺少 Compose Navigation 或测试依赖时修改模块构建文件。不得修改 `android-agent/**`、根构建拓扑、包名、`minSdk` 或其他阶段文档。

## 必须保持的契约

生产类型和位置：

```text
com.yanbo.faketicket.navigation.FakeTicketPage
com.yanbo.faketicket.navigation.FakeTicketRoute
com.yanbo.faketicket.navigation.FakeTicketNavHost
com.yanbo.faketicket.ui.screens.*Screen
com.yanbo.faketicket.ui.components.FakeTicketTestTags
com.yanbo.faketicket.ui.components.BlockingDialogState
```

`FakeTicketPage` 必须使用上述 13 个大写枚举值。`FakeTicketRoute` 必须为每个页面提供唯一、稳定、无动态参数的路由字符串。页面参数在后续阶段通过状态持有者传递，不把易变业务文本编码进路由。

所有页面根节点必须使用 `Modifier.testTag(...)`。应用 Compose 根容器必须设置 `testTagsAsResourceId = true`，以便后续 Accessibility 观察将标签暴露为稳定 resource-id。完整且唯一的固定标签清单见[页面状态与数据契约第 2 节](../reference/02_页面状态与数据契约.md#2-faketicket-稳定语义-id)；本阶段必须逐项实现该清单，不得在阶段文档或 Screen 中另建变体。主流程关键值包括 `page_home`、`action_open_search`、`input_search`、`result_concert_jay`、`action_buy`、`page_success` 和 `text_order_number`。

跨阶段的规范 resource-id 值就是固定 test tag，例如 `action_buy`；不得在 Agent 中自行拼接包名前缀。Compose 测试在本阶段验证 test tag，阶段 06 再通过真实 `AccessibilityNodeInfo.viewIdResourceName` 记录当前 Compose/Android 版本的实际暴露形式，并建立到规范值的精确映射。稳定 ID 必须匹配 `[a-z][a-z0-9_]*`，不得由中文文本、列表索引、当前时间或随机值生成。

## 实施步骤

1. 在 `navigation/FakeTicketPage.kt` 定义 13 个页面枚举，并为每个值关联唯一稳定 route 和 page tag；不得在多个文件重复维护映射。
2. 在 `navigation/FakeTicketRoute.kt` 暴露固定 route 常量或等价强类型映射，并提供 route 唯一性和完整性校验入口。
3. 在 `ui/components/FakeTicketTestTags.kt` 集中声明所有稳定标签。已有 `FakeTicketContract` 可引用这些标签，但禁止在各 Screen 中散落重复字符串。
4. 创建 13 个轻量 Compose Screen。每个 Screen 必须有唯一页面根标签、可辨识标题、主要动作按钮和返回策略；页面骨架不得伪造业务成功。
5. 创建 `FakeTicketNavHost`，以 `HOME` 为唯一启动页。正常链必须能按 `HOME -> SEARCH -> SEARCH_RESULTS -> DETAIL -> WAIT_SALE -> BUY_READY -> TICKET_SELECT -> ORDER_CONFIRM -> PAYMENT -> SUCCESS` 导航。
6. 为骨架阶段提供确定性的开发导航入口：正常页面主按钮只推进到下一固定页面；异常页面可从仅用于开发/测试的场景入口到达。阶段 04 接管该入口的场景注入逻辑。
7. `SEARCH` 页面提供有标签的输入框与提交按钮；本阶段提交内容不驱动过滤，但必须保留用户输入并避免空输入崩溃。
8. `SEARCH_RESULTS` 只放一个稳定目标项 `result_concert_jay`；阶段 03 再绑定真实演唱会模型。
9. `TICKET_SELECT` 放置两个票档选项、数量调整和确认按钮骨架；`SUCCESS` 放置稳定订单号区域和返回首页动作。
10. 定义 `BlockingDialogState` 数据类型，仅表达 `isVisible` 和稳定显示文案；本阶段不注入、不自动显示。
11. 统一系统返回行为：除 `HOME` 外返回上一页；`HOME` 交给 Activity 默认行为；弹窗可见时未来应优先关闭弹窗，本阶段只保留契约。
12. 添加路由单元测试和 Compose 导航测试，按测试要求先红后绿。

## 测试优先要求

- 先写 `FakeTicketPageContractTest`，断言 13 个页面值完整、route 唯一、page tag 唯一，初次运行应因类型或映射缺失而失败。
- 先写 `FakeTicketNavigationTest`，从 `page_home` 开始依次点击正常链动作，并在每一步断言唯一页面标签可见；初次运行应在第一个缺失页面或动作处失败。
- 增加返回导航测试：从详情页返回搜索结果；从成功页点击 `action_back_home` 后只显示 `page_home`。
- 增加语义契约测试：稳定标签集合无空值、无重复，不包含随机后缀，目标项和购票按钮可点击。
- 增加输入测试：在 `input_search` 输入“周杰伦”，重组后文本保持，点击提交进入结果页。
- 异常页面只测试可到达和标签正确，不测试异常业务行为；异常注入属于阶段 04。
- 禁止以固定延时作为导航测试同步手段，使用 Compose 测试时钟和语义等待机制。

## 构建与测试命令

以阶段 01 已确认任务名为准，预期命令为：

```bash
./gradlew :fake-ticket-app:testDebugUnitTest
./gradlew :fake-ticket-app:lintDebug
./gradlew :fake-ticket-app:assembleDebug
./gradlew :fake-ticket-app:connectedDebugAndroidTest
```

可用以下命令确认任务名：

```bash
./gradlew :fake-ticket-app:tasks
```

**阶段 01 之后不得机械假设任务名；执行前必须对照阶段 01 完成记录。** connected 测试需要设备或模拟器，无设备时必须记录未执行，不能用本地单元测试替代导航 UI 验收。

## 人工验证

1. 冷启动 FakeTicketApp，确认首页出现且无中间随机页面。
2. 按正常链依次进入搜索、结果、详情、待开售、可购买、选票、确认订单、支付和成功页。
3. 在搜索框输入“周杰伦”，确认输入可见且提交后进入结果页。
4. 在每一页使用系统返回，确认回到预期上一页且没有重复页面或导航循环。
5. 从成功页点击返回首页，确认导航栈回到单一 HOME。
6. 通过开发场景入口分别打开 SOLD_OUT、NETWORK_ERROR、LOGIN_REQUIRED 页面，确认页面标题和根标签对应。
7. 使用布局检查或 Compose 测试语义树确认关键控件带固定 test tag；不得把显示文本当作唯一标识。
8. 在至少一个窄屏和一个常规屏幕尺寸检查文字、按钮和列表不重叠、不被裁切。

## 验收标准

- `FakeTicketPage` 恰好包含约定 13 个页面值，route 和页面标签均唯一。
- 正常 10 页链可从 HOME 完整导航到 SUCCESS，并可确定性返回 HOME。
- 三个异常页面可通过开发/测试入口到达，但尚未包含阶段 04 的异常业务逻辑。
- 所有固定标签由单一契约文件维护，关键元素没有依赖随机或业务显示文本作为 ID。
- Compose 导航测试覆盖正常链、返回行为、搜索输入和异常页面到达。
- 本地单元测试、Lint、Debug 构建通过；有设备时 connected 测试通过。
- 未修改 Agent 功能、包名、`minSdk`，未引入后端、LLM 或 OpenCV。

## 必须保留的证据

- `FakeTicketPageContractTest` 和导航 UI 测试报告路径、测试数量和结果。
- 正常导航链每个页面标签的测试断言记录。
- HOME、SEARCH、DETAIL、TICKET_SELECT、SUCCESS 以及三个异常页的代表截图，存入 `docs/images/test-results/stage-02/`。
- Compose 语义树中 `action_buy` 和 `result_concert_jay` 标签的输出片段。
- Lint 报告、Debug APK 路径和构建命令退出码。
- 实际改动文件清单及任何未执行设备测试说明。

## 失败处理与停止条件

- 阶段 01 状态不是 `VERIFIED` 或 Gradle 任务名无法确认时停止；当前阶段记录为 `BLOCKED`。
- 页面 route/tag 重复、正常链存在死路、系统返回导致崩溃或成功页不能回 HOME 时不得进入阶段 03。
- connected 测试在有设备条件下失败，必须保存失败截图和测试报告并修复；不得仅依靠人工点击判定通过。
- 若 Compose 标签无法暴露稳定语义，先修复根语义配置，不得改为屏幕坐标定位。
- 不得为页面骨架提前引入真实网络、Accessibility、OCR、LLM 或 OpenCV；发现范围扩张时停止并移除范围外实现。

## 完成记录模板

```text
阶段编号：02
最终状态：VERIFIED / FAILED / BLOCKED
执行日期：
阶段 01 门禁证据：
改动文件：
FakeTicketPage 值与 route：
稳定标签清单位置：
实际命令与退出码：
单元测试结果与报告路径：
Compose UI 测试结果与报告路径：
Lint 和 APK 路径：
人工导航结果：
截图及语义证据路径：
未执行项及原因：
已知限制：
下一阶段门禁结论：VERIFIED / FAILED / BLOCKED
```

## 下一阶段门禁

只有同时满足以下条件才能开始[阶段 03](03_FakeTicketApp业务数据与正常购票闭环.md)：

- 阶段 02 状态为 `VERIFIED`，所有自动测试和适用的人工导航验证均有通过证据。
- 正常 10 页链、13 个 `FakeTicketPage` 值及固定语义标签已经冻结并记录。
- HOME 到 SUCCESS 的导航不存在随机分支或坐标依赖。
- `FakeTicketContract.TARGET_PACKAGE` 仍为 `com.yanbo.faketicket`。
- 没有未解决的崩溃、重复 route/tag 或阻塞业务数据绑定的问题。
