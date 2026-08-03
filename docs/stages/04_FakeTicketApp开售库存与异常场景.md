# 阶段 04：FakeTicketApp 开售、库存与异常场景

## 阶段状态与编号

- 阶段编号：`04`
- 阶段状态：`NOT_STARTED`
- 执行顺序：依赖阶段 03 的第 4 个必做阶段
- 上一阶段：[阶段 03：FakeTicketApp 业务数据与正常购票闭环](03_FakeTicketApp业务数据与正常购票闭环.md)
- 设计依据：[Android Agent 可执行文档体系设计](../superpowers/specs/2026-08-03-android-agent-executable-docs-design.md)

## 阶段目标

为 FakeTicketApp 增加可注入时钟、确定性开售状态、原子库存扣减、可重复异常场景和阻断弹窗，使后续 Agent 能在无网络、无随机性的受控环境中稳定复现正常、售罄、网络错误、登录失效、弹窗阻断和未知页面。

必须支持：

- 页面状态 `WAIT_SALE` 与 `BUY_READY` 随注入时钟确定性切换。
- 购票成功后按票档和数量扣减库存，库存不足进入 `SOLD_OUT`。
- 注入页面 `SOLD_OUT`、`NETWORK_ERROR`、`LOGIN_REQUIRED`。
- 与页面正交的 blocking dialog，弹出时阻止底层购买动作。
- test-only `UNKNOWN_PAGE` fixture；页面故意不暴露任何规范页面根语义 ID。
- 所有场景均可从应用内开发场景控制面板触发并一键重置。

## 非目标

- 不实现真实服务器时间、远程库存、账号登录、真实网络故障或真实支付。
- 不实现多设备并发或跨进程库存一致性。
- 不实现 AndroidAgent 对异常的检测、恢复或自动操作。
- 不实现 AccessibilityService、截图、OCR、规则引擎、LLM 或 OpenCV。
- 不改变正常页面顺序、固定业务数据和稳定语义标签。

## 前置条件和依赖

- 阶段 03 状态必须为 `VERIFIED`。
- 正常闭环、领域模型、`TicketRepository`、`FakeTicketViewModel` 和固定语义标签必须存在。
- 580 元和 880 元票档、数量上限及金额规则必须保持阶段 03 契约。
- 使用阶段 01 已确认的真实 Gradle 任务名。
- 所有场景必须在离线状态下运行，不依赖设备系统时间才能测试。

## 开始前检查

1. 重新运行阶段 03 正常闭环测试，确认扩展前基线通过。
2. 读取仓库和 ViewModel 的协程边界，确认库存更新可以在单一受控临界区执行。
3. 盘点阶段 02 预留的异常页面和场景/弹窗标签，禁止另建同义标签。
4. 确认现有代码没有直接调用 `Instant.now()`、`System.currentTimeMillis()` 或随机库存；若有，列出替换点。
5. 记录每个票档的初始库存，默认固定为 `tier-580 = 2`、`tier-880 = 2`。

阶段 03 不稳定、金额/订单测试失败或固定标签不一致时停止。

## 允许修改范围

允许新增或修改：

```text
fake-ticket-app/src/main/java/com/yanbo/faketicket/data/**
fake-ticket-app/src/main/java/com/yanbo/faketicket/domain/model/**
fake-ticket-app/src/main/java/com/yanbo/faketicket/domain/sale/**
fake-ticket-app/src/main/java/com/yanbo/faketicket/scenario/**
fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/FakeTicketUiState.kt
fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/FakeTicketUiEvent.kt
fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/FakeTicketViewModel.kt
fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/components/**
fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/screens/**
fake-ticket-app/src/test/java/com/yanbo/faketicket/**
fake-ticket-app/src/androidTest/java/com/yanbo/faketicket/**
fake-ticket-app/src/main/res/values/strings.xml
docs/stages/04_FakeTicketApp开售库存与异常场景.md
docs/images/test-results/stage-04/**
```

只有测试依赖确实缺失时才修改 `fake-ticket-app/build.gradle.kts`。不得修改 `android-agent/**`、根工程拓扑、应用包名、`minSdk` 或阶段 02 固定标签。

## 必须保持的契约

新增类型和建议位置：

```text
com.yanbo.faketicket.domain.sale.SaleClock
com.yanbo.faketicket.domain.sale.FakeSaleClock
com.yanbo.faketicket.domain.sale.SaleState
com.yanbo.faketicket.domain.sale.SaleStateResolver
com.yanbo.faketicket.data.InventoryStore
com.yanbo.faketicket.scenario.FakeTicketScenario
com.yanbo.faketicket.scenario.ScenarioController
com.yanbo.faketicket.ui.components.BlockingDialogState
```

固定枚举：

```text
SaleState.WAIT_SALE
SaleState.BUY_READY
SaleState.SOLD_OUT

FakeTicketScenario.NORMAL
FakeTicketScenario.SOLD_OUT
FakeTicketScenario.NETWORK_ERROR
FakeTicketScenario.LOGIN_REQUIRED
FakeTicketScenario.UNKNOWN_PAGE
```

`BlockingDialogState` 与 `FakeTicketScenario` 正交：任一场景均可选择显示阻断弹窗。弹窗显示时，底层 `action_buy` 不得响应；只允许通过 `action_dismiss_dialog` 关闭。

应用和测试统一注入 `FakeSaleClock`，reset 时当前时间固定为 `2026-08-03T10:00:00Z`，开售时间固定为 `2026-08-03T10:00:10Z`。场景控制只能显式推进该时钟；生产代码不得读取设备系统时钟。这里的 `Fake` 表示 FakeTicketApp 的受控业务时钟，不是仅在测试源码中存在的替身。

固定场景行为：

| 场景 | 触发动作 | 预期结果 |
| --- | --- | --- |
| NORMAL + 未到开售时间 | 进入销售页 | `WAIT_SALE`，显示 `text_sale_countdown`；`action_buy` 可见且启用，点击只刷新本地销售状态，不跳转、不扣库存、不创建订单 |
| NORMAL + 到达开售时间 + 有库存 | 时钟推进 | `BUY_READY`，显示可点击 `action_buy` |
| NORMAL + 库存不足 | 提交选择或购买 | `SOLD_OUT`，不得生成订单 |
| SOLD_OUT | 点击 `action_buy` | 进入 `page_sold_out` |
| NETWORK_ERROR | 点击 `action_buy` | 进入 `page_network_error`，库存不变 |
| LOGIN_REQUIRED | 点击 `action_buy` | 进入 `page_login_required`，库存不变 |
| blocking dialog | 点击底层购买区域 | 页面和库存不变；关闭弹窗后恢复当前场景 |
| UNKNOWN_PAGE | test-only 场景控制或广播注入 | 显示确定性 fixture，故意不暴露任何规范页面根语义 ID；业务数据不变 |

`ScenarioController` 必须以 `StateFlow` 暴露当前场景、弹窗状态和可控时钟。debug 测试广播契约固定为：`com.yanbo.faketicket.TEST_SCENARIO --es scenario <NAME>` 注入确定性场景，接受的精确名称为 `NORMAL`、`WAIT_SALE`、`BUY_READY`、`SOLD_OUT`、`NETWORK_ERROR`、`LOGIN_REQUIRED`、`BLOCKING_DIALOG`、`UNKNOWN_PAGE`。`WAIT_SALE` 等价于 NORMAL 销售页且时钟固定在开售前；`BUY_READY` 等价于 NORMAL 销售页、时钟固定在开售时刻且库存可用；`BLOCKING_DIALOG` 等价于 NORMAL 安全业务页加可见弹窗。未知或大小写不符的名称必须拒绝。`com.yanbo.faketicket.TEST_RESET` 不带场景参数，只执行完整 reset。`UNKNOWN_PAGE` 只能通过 test-only 场景控制或 TEST_RESET 广播退出，Agent 不得通过盲点 fixture 恢复。`reset()` 必须原子恢复：`NORMAL`、弹窗关闭、页面 HOME、查询/订单清空、时钟回到固定未开售时刻、两个票档库存均为 2、订单序列回到已定义测试初值。

不得使用随机失败比例。所有异常都必须由显式场景选择触发。

## 实施步骤

1. 抽象 `SaleClock` 并实现可推进的 `FakeSaleClock`。应用默认场景和测试均注入该实现，业务代码不得直接读取静态系统时间。
2. 定义固定开售时刻和 `SaleStateResolver`。相同的时钟、开售时刻和库存输入必须始终产生相同 `SaleState`。
3. 实现 `InventoryStore`，按票档保存整数库存。检查与扣减必须位于同一个协程互斥区，库存不得小于 0。
4. 修改本地仓库的下单路径：先验证场景和库存，再原子扣减并生成订单。异常和库存不足路径不得生成订单或扣减库存。
5. 实现 `FakeTicketScenario` 与 `ScenarioController`，以 Flow 暴露状态。场景切换必须立即清除上一次场景的瞬态错误和弹窗。
6. 在仅限 FakeTicketApp 的开发场景控制面板中提供 NORMAL、WAIT_SALE、BUY_READY、SOLD_OUT、NETWORK_ERROR、LOGIN_REQUIRED、UNKNOWN_PAGE、显示 BLOCKING_DIALOG 和 reset 控件。面板根标签为 `scenario_control`，控件与 TEST_SCENARIO 的精确名称使用同一映射。
7. WAIT_SALE 显示由注入时钟计算的可测试倒计时和标签 `text_sale_countdown`；`action_buy` 保持可见且启用，开售前每次点击只重新计算本地销售状态并停留在 WAIT_SALE，不扣库存、不创建订单；推进到固定开售时刻后转为 BUY_READY，不使用不受控长延时。
8. 将 SOLD_OUT、NETWORK_ERROR 和 LOGIN_REQUIRED 分别映射到阶段 02 已存在的异常页面；实现 debug-only `UnknownPageFixture`，其语义树不得包含 reference 02 中任何 `page_*` 根标签或可被误判为已知页的组合。普通异常页提供明确 reset 操作；UNKNOWN_PAGE 只响应 test-only 控制或广播 reset，不提供可供 Agent 猜测点击的恢复控件。
9. 实现阻断弹窗，使用标签 `dialog_blocking` 和 `action_dismiss_dialog`。弹窗必须是 modal，屏蔽底层交互并保持显示前页面状态。
10. 实现 `reset()`，确保场景、时钟、库存、页面、订单、查询、票档和数量全部恢复。连续执行 reset 必须幂等。
11. 保持阶段 03 正常闭环：在 NORMAL 场景推进到开售后仍可完成订单和模拟支付。
12. 按测试优先要求添加 SaleState、库存并发、场景矩阵、弹窗阻断、reset 和正常回归测试。

## 测试优先要求

- 先写 `SaleStateResolverTest`，覆盖开售前一秒、恰好开售、开售后、有库存和无库存边界。
- 增加 `WaitSaleBuyActionTest`，断言 WAIT_SALE 的 `action_buy` 可见且启用，开售前连续点击不跳转、不扣库存、不创建订单，到达开售时刻后同一动作进入合法购买路径。
- 先写 `InventoryStoreTest`，覆盖成功扣减、库存不足不扣减、库存永不为负，以及两个协程竞争最后一张票时只成功一个。
- 先写 `ScenarioControllerTest`，覆盖五种 `FakeTicketScenario`、弹窗正交状态和连续两次 reset 的幂等性。
- 扩展仓库测试，断言 NETWORK_ERROR、LOGIN_REQUIRED、SOLD_OUT 不生成订单且库存不变。
- 增加 Compose 测试 `FakeTicketScenarioTest`：每种注入场景从同一初始状态进入对应页面，reset 后回到 HOME 并恢复库存。
- 增加 `BlockingDialogTest`：弹窗出现时点击底层 `action_buy` 无页面变化，关闭后一次点击按当前场景执行。
- 增加 `UnknownPageScenarioTest`：注入 `UNKNOWN_PAGE` 后语义树不包含任何规范页面根 ID，场景可由 test-only 广播重置到 `page_home`，且 fixture 上的盲目点击不会改变场景。
- 增加广播契约参数化测试：`WAIT_SALE` 产生 `page_wait_sale`，`BUY_READY` 产生 `page_buy_ready` 且 `action_buy` 可用；保留 NETWORK_ERROR、BLOCKING_DIALOG、UNKNOWN_PAGE，并拒绝未知名称和大小写变体。
- 重跑阶段 03 `FakeTicketHappyPathTest`，NORMAL 场景下推进时钟后仍到达 SUCCESS。
- 测试同步使用可控时钟、Flow 收集和 Compose 测试时钟，不得使用真实倒计时等待或固定 sleep。

## 构建与测试命令

以阶段 01 已确认任务名为准，预期命令为：

```bash
./gradlew :fake-ticket-app:testDebugUnitTest
./gradlew :fake-ticket-app:lintDebug
./gradlew :fake-ticket-app:assembleDebug
./gradlew :fake-ticket-app:connectedDebugAndroidTest
```

若任务名有疑问：

```bash
./gradlew :fake-ticket-app:tasks
```

**必须先查阅阶段 01 完成记录确认实际 Gradle 任务名。** 场景和弹窗属于用户可见 Compose 行为，只有本地单元测试不足以通过本阶段；需要 connected 测试或经负责人明确记录的等价设备执行证据。

## 人工验证

1. reset 应用，确认 HOME、NORMAL、弹窗关闭、两个票档库存各为 2。
2. 进入 WAIT_SALE，确认开售前 `action_buy` 可见且启用；连续点击只刷新销售状态，页面、库存和订单均不变化。推进测试时钟到开售点，确认切换 BUY_READY 并可进入合法购买路径。
3. NORMAL 场景购买 580 元票档 2 张并完成订单，返回后确认该票档库存为 0，再购买时进入 SOLD_OUT。
4. reset 后选择 SOLD_OUT，点击购买确认进入售罄页且库存保持 2。
5. 分别选择 NETWORK_ERROR 和 LOGIN_REQUIRED，确认进入对应页面、未生成订单、库存不变。
6. 在 BUY_READY 显示 blocking dialog，尝试点击底层购买按钮，确认无反应；关闭弹窗后确认按钮恢复。
7. 在每种异常页点击 reset，确认回 HOME 且场景、时钟、库存、订单和选择状态全部恢复。
8. 连续 reset 两次并重跑正常闭环，确认结果相同且无残留弹窗或异常。
9. 注入 UNKNOWN_PAGE，确认页面没有规范页面根语义 ID；不点击页面，使用 test-only 广播 reset 并确认回到 HOME。

## 验收标准

- WAIT_SALE、BUY_READY、SOLD_OUT 由可注入时钟和库存确定性计算。
- 库存检查与扣减原子执行，库存不为负，并发争抢最后库存只成功一个。
- 四种异常场景可显式触发、结果固定、不会扣库存或生成订单；UNKNOWN_PAGE 可被 Agent 确定性分类为 `UNKNOWN`，且可通过 test-only 控制重置。
- blocking dialog 真正阻断底层购买动作，关闭后保留原页面和场景。
- reset 完整、幂等，并可在每种场景后恢复相同初始状态。
- 阶段 03 正常闭环在 NORMAL 场景下继续通过。
- 场景测试、弹窗测试、本地测试、Lint、Debug 构建和设备 UI 测试通过。
- 未引入真实网络、真实支付、Agent 自动化、LLM 或 OpenCV。

## 必须保留的证据

- SaleState 边界、库存并发和 ScenarioController 单元测试报告。
- 五种 `FakeTicketScenario`、WAIT_SALE/BUY_READY 精确广播 fixture 及 BLOCKING_DIALOG 的 Compose 测试报告和断言结果。
- NORMAL 的 WAIT_SALE、BUY_READY、库存归零，以及 SOLD_OUT、NETWORK_ERROR、LOGIN_REQUIRED、BLOCKING_DIALOG、UNKNOWN_PAGE 截图，存入 `docs/images/test-results/stage-04/`。
- reset 前后场景、库存、页面和订单状态对比记录。
- 阶段 03 正常闭环回归测试结果。
- Lint 报告、Debug APK 路径、实际命令和退出码。

## 失败处理与停止条件

- 真实时间或随机数导致测试偶发失败时停止，先完成依赖注入和确定性控制。
- 库存可变为负数、并发请求重复成功、异常路径扣库存或生成订单时立即停止，不得进入 Agent 阶段。
- blocking dialog 未阻断底层动作或 reset 留下任何异常状态时必须修复。
- 阶段 03 正常闭环回归失败时，本阶段不通过，即使异常测试单独通过。
- 任一场景不能连续触发、重置和再次触发时，判定不满足后续 Agent 测试要求。
- connected 测试和人工场景矩阵缺少有效执行证据时，阶段记录为 `BLOCKED`，不得开始阶段 05。

## 完成记录模板

```text
阶段编号：04
最终状态：VERIFIED / FAILED / BLOCKED
执行日期：
阶段 03 门禁证据：
改动文件：
时钟与开售状态实现：
初始库存及原子扣减实现：
场景和 reset 实现：
实际命令与退出码：
单元测试结果与报告路径：
场景 UI 测试结果与报告路径：
正常闭环回归结果：
人工场景矩阵结果：
截图及其他证据路径：
未执行项及原因：
已知限制：
下一阶段门禁结论：VERIFIED / FAILED / BLOCKED
```

## 下一阶段门禁

只有同时满足以下条件才能开始[阶段 05](05_Agent控制台任务配置与权限引导.md)：

- 阶段 04 状态为 `VERIFIED`，自动测试和人工场景矩阵均有通过证据。
- NORMAL、SOLD_OUT、NETWORK_ERROR、LOGIN_REQUIRED、BLOCKING_DIALOG 和 UNKNOWN_PAGE 均可重复注入并 reset。
- WAIT_SALE、BUY_READY、库存和订单行为确定且无随机/网络依赖。
- 阶段 03 正常闭环回归通过，阶段 02 稳定语义标签未变化。
- 不存在库存负数、异常扣减、弹窗穿透或 reset 状态残留。
