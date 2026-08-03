# 阶段 03：FakeTicketApp 业务数据与正常购票闭环

## 阶段状态与编号

- 阶段编号：`03`
- 阶段状态：`NOT_STARTED`
- 执行顺序：依赖阶段 02 的第 3 个必做阶段
- 上一阶段：[阶段 02：FakeTicketApp 页面骨架与导航](02_FakeTicketApp页面骨架与导航.md)
- 设计依据：[Android Agent 可执行文档体系设计](../superpowers/specs/2026-08-03-android-agent-executable-docs-design.md)

## 阶段目标

用完全本地、确定性的业务数据替换页面骨架，完成“搜索周杰伦演唱会 -> 查看详情 -> 进入可购买状态 -> 选择票档和数量 -> 确认订单 -> 模拟支付 -> 成功页”的正常闭环。

本阶段必须产生可测试的领域模型、内存仓库、单向状态流和业务校验。默认正常场景必须始终有库存且处于可购买状态；真实开售时钟、并发库存和异常注入在阶段 04 实现。

## 非目标

- 不实现真实网络搜索、账号登录、真实订单接口、真实支付或持久化用户数据。
- 不实现倒计时推进、库存竞争、售罄、网络错误、登录失效或阻断弹窗注入。
- 不实现 AndroidAgent、AccessibilityService、截图、OCR、状态机或动作执行。
- 不接入后端、PC、LLM、OpenCV 或真实票务平台。
- 不改变阶段 02 已冻结的页面枚举、路由和稳定语义标签。

## 前置条件和依赖

- 阶段 02 状态必须为 `VERIFIED`。
- `FakeTicketPage`、`FakeTicketRoute`、`FakeTicketTestTags` 和正常页面链必须存在且测试通过。
- 使用阶段 01 已确认的 Gradle 任务名。
- 稳定目标包名必须仍为 `com.yanbo.faketicket`。
- 本阶段数据仅存在于 FakeTicketApp 进程内，应用冷启动后可以恢复固定初始数据。

## 开始前检查

1. 阅读阶段 02 完成记录并执行正常导航测试，确认基线为绿。
2. 核对所有阶段 02 固定标签，确保业务绑定不会重命名或根据数据动态拼接标签。
3. 检查现有 Screen 回调边界，明确哪些固定导航动作应替换为 ViewModel 事件。
4. 确认没有现成真实网络或支付依赖；如存在，不得在本阶段启用。
5. 记录当前默认 locale、时区和货币显示方式，测试中使用结构化金额而非格式化字符串做断言。

若阶段 02 导航测试失败或标签契约不完整，停止并先恢复阶段 02 门禁。

## 允许修改范围

允许新增或修改：

```text
fake-ticket-app/build.gradle.kts
fake-ticket-app/src/main/java/com/yanbo/faketicket/data/**
fake-ticket-app/src/main/java/com/yanbo/faketicket/domain/**
fake-ticket-app/src/main/java/com/yanbo/faketicket/navigation/**
fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/components/**
fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/screens/**
fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/FakeTicketViewModel.kt
fake-ticket-app/src/main/java/com/yanbo/faketicket/MainActivity.kt
fake-ticket-app/src/main/res/values/strings.xml
fake-ticket-app/src/test/java/com/yanbo/faketicket/**
fake-ticket-app/src/androidTest/java/com/yanbo/faketicket/**
docs/stages/03_FakeTicketApp业务数据与正常购票闭环.md
docs/images/test-results/stage-03/**
```

不得修改 `android-agent/**`、根模块拓扑、包名、`minSdk` 或阶段 02 稳定标签名称。

## 必须保持的契约

领域类型和建议位置：

```text
com.yanbo.faketicket.domain.model.Concert
com.yanbo.faketicket.domain.model.TicketTier
com.yanbo.faketicket.domain.model.TicketSelection
com.yanbo.faketicket.domain.model.OrderDraft
com.yanbo.faketicket.domain.model.FakeOrder
com.yanbo.faketicket.domain.model.PaymentResult
com.yanbo.faketicket.data.TicketRepository
com.yanbo.faketicket.data.InMemoryTicketRepository
com.yanbo.faketicket.ui.FakeTicketUiState
com.yanbo.faketicket.ui.FakeTicketUiEvent
com.yanbo.faketicket.ui.FakeTicketViewModel
```

固定种子数据：

| 字段 | 固定值 |
| --- | --- |
| 演唱会 ID | `jay-2026-shanghai` |
| 艺人 | `周杰伦` |
| 标题 | `周杰伦 2026 嘉年华世界巡回演唱会-上海站` |
| 城市 | `上海` |
| 场馆 | `上海体育场` |
| 票档 1 | ID `tier-580`，价格 `580` 元 |
| 票档 2 | ID `tier-880`，价格 `880` 元 |
| 默认最大购买数量 | `2` |
| 默认查询词 | `周杰伦` |
| 默认场景 | 正常且已开售，两个票档均有足够库存 |

金额必须用整数分或整数元的明确类型表示，禁止用 `Float`/`Double` 参与订单金额计算。若采用整数分，则上述 580 元和 880 元分别存为 `58000`、`88000`。

`TicketRepository` 必须至少支持本地搜索、按 ID 取详情和提交模拟订单；公开结果必须可被单元测试确定性控制。`FakeTicketViewModel` 必须使用 `StateFlow<FakeTicketUiState>` 暴露状态，并通过明确 `FakeTicketUiEvent` 接收用户事件。

阶段 02 的 13 个页面值、route 和全部固定标签保持不变。订单号必须稳定可断言，例如基于仓库自增序列生成 `FT-000001`，不得使用随机 UUID 作为 UI 测试唯一预期。

## 实施步骤

1. 先定义领域模型及输入约束。`TicketSelection` 必须包含 `concertId`、`tierId`、`quantity`；`OrderDraft` 必须能以整数精确计算总价。
2. 定义 `TicketRepository` 接口，并实现进程内 `InMemoryTicketRepository`。冷启动时装载唯一的周杰伦上海场演唱会和两个固定票档。
3. 搜索规则使用归一化后的包含匹配：去除查询词首尾空白；空查询返回空结果；“周杰伦”必须且只返回固定目标演唱会。不得发起网络请求。
4. 定义 `FakeTicketUiState`，至少包含当前页面、查询词、搜索结果、选中演唱会、选中票档、数量、订单草稿、支付结果、输入错误和忙碌状态。
5. 定义 `FakeTicketUiEvent`，至少覆盖打开搜索、更新查询、提交搜索、选择演唱会、进入购买、选择票档、增减数量、确认票档、提交订单、模拟支付和返回首页。
6. 实现 `FakeTicketViewModel` 的单向事件处理。所有异步操作使用 ViewModel scope 和 Coroutines；UI 只渲染 StateFlow，不在 Composable 中直接操作仓库。
7. 将 HOME、SEARCH、SEARCH_RESULTS 和 DETAIL 绑定到真实种子数据。搜索结果目标项继续使用固定标签 `result_concert_jay`。
8. 正常场景中 DETAIL 后按固定顺序经过 WAIT_SALE 和 BUY_READY。阶段 03 的 WAIT_SALE 使用确定性“测试场次已开售”入口立即进入 BUY_READY，不实现真实倒计时。
9. 将 TICKET_SELECT 绑定两个票档和数量。未选择票档时禁止确认；数量范围为 1 到 2，越界操作不改变状态并显示稳定错误信息。
10. 在 ORDER_CONFIRM 展示演唱会、票档、数量和精确总价。提交后由仓库生成 `FT-000001` 格式订单并进入 PAYMENT。
11. PAYMENT 仅执行本地模拟支付，不展示或采集真实卡号、密码、账号数据。支付成功后进入 SUCCESS 并通过 `text_order_number` 展示订单号。
12. SUCCESS 的 `action_back_home` 必须清空本次查询、选择、订单和支付结果，回到确定性 HOME 初始状态。
13. 为仓库、金额和数量校验、ViewModel 状态转换及 Compose 正常闭环添加测试。

## 测试优先要求

- 先写 `InMemoryTicketRepositoryTest`：空查询无结果，“周杰伦”只返回 `jay-2026-shanghai`，按 ID 可取两个票档，订单号按序列生成。
- 先写 `OrderDraftTest`：`tier-580 x 2 = 1160` 元、`tier-880 x 1 = 880` 元；越界数量和未知票档被拒绝。
- 先写 `FakeTicketViewModelTest`，使用协程测试调度器验证 StateFlow 的完整正常转换，不使用真实时间或固定 sleep。
- 先扩展 `FakeTicketHappyPathTest`：输入“周杰伦”，点击固定目标，选择 `option_price_580`，数量加到 2，确认总价 1160 元，支付后看到 `FT-000001`。
- 每项测试先运行并因缺少行为或错误结果失败，再写最小生产实现，最后运行同一测试通过。
- UI 测试必须通过稳定标签操作；显示文本只用于验证业务内容，不作为唯一定位方式。

## 构建与测试命令

以阶段 01 已确认任务名为准，预期命令为：

```bash
./gradlew :fake-ticket-app:testDebugUnitTest
./gradlew :fake-ticket-app:lintDebug
./gradlew :fake-ticket-app:assembleDebug
./gradlew :fake-ticket-app:connectedDebugAndroidTest
```

需要重新确认时执行：

```bash
./gradlew :fake-ticket-app:tasks
```

**阶段 01 后所有阶段均须使用其完成记录确认的真实 Gradle 任务名。** 无设备时不得声称 Compose 正常闭环通过；必须保留未执行原因并阻止下一阶段门禁通过，除非项目负责人明确接受延后设备验证。

## 人工验证

1. 冷启动应用，进入 SEARCH 并输入“周杰伦”。
2. 确认结果只有固定上海场，显示艺人、标题、城市和场馆。
3. 进入详情，确认两个票档及业务信息正确，然后进入 WAIT_SALE 和 BUY_READY。
4. 点击 `action_buy`，选择 580 元票档，将数量增加到 2，确认总价为 1160 元。
5. 返回并选择 880 元票档、数量 1，确认总价为 880 元且旧选择没有污染。
6. 提交模拟订单，确认 PAYMENT 不要求真实支付资料；点击模拟支付后到 SUCCESS。
7. 确认成功页订单号为稳定格式，点击返回首页后再次执行流程，订单号按定义递增且选择状态重置。
8. 尝试空搜索、未选票档确认、数量减到 0 和增到 3，确认均不崩溃且不会生成非法订单。

## 验收标准

- 固定演唱会、票档和订单模型符合契约，搜索不访问网络且结果确定。
- 正常流程从 HOME 到 SUCCESS 完整可执行，页面顺序保持阶段 02 契约。
- 票档、数量、总价和订单号均由结构化业务状态产生，不由 UI 文本反向解析。
- 非法数量、空搜索和未选票档均被拒绝，不产生订单。
- ViewModel 使用 Coroutines/StateFlow，Composable 不直接持有仓库业务逻辑。
- 仓库、领域计算、ViewModel 和 Compose 正常闭环测试通过。
- 本地测试、Lint、Debug 构建和有设备条件下 connected 测试通过。
- 不包含真实支付、后端、PC、LLM、OpenCV 或 Agent 自动化实现。

## 必须保留的证据

- 仓库、金额、ViewModel 单元测试报告及测试数量。
- `FakeTicketHappyPathTest` 报告，包含搜索词、票档、数量、总价、订单号断言。
- 正常闭环关键页面截图：搜索结果、详情、选票、订单确认、支付、成功，存入 `docs/images/test-results/stage-03/`。
- 一次 580 元 x 2 和一次 880 元 x 1 的人工验证记录。
- Lint 报告、Debug APK 路径、实际命令和退出码。
- 证明无网络依赖和无真实支付输入的依赖/界面检查记录。

## 失败处理与停止条件

- 阶段 02 固定页面或标签被破坏时停止，先恢复契约再继续。
- 搜索结果、订单号或默认状态受随机数、真实时钟、网络或测试执行顺序影响时不得验收。
- 金额出现浮点误差、数量越界仍能下单、支付页收集真实资料或返回首页未清理状态时必须修复。
- 任一核心单元测试或正常闭环 UI 测试失败时，不得进入阶段 04。
- connected 测试无设备时如实记录；未获得负责人明确接受时，本阶段状态为 `BLOCKED`，不得开始下一阶段。
- 发现需要后端、PC、LLM 或 OpenCV 才能完成正常流程时，判定实现偏离并停止。

## 完成记录模板

```text
阶段编号：03
最终状态：VERIFIED / FAILED / BLOCKED
执行日期：
阶段 02 门禁证据：
改动文件：
领域类型与仓库实现：
固定种子数据核对：
实际命令与退出码：
单元测试结果与报告路径：
正常闭环 UI 测试与报告路径：
Lint 和 APK 路径：
人工验证场景：
截图及其他证据路径：
未执行项及原因：
已知限制：
下一阶段门禁结论：VERIFIED / FAILED / BLOCKED
```

## 下一阶段门禁

只有同时满足以下条件才能开始[阶段 04](04_FakeTicketApp开售库存与异常场景.md)：

- 阶段 03 自动测试和人工正常闭环验证全部通过。
- 固定数据、金额、数量和订单号契约已通过测试。
- HOME 到 SUCCESS 的正常流程不依赖网络、真实时间或随机结果。
- 阶段 02 页面和语义 ID 契约没有变化。
- 没有未解决的状态污染、非法下单或真实支付风险。
