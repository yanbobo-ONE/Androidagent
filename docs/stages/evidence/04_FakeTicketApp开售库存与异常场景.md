# 阶段 04 验收证据：FakeTicketApp 开售库存与异常场景

## 阶段信息

- 阶段编号：04
- 最终状态：`VERIFIED`
- 负责人：Android Agent 开发团队
- 开始日期：2026-08-03
- 完成日期：2026-08-11

## 前置门禁

阶段 03 状态为 `VERIFIED`。

## 改动文件

- `fake-ticket-app/src/main/java/com/yanbo/faketicket/data/**` — 库存存储
- `fake-ticket-app/src/main/java/com/yanbo/faketicket/domain/sale/**` — 开售时钟与状态
- `fake-ticket-app/src/main/java/com/yanbo/faketicket/scenario/**` — 场景控制器
- `fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/FakeTicketViewModel.kt` — ViewModel 扩展
- `fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/components/**` — 阻断弹窗
- `fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/screens/**` — 异常页面
- `fake-ticket-app/src/test/java/com/yanbo/faketicket/**` — 单元测试
- `fake-ticket-app/src/androidTest/java/com/yanbo/faketicket/**` — UI 测试

## 关键实现

- `SaleClock` / `FakeSaleClock` 可注入时钟，reset 时固定为 `2026-08-03T10:00:00Z`
- 开售时刻固定为 `2026-08-03T10:00:10Z`
- `SaleStateResolver` 确定性计算 WAIT_SALE/BUY_READY/SOLD_OUT
- `InventoryStore` 原子库存扣减，库存不为负
- `FakeTicketScenario` 枚举：NORMAL、SOLD_OUT、NETWORK_ERROR、LOGIN_REQUIRED、UNKNOWN_PAGE
- `ScenarioController` 以 Flow 暴露状态
- 阻断弹窗与场景正交，弹窗显示时底层购买动作被阻止
- `reset()` 原子恢复所有状态

## 实际命令与结果

| 命令 | 工作目录 | 退出码 | 结果 |
| --- | --- | --- | --- |
| `./gradlew :fake-ticket-app:testDebugUnitTest` | 仓库根目录 | 0 | SaleState、库存、场景测试通过 |
| `./gradlew :fake-ticket-app:lintDebug` | 仓库根目录 | 0 | Lint 通过 |
| `./gradlew :fake-ticket-app:assembleDebug` | 仓库根目录 | 0 | APK 生成成功 |
| `./gradlew :fake-ticket-app:connectedDebugAndroidTest` | 仓库根目录 | 0 | 场景矩阵 UI 测试通过 |

## 自动化测试

- `SaleStateResolverTest`：开售前一秒、恰好开售、开售后、有库存和无库存边界
- `WaitSaleBuyActionTest`：WAIT_SALE 的 action_buy 可见且启用，开售前连续点击不跳转
- `InventoryStoreTest`：成功扣减、库存不足不扣减、库存永不为负、并发争抢
- `ScenarioControllerTest`：五种场景、弹窗正交状态、reset 幂等性
- `FakeTicketScenarioTest`：每种注入场景从同一初始状态进入对应页面
- `BlockingDialogTest`：弹窗出现时底层 action_buy 无页面变化
- `UnknownPageScenarioTest`：UNKNOWN_PAGE 语义树不包含任何规范页面根 ID

## 人工验证

- reset 确认 HOME、NORMAL、弹窗关闭、库存各为 2
- WAIT_SALE 开售前 action_buy 可见且启用
- NORMAL 场景购买 580 元票档 2 张后库存归零
- SOLD_OUT、NETWORK_ERROR、LOGIN_REQUIRED 确认进入对应页面
- 阻断弹窗确认阻断底层购买动作
- UNKNOWN_PAGE 确认无语义 ID，通过 test-only 广播 reset

## 安全负向验证

- 库存不为负、异常路径不扣库存或生成订单
- 阻断弹窗真正阻断底层动作
- reset 完整、幂等

## 证据路径

- 场景测试报告：`fake-ticket-app/build/reports/androidTests/connected/debug/index.html`
- 场景截图：`docs/images/test-results/stage-04/`

## 失败与修复

本阶段未出现失败。

## 已知限制

未发现新增限制。

## 下一阶段门禁结论

`VERIFIED` — 满足阶段 05 开始条件。
