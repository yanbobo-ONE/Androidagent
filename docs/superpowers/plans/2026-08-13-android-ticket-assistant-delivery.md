# Android Ticket Assistant Delivery Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 从当前已验证的双 APK 工程基线开始，依次完成 FakeTicket 可重复验收、AndroidAgent 识别与受控动作链，以及用户手动打开大麦后的逐级真机验收，最终停在支付页之前。

**Architecture:** 严格沿用 `00R -> 01 -> ... -> 19` 单阶段门禁。阶段 02-14 先在 FakeTicket 中建立页面、状态、OCR、校验、动作、停止和兼容基线；阶段 15-19 再按 `READ_ONLY -> NAVIGATION -> PURCHASE_ASSIST` 解锁大麦。所有真实目标动作都依赖最新前台身份、最新 Observation、唯一候选和 `ActionValidator`，真实大麦始终由用户手动打开。

**Tech Stack:** Kotlin、Jetpack Compose、Navigation Compose、Coroutines/Flow、Android Accessibility、AndroidJUnitRunner、Compose UI Test、Gradle 8.11.1、Android SDK、ADB 真机验证。

---

## 1. 当前基线与执行规则

- 阶段 00R、01 已为 `VERIFIED`。
- 当前唯一可执行阶段是阶段 02，状态为 `READY`。
- 阶段 02 完成并标记 `VERIFIED` 前，不读取或实现阶段 03 业务。
- 每个阶段使用测试先行：先稳定复现失败，再做最小实现，再运行该阶段完整门禁。
- 每阶段结束后更新任务包、脱敏证据和总览，然后停止；下一阶段在新的任务中开始。
- 真实大麦由用户手动打开并返回约定入口页前台。AndroidAgent 不发送启动或重启真实目标的 Intent。
- 进入排队后停止连续点击；验证码、风控、登录失效、未知页面、歧义、包失焦、金额超限和支付页立即停止。
- 当前工作区已有 AndroidAgent Manifest、Accessibility、控制台、launch 目录和 `run-auto-test.sh` 修改。阶段 02 不得编辑、暂存或提交这些文件。

## 2. 剩余交付路线

| 批次 | 阶段 | 核心交付 | 通过条件 |
| --- | --- | --- | --- |
| FakeTicket 页面 | 02 | 首页搜索、目标演出卡内三亚、三亚详情、预约选择页 | Compose、返回、旋转、语义 ID、真机截图通过 |
| FakeTicket 业务 | 03-04 | 精确场次、七票档、数量、订单边界、开售、排队与异常 fixture | 所有场景可重置且结果确定 |
| Agent 基础能力 | 05-08 | 任务配置、目标身份、Accessibility、截图/OCR、候选关系和状态机 | 节点优先、OCR 同帧降级、低置信度零动作 |
| Agent 动作闭环 | 09-13 | 决策、校验、导航、连续点击、端到端、日志和有限恢复 | 所有动作走 validator，排队即停，支付页零动作 |
| FakeTicket 验收 | 14 | Android 10-16 兼容、安全、性能和稳定回归 | 正常流程 30 次至少 29 次成功，三类异常各 10 次 |
| 大麦逐级解锁 | 15-19 | 只读识别、非支付导航、连续点击、选票复核和最终安全验收 | 只对实测版本、设备、ROM 和布局给出支持结论 |
| 可选扩展 | 20 | 脱敏摘要 LLM DecisionProvider | 阶段 19 通过后单独决定执行或跳过 |

## 3. 阶段 02 文件结构

阶段 02 只修改以下文件或目录：

- Modify: `fake-ticket-app/src/main/java/com/yanbo/faketicket/navigation/FakeTicketNavHost.kt`
- Modify: `fake-ticket-app/src/main/java/com/yanbo/faketicket/navigation/FakeTicketPage.kt`
- Modify: `fake-ticket-app/src/main/java/com/yanbo/faketicket/navigation/FakeTicketRoute.kt`
- Modify: `fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/screens/Screens.kt`
- Create: `fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/discovery/DiscoveryContent.kt`
- Create: `fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/discovery/DiscoveryScreens.kt`
- Modify: `fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/components/FakeTicketTestTags.kt`
- Create: `fake-ticket-app/src/test/java/com/yanbo/faketicket/ui/discovery/DiscoveryContentTest.kt`
- Create: `fake-ticket-app/src/androidTest/java/com/yanbo/faketicket/FakeTicketDiscoveryFlowTest.kt`
- Create: `fake-ticket-app/src/androidTest/java/com/yanbo/faketicket/support/ShellTestDevice.kt`
- Modify: `fake-ticket-app/src/androidTest/java/com/yanbo/faketicket/MainActivityTest.kt`
- Create: `docs/images/test-results/stage-v2-02/evidence.md`
- Create selected screenshots under `docs/images/test-results/stage-v2-02/`
- Modify: `docs/stages/v2/02_FakeTicket真实布局页面骨架.md`
- Modify: `docs/stages/v2/03_FakeTicket场次票档与订单边界.md` only to change its status to `READY` after stage 02 passes
- Modify: `00_项目执行总览.md`

`DiscoveryContent.kt` 只保存阶段 02 的展示 fixture，不引入库存、订单或销售规则。`DiscoveryScreens.kt` 只负责首页、搜索结果、三亚详情和预约选择页面。原 `Screens.kt` 保留阶段 03 以后才会复验的销售、票档、订单和异常页面。

## 4. 阶段 02 详细实施

### Task 1: 锁定阶段与保护 dirty worktree

**Files:**

- Modify: `docs/stages/v2/02_FakeTicket真实布局页面骨架.md`
- Modify: `00_项目执行总览.md`

- [ ] **Step 1: 记录工作区保护清单**

Run:

```bash
git status --short
git diff -- android-agent/src/main/AndroidManifest.xml \
  android-agent/src/main/java/com/yanbo/androidagent/MainActivity.kt \
  android-agent/src/main/java/com/yanbo/androidagent/accessibility \
  android-agent/src/main/java/com/yanbo/androidagent/ui/console
```

Expected: 命令成功；输出只用于确认已有修改，不执行恢复、清理或暂存。

- [ ] **Step 2: 将阶段 02 标记为进行中**

在阶段 02 任务包写入：

```markdown
- 状态：`IN_PROGRESS`
```

总览同步为：

```markdown
当前整体状态：`IN_PROGRESS`
当前唯一阶段：`02 FakeTicket 真实布局页面骨架（IN_PROGRESS）`
```

- [ ] **Step 3: 运行阶段 02 修改前基线**

Run:

```bash
./gradlew :fake-ticket-app:testDebugUnitTest \
  :fake-ticket-app:lintDebug \
  :fake-ticket-app:assembleDebug \
  --rerun-tasks --console=plain
```

Expected: `BUILD SUCCESSFUL`。若失败，阶段 02 标记 `BLOCKED` 或 `FAILED`，先记录基线失败，不修改页面代码。

- [ ] **Step 4: 提交阶段开始状态**

```bash
git add -- 00_项目执行总览.md docs/stages/v2/02_FakeTicket真实布局页面骨架.md
git commit -m "[docs]: 开始阶段02页面骨架"
```

### Task 2: 固化发现流程内容与语义 ID

**Files:**

- Create: `fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/discovery/DiscoveryContent.kt`
- Modify: `fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/components/FakeTicketTestTags.kt`
- Create: `fake-ticket-app/src/test/java/com/yanbo/faketicket/ui/discovery/DiscoveryContentTest.kt`

- [ ] **Step 1: 先写失败的展示合同测试**

测试必须精确断言完整标题、城市顺序、三亚日期范围和详情字段：

```kotlin
class DiscoveryContentTest {
    @Test
    fun `target performance keeps Sanya inside the three-city card`() {
        assertEquals("周杰伦【嘉年华】世界巡回演唱会", DiscoveryContent.performanceTitle)
        assertEquals(listOf("青岛", "三亚", "南京"), DiscoveryContent.cities.map { it.name })
        assertEquals("12.18-12.20", DiscoveryContent.cities.single { it.name == "三亚" }.dateRange)
        assertEquals("预约抢票", DiscoveryContent.cities.single { it.name == "三亚" }.actionText)
    }

    @Test
    fun `Sanya detail matches the approved recognition baseline`() {
        assertEquals("三亚站", DiscoveryContent.station)
        assertEquals("2026.12.18-12.20", DiscoveryContent.fullDateRange)
        assertEquals("¥580-2380", DiscoveryContent.priceRange)
        assertEquals("三亚市体育中心白鹭体育场", DiscoveryContent.venue)
    }
}
```

- [ ] **Step 2: 运行测试确认红态**

Run:

```bash
./gradlew :fake-ticket-app:testDebugUnitTest \
  --tests com.yanbo.faketicket.ui.discovery.DiscoveryContentTest \
  --rerun-tasks --console=plain
```

Expected: `FAILED`，原因是 `DiscoveryContent` 尚不存在。

- [ ] **Step 3: 增加最小展示 fixture**

`DiscoveryContent.kt` 使用以下完整结构：

```kotlin
package com.yanbo.faketicket.ui.discovery

data class CityCardContent(
    val name: String,
    val dateRange: String,
    val actionText: String,
)

object DiscoveryContent {
    const val homeCity = "南京"
    const val performanceTitle = "周杰伦【嘉年华】世界巡回演唱会"
    const val tourSummary = "以下3个城市巡演中"
    const val detailTitle = "三亚·阳光 三亚 嘉年华2026周杰伦演唱会"
    const val station = "三亚站"
    const val fullDateRange = "2026.12.18-12.20"
    const val priceRange = "¥580-2380"
    const val venue = "三亚市体育中心白鹭体育场"
    const val reserveAction = "预约抢票"

    val cities = listOf(
        CityCardContent("青岛", "待公布", "预约抢票"),
        CityCardContent("三亚", "12.18-12.20", "预约抢票"),
        CityCardContent("南京", "待公布", "缺货登记"),
    )
}
```

- [ ] **Step 4: 增加 v2 稳定语义 ID**

`FakeTicketTestTags.kt` 至少包含：

```kotlin
const val INPUT_HOME_SEARCH = "input_home_search"
const val ACTION_HOME_SEARCH = "action_home_search"
const val CARD_TARGET_PERFORMANCE = "card_target_performance"
const val CITY_SANYA = "city_sanya"
const val ACTION_CITY_RESERVE = "action_city_reserve"
const val PAGE_PERFORMANCE_DETAIL = "page_performance_detail"
const val TEXT_PERFORMANCE_TITLE = "text_performance_title"
const val TEXT_CITY = "text_city"
const val TEXT_DATE_RANGE = "text_date_range"
const val ACTION_RESERVE_OR_BUY = "action_reserve_or_buy"
const val PAGE_RESERVATION_SELECT = "page_reservation_select"
const val ACTION_CONFIRM_RESERVATION = "action_confirm_reservation"
```

阶段 02 不给场次和票档增加临时 ID；阶段 03 使用 reference 02 已冻结的场次与票档 ID。

- [ ] **Step 5: 运行合同测试确认绿态**

Run:

```bash
./gradlew :fake-ticket-app:testDebugUnitTest \
  --tests com.yanbo.faketicket.ui.discovery.DiscoveryContentTest \
  --rerun-tasks --console=plain
```

Expected: `BUILD SUCCESSFUL`，新增测试全部通过。

### Task 3: 先建立 Compose 发现流程失败测试

**Files:**

- Create: `fake-ticket-app/src/androidTest/java/com/yanbo/faketicket/support/ShellTestDevice.kt`
- Modify: `fake-ticket-app/src/androidTest/java/com/yanbo/faketicket/MainActivityTest.kt`
- Create: `fake-ticket-app/src/androidTest/java/com/yanbo/faketicket/FakeTicketDiscoveryFlowTest.kt`

- [ ] **Step 1: 抽取已验证的 vivo launcher helper**

`ShellTestDevice.kt` 提供完整的 shell 执行和启动检查：

```kotlin
package com.yanbo.faketicket.support

import androidx.test.platform.app.InstrumentationRegistry
import java.io.FileInputStream

object ShellTestDevice {
    fun run(command: String): String {
        val descriptor = InstrumentationRegistry.getInstrumentation()
            .uiAutomation
            .executeShellCommand(command)
        return descriptor.use {
            FileInputStream(it.fileDescriptor).bufferedReader().use { reader -> reader.readText() }
        }
    }

    fun launchFakeTicket() {
        val output = run(
            "am start -W -a android.intent.action.MAIN " +
                "-c android.intent.category.LAUNCHER -f 0x10008000 " +
                "-n com.yanbo.faketicket/.MainActivity",
        )
        check("Status: ok" in output) { "FakeTicket launch failed: $output" }
    }
}
```

`MainActivityTest` 改为调用 `ShellTestDevice.launchFakeTicket()`，保持原启动断言不变。

- [ ] **Step 2: 写首页到预约页的失败测试**

`FakeTicketDiscoveryFlowTest` 至少覆盖：

```kotlin
@RunWith(AndroidJUnit4::class)
class FakeTicketDiscoveryFlowTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Before
    fun launch() = ShellTestDevice.launchFakeTicket()

    @Test
    fun userCanReachSanyaReservationFromHome() {
        composeRule.onNodeWithTag(FakeTicketTestTags.INPUT_HOME_SEARCH)
            .performTextInput(DiscoveryContent.performanceTitle)
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_HOME_SEARCH).performClick()

        composeRule.onNode(
            hasTestTag(FakeTicketTestTags.CARD_TARGET_PERFORMANCE) and
                hasAnyDescendant(hasTestTag(FakeTicketTestTags.CITY_SANYA)),
        ).assertExists()
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_CITY_RESERVE).performClick()

        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_PERFORMANCE_DETAIL).assertIsDisplayed()
        composeRule.onNodeWithText(DiscoveryContent.fullDateRange).assertIsDisplayed()
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_RESERVE_OR_BUY).performClick()
        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_RESERVATION_SELECT).assertIsDisplayed()
    }

    @Test
    fun incompleteTitleDoesNotExposeTheTargetCardOrSanyaAction() {
        composeRule.onNodeWithTag(FakeTicketTestTags.INPUT_HOME_SEARCH)
            .performTextInput("周杰伦")
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_HOME_SEARCH).performClick()

        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_SEARCH_RESULTS).assertIsDisplayed()
        composeRule.onAllNodesWithTag(FakeTicketTestTags.CARD_TARGET_PERFORMANCE)
            .assertCountEquals(0)
        composeRule.onAllNodesWithTag(FakeTicketTestTags.ACTION_CITY_RESERVE)
            .assertCountEquals(0)
    }
}
```

- [ ] **Step 3: 增加返回与错误卡片关系测试**

同一测试类再增加：

```kotlin
@Test
fun SanyaIsNotExposedOutsideTheTargetPerformanceCard() {
    openSearchResults()
    composeRule.onAllNodesWithTag(FakeTicketTestTags.CITY_SANYA).assertCountEquals(1)
    composeRule.onNode(
        hasTestTag(FakeTicketTestTags.CARD_TARGET_PERFORMANCE) and
            hasAnyDescendant(hasTestTag(FakeTicketTestTags.ACTION_CITY_RESERVE)),
    ).assertExists()
}

@Test
fun systemBackReturnsReservationToDetailThenResultsThenHome() {
    openReservationSelect()
    ShellTestDevice.run("input keyevent KEYCODE_BACK")
    composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_PERFORMANCE_DETAIL).assertIsDisplayed()
    ShellTestDevice.run("input keyevent KEYCODE_BACK")
    composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_SEARCH_RESULTS).assertIsDisplayed()
    ShellTestDevice.run("input keyevent KEYCODE_BACK")
    composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_HOME).assertIsDisplayed()
}
```

- [ ] **Step 4: 编译并运行测试确认红态**

Run:

```bash
./gradlew :fake-ticket-app:assembleDebugAndroidTest --rerun-tasks --console=plain
TASK_DEVICE_SERIAL="$(adb devices -l | awk '/model:V2453A/ && / device / {print $1; exit}')"
test -n "$TASK_DEVICE_SERIAL"
ANDROID_SERIAL="$TASK_DEVICE_SERIAL" \
  ./gradlew :fake-ticket-app:connectedDebugAndroidTest \
  --rerun-tasks --console=plain
```

Expected: 编译成功；发现流程测试失败在缺少新的语义节点或页面，而不是 runner、安装或超时错误。

### Task 4: 实现首页与目标演出卡

**Files:**

- Create: `fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/discovery/DiscoveryScreens.kt`
- Modify: `fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/screens/Screens.kt`

- [ ] **Step 1: 实现首页搜索布局**

`HomeDiscoveryScreen` 必须满足：顶部城市为南京、搜索输入位于顶部区域、按钮使用 `ACTION_HOME_SEARCH`、输入为空时按钮禁用、提交时只传递 trim 后文本。

```kotlin
@Composable
fun HomeDiscoveryScreen(onSearch: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxSize().testTag(FakeTicketTestTags.PAGE_HOME),
    ) {
        Text(DiscoveryContent.homeCity)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("搜索演出、艺人或场馆") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(FakeTicketTestTags.INPUT_HOME_SEARCH),
        )
        Button(
            onClick = { onSearch(query.trim()) },
            enabled = query.isNotBlank(),
            modifier = Modifier.testTag(FakeTicketTestTags.ACTION_HOME_SEARCH),
        ) {
            Text("搜索")
        }
    }
}
```

- [ ] **Step 2: 实现搜索结果卡片和同卡城市关系**

`SearchResultsDiscoveryScreen` 只在输入与完整标题精确匹配时显示结果，避免短词或相似标题进入可执行流程。匹配时使用单个 `Card` 作为 `CARD_TARGET_PERFORMANCE` 节点。青岛、三亚、南京全部是该 Card 的后代；只有三亚的预约按钮带 `ACTION_CITY_RESERVE`。

```kotlin
@Composable
fun SearchResultsDiscoveryScreen(query: String, onOpenSanya: () -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize().testTag(FakeTicketTestTags.PAGE_SEARCH_RESULTS)) {
        if (query == DiscoveryContent.performanceTitle) {
            item {
                Card(modifier = Modifier.fillMaxWidth().testTag(FakeTicketTestTags.CARD_TARGET_PERFORMANCE)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(DiscoveryContent.performanceTitle)
                        Text(DiscoveryContent.tourSummary)
                        DiscoveryContent.cities.forEach { city ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (city.name == "三亚") {
                                            Modifier.testTag(FakeTicketTestTags.CITY_SANYA)
                                        } else {
                                            Modifier
                                        },
                                    ),
                            ) {
                                Text(city.name)
                                Text(city.dateRange)
                                if (city.name == "三亚") {
                                    TextButton(
                                        onClick = onOpenSanya,
                                        modifier = Modifier.testTag(FakeTicketTestTags.ACTION_CITY_RESERVE),
                                    ) { Text(city.actionText) }
                                } else {
                                    Text(city.actionText)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item { Text("未找到匹配演出") }
        }
    }
}
```

- [ ] **Step 3: 从旧 `Screens.kt` 删除重复发现页函数**

删除旧 `HomeScreen`、`SearchScreen`、`SearchResultsScreen` 和 `DetailScreen`，防止两套同义页面并存。阶段 03 以后使用的销售、票档、订单、支付和异常函数保持不变。

- [ ] **Step 4: 运行 JVM 与 AndroidTest 编译**

Run:

```bash
./gradlew :fake-ticket-app:testDebugUnitTest \
  :fake-ticket-app:assembleDebugAndroidTest \
  --rerun-tasks --console=plain
```

Expected: `BUILD SUCCESSFUL`。

### Task 5: 实现三亚详情和预约选择骨架

**Files:**

- Modify: `fake-ticket-app/src/main/java/com/yanbo/faketicket/ui/discovery/DiscoveryScreens.kt`

- [ ] **Step 1: 实现详情页组合证据**

详情页必须同时显示完整标题、三亚站、日期范围、价格、地点和底部预约 CTA：

```kotlin
@Composable
fun PerformanceDetailDiscoveryScreen(onReserve: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().testTag(FakeTicketTestTags.PAGE_PERFORMANCE_DETAIL),
    ) {
        Text(
            DiscoveryContent.detailTitle,
            modifier = Modifier.testTag(FakeTicketTestTags.TEXT_PERFORMANCE_TITLE),
        )
        Text(
            DiscoveryContent.station,
            modifier = Modifier.testTag(FakeTicketTestTags.TEXT_CITY),
        )
        Text(
            DiscoveryContent.fullDateRange,
            modifier = Modifier.testTag(FakeTicketTestTags.TEXT_DATE_RANGE),
        )
        Text(DiscoveryContent.priceRange)
        Text(DiscoveryContent.venue)
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onReserve,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(FakeTicketTestTags.ACTION_RESERVE_OR_BUY),
        ) { Text(DiscoveryContent.reserveAction) }
    }
}
```

- [ ] **Step 2: 实现预约选择页边界**

阶段 02 只建立页面根、标题和禁用确认按钮；不提前实现阶段 03 的三个场次、七个票档、数量或订单：

```kotlin
@Composable
fun ReservationSelectDiscoveryScreen() {
    Column(
        modifier = Modifier.fillMaxSize().testTag(FakeTicketTestTags.PAGE_RESERVATION_SELECT),
    ) {
        Text("选择预约")
        Text(DiscoveryContent.detailTitle)
        Spacer(Modifier.weight(1f))
        Button(
            onClick = {},
            enabled = false,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(FakeTicketTestTags.ACTION_CONFIRM_RESERVATION),
        ) { Text("确定") }
    }
}
```

- [ ] **Step 3: 运行发现流程测试**

Run:

```bash
TASK_DEVICE_SERIAL="$(adb devices -l | awk '/model:V2453A/ && / device / {print $1; exit}')"
test -n "$TASK_DEVICE_SERIAL"
ANDROID_SERIAL="$TASK_DEVICE_SERIAL" \
  ./gradlew :fake-ticket-app:connectedDebugAndroidTest \
  --rerun-tasks --console=plain
```

Expected: 首页、同卡三亚、详情、预约页和返回测试进入绿态。

### Task 6: 接通 canonical 路由并保持系统返回

**Files:**

- Modify: `fake-ticket-app/src/main/java/com/yanbo/faketicket/navigation/FakeTicketRoute.kt`
- Modify: `fake-ticket-app/src/main/java/com/yanbo/faketicket/navigation/FakeTicketPage.kt`
- Modify: `fake-ticket-app/src/main/java/com/yanbo/faketicket/navigation/FakeTicketNavHost.kt`
- Modify: `fake-ticket-app/src/test/java/com/yanbo/faketicket/FakeTicketPageContractTest.kt`

- [ ] **Step 1: 先修改页面合同测试**

合同测试必须新增：

```kotlin
assertEquals("performance_detail", FakeTicketPage.PERFORMANCE_DETAIL.route)
assertEquals("page_performance_detail", FakeTicketPage.PERFORMANCE_DETAIL.tag)
assertEquals("reservation_select", FakeTicketPage.RESERVATION_SELECT.route)
assertEquals("page_reservation_select", FakeTicketPage.RESERVATION_SELECT.tag)
```

删除对旧 `DETAIL/page_detail` 的断言；完整枚举数量按实际 canonical 页面列表断言，路由和 tag 仍必须全部唯一。

- [ ] **Step 2: 运行合同测试确认红态**

Run:

```bash
./gradlew :fake-ticket-app:testDebugUnitTest \
  --tests com.yanbo.faketicket.FakeTicketPageContractTest \
  --rerun-tasks --console=plain
```

Expected: `FAILED`，原因是新 canonical 页面尚未加入枚举和 route。

- [ ] **Step 3: 修改 route 和 page**

`FakeTicketRoute` 新增：

```kotlin
const val PERFORMANCE_DETAIL = "performance_detail"
const val RESERVATION_SELECT = "reservation_select"
const val SEARCH_QUERY = "query"
const val SEARCH_RESULTS_PATTERN = "$SEARCH_RESULTS?$SEARCH_QUERY={$SEARCH_QUERY}"

fun searchResults(query: String): String =
    "$SEARCH_RESULTS?$SEARCH_QUERY=${Uri.encode(query)}"
```

`FakeTicketPage` 使用：

```kotlin
PERFORMANCE_DETAIL(FakeTicketRoute.PERFORMANCE_DETAIL, "page_performance_detail"),
RESERVATION_SELECT(FakeTicketRoute.RESERVATION_SELECT, "page_reservation_select"),
```

旧 `DETAIL` 从 canonical 枚举移除。旧 route 常量只有在现有 FakeTicket 单元测试仍直接引用时暂时保留；没有引用时一并删除。

- [ ] **Step 4: 重接 NavHost**

发现流程固定为：

```text
HOME -> SEARCH_RESULTS -> PERFORMANCE_DETAIL -> RESERVATION_SELECT
```

对应回调为：

```kotlin
HomeDiscoveryScreen(
    onSearch = { query ->
        navController.navigate(FakeTicketRoute.searchResults(query))
    },
)

composable(
    route = FakeTicketRoute.SEARCH_RESULTS_PATTERN,
    arguments = listOf(
        navArgument(FakeTicketRoute.SEARCH_QUERY) { type = NavType.StringType },
    ),
) { entry ->
    SearchResultsDiscoveryScreen(
        query = entry.arguments?.getString(FakeTicketRoute.SEARCH_QUERY).orEmpty(),
        onOpenSanya = { navController.navigate(FakeTicketRoute.PERFORMANCE_DETAIL) },
    )
}

PerformanceDetailDiscoveryScreen(
    onReserve = { navController.navigate(FakeTicketRoute.RESERVATION_SELECT) },
)

ReservationSelectDiscoveryScreen()
```

`FakeTicketRoute.kt` 引入 `android.net.Uri`；`FakeTicketNavHost.kt` 引入 `NavType` 和 `navArgument`。使用 Navigation Compose 默认 back stack，不加入自定义全局返回或自动跳转。错误或缺失 query 只显示空结果，不显示目标卡、三亚或预约动作。

- [ ] **Step 5: 运行合同与发现流程测试确认绿态**

Run:

```bash
./gradlew :fake-ticket-app:testDebugUnitTest \
  :fake-ticket-app:assembleDebugAndroidTest \
  --rerun-tasks --console=plain
```

Expected: `BUILD SUCCESSFUL`。

### Task 7: 完成旋转、可访问性和真机证据

**Files:**

- Modify: `fake-ticket-app/src/androidTest/java/com/yanbo/faketicket/FakeTicketDiscoveryFlowTest.kt`
- Create: `docs/images/test-results/stage-v2-02/evidence.md`
- Create selected PNG evidence under `docs/images/test-results/stage-v2-02/`

- [ ] **Step 1: 增加旋转保持测试**

测试在搜索结果页和详情页分别执行 `wm user-rotation lock 1`，等待 idle 后重新断言页面 root、目标标题和三亚节点。测试结束使用 `finally` 恢复执行前的 `accelerometer_rotation`、`user_rotation` 和 `wm fixed-to-user-rotation` 状态。

核心结构：

```kotlin
val originalAuto = ShellTestDevice.run("settings get system accelerometer_rotation").trim()
val originalRotation = ShellTestDevice.run("settings get system user_rotation").trim()
try {
    ShellTestDevice.run("wm fixed-to-user-rotation enabled")
    ShellTestDevice.run("wm user-rotation lock 1")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_PERFORMANCE_DETAIL).assertIsDisplayed()
    composeRule.onNodeWithText(DiscoveryContent.detailTitle).assertIsDisplayed()
} finally {
    ShellTestDevice.run("wm user-rotation lock $originalRotation")
    ShellTestDevice.run("wm fixed-to-user-rotation default")
    ShellTestDevice.run("settings put system accelerometer_rotation $originalAuto")
    ShellTestDevice.run("settings put system user_rotation $originalRotation")
}
```

- [ ] **Step 2: 验证 testTag 暴露为 resource-id**

安装主 APK，启动首页后运行：

```bash
TASK_DEVICE_SERIAL="$(adb devices -l | awk '/model:V2453A/ && / device / {print $1; exit}')"
test -n "$TASK_DEVICE_SERIAL"
adb -s "$TASK_DEVICE_SERIAL" install -r \
  fake-ticket-app/build/outputs/apk/debug/fake-ticket-app-debug.apk
adb -s "$TASK_DEVICE_SERIAL" shell am start -W \
  -a android.intent.action.MAIN \
  -c android.intent.category.LAUNCHER \
  -n com.yanbo.faketicket/.MainActivity
adb -s "$TASK_DEVICE_SERIAL" shell uiautomator dump \
  /data/local/tmp/stage-v2-02-home.xml
adb -s "$TASK_DEVICE_SERIAL" shell cat \
  /data/local/tmp/stage-v2-02-home.xml | \
  rg 'input_home_search|action_home_search'
adb -s "$TASK_DEVICE_SERIAL" shell rm \
  /data/local/tmp/stage-v2-02-home.xml
```

Expected: 输出包含首页输入框和搜索按钮的稳定 ID，临时 dump 被删除。

- [ ] **Step 3: 生成筛选后的 FakeTicket 截图证据**

Compose 测试将首页、搜索结果、三亚详情、预约页的图像保存到 FakeTicket 私有 `files/stage-v2-02/`。只把确认不含通知、账号或其他应用内容的四张 PNG 复制到 `docs/images/test-results/stage-v2-02/`。证据文件必须记录设备型号、Android 版本、方向、APK versionName、测试类和用途。

- [ ] **Step 4: 人工检查桌面和横屏布局**

检查四页均满足：文字无截断、卡片不嵌套卡片、三亚在目标演出卡内、CTA 不遮挡内容、横屏可滚动、返回路径正确。发现任一重叠或错卡关系时，测试和阶段状态保持失败。

### Task 8: 阶段 02 完整门禁与交接

**Files:**

- Modify: `docs/images/test-results/stage-v2-02/evidence.md`
- Modify: `docs/stages/v2/02_FakeTicket真实布局页面骨架.md`
- Modify: `docs/stages/v2/03_FakeTicket场次票档与订单边界.md`
- Modify: `00_项目执行总览.md`

- [ ] **Step 1: 运行完整自动化门禁**

Run serially:

```bash
./gradlew :fake-ticket-app:testDebugUnitTest \
  :android-agent:testDebugUnitTest \
  --rerun-tasks --console=plain

./gradlew :fake-ticket-app:lintDebug \
  :android-agent:lintDebug \
  --rerun-tasks --console=plain

./gradlew :fake-ticket-app:assembleDebug \
  :android-agent:assembleDebug \
  :fake-ticket-app:assembleDebugAndroidTest \
  --rerun-tasks --console=plain

TASK_DEVICE_SERIAL="$(adb devices -l | awk '/model:V2453A/ && / device / {print $1; exit}')"
test -n "$TASK_DEVICE_SERIAL"
ANDROID_SERIAL="$TASK_DEVICE_SERIAL" \
  ./gradlew :fake-ticket-app:connectedDebugAndroidTest \
  --rerun-tasks --console=plain
```

Expected: 四条命令退出码均为 0；所有报告无失败、错误、跳过或空测试。

- [ ] **Step 2: 运行范围和敏感信息检查**

Run:

```bash
git diff --check
git status --short
git diff --name-only | rg -v \
  '^(fake-ticket-app/src/|docs/images/test-results/stage-v2-02/|docs/stages/v2/02_|docs/stages/v2/03_|00_项目执行总览.md$)'
git ls-files | rg '(\.jks$|\.keystore$|\.p12$|\.pfx$|id_rsa$|id_ed25519$|private.?key)' || true
```

Expected: `git diff --check` 成功；范围检查不输出新增越界文件；敏感文件扫描无匹配。

- [ ] **Step 3: 写阶段证据和状态**

只有全部门禁通过时：

```markdown
docs/stages/v2/02...: - 状态：`VERIFIED`
docs/stages/v2/03...: - 状态：`READY`
00_项目执行总览.md: 当前唯一阶段：`03 FakeTicket 场次票档与订单边界（READY）`
```

证据必须记录命令、工作目录、退出码、测试数量、Lint 汇总、设备型号/Android 版本、四页截图、首个失败与修复、已知限制和下一阶段门禁。

- [ ] **Step 4: 精确暂存并提交实现**

先确认 `git diff --cached --name-only` 不包含 AndroidAgent 既有 dirty 文件，再按实际改动拆分：

```bash
git add -- fake-ticket-app/src/main fake-ticket-app/src/test fake-ticket-app/src/androidTest
git commit -m "[feat]: 重建FakeTicket发现流程"

git add -- docs/images/test-results/stage-v2-02 \
  docs/stages/v2/02_FakeTicket真实布局页面骨架.md \
  docs/stages/v2/03_FakeTicket场次票档与订单边界.md \
  00_项目执行总览.md
git commit -m "[docs]: 完成阶段02页面骨架"
```

- [ ] **Step 5: 停止执行**

报告阶段 02 最终状态、提交、命令与限制。即使阶段 03 已为 `READY`，也不在同一任务开始阶段 03。

## 5. 阶段 03-14 逐阶段计划

### 阶段 03：FakeTicket 场次票档与订单边界

- 在预约页实现三个精确场次、七个票档、数量和已有实名资料 fixture。
- 总额由票档单价、数量和明确费用计算；支付页面只显示“由用户处理”，移除可由 Agent 点击的模拟支付动作。
- 单元测试覆盖场次唯一匹配、票档顺序、数量边界、总额上限和未选场次时确认禁用。
- Compose 真机测试覆盖精确场次、票档、订单摘要和支付页停止。

### 阶段 04：FakeTicket 开售排队与异常场景

- 使用可注入时钟实现未开售、开售可购买、售罄和库存确定性变化。
- 增加排队成功、失败、超时、网络错误、阻断弹窗、登录失效、风控、验证码和未知页 fixture。
- 每个场景提供受控 reset；测试不依赖真实网络、系统时间或随机数。

### 阶段 05：Agent 任务配置、目标模式与权限

- 实现构建内 `TargetProfileRegistry` 与完整 `TicketTask` 表单。
- 用户逐次确认演出、三亚、日期时间、票档顺序、数量、总额和点击间隔。
- 提供 Accessibility、截图和通知权限状态，以及控制台和前台通知停止入口。
- 点击启动只创建任务请求，不主动打开真实大麦。

### 阶段 06：目标身份与 Accessibility 观测

- 将当前 FakeTicket-only verifier 收敛为 profile 驱动的包名、版本和签名验证。
- 建立不可变 Accessibility Observation，节点引用及时释放。
- 前台包失焦、签名不可读、版本越界和错误摘要全部产生零动作稳定原因码。
- 真实目标启动器接口对大麦返回“等待用户置前台”，只允许测试 fixture 启动 FakeTicket。

### 阶段 07：截图、OCR 与证据归一化

- Accessibility 截图优先，必要时由用户逐次授权 MediaProjection。
- 离线中文 OCR 与 Observation/frame 强绑定，Bitmap 和截图资源有界释放。
- 原始截图、OCR 和节点树只保存在 AndroidAgent 私有目录。
- 节点证据足够时不启动 OCR；OCR 低于 0.85 只记录不执行。

### 阶段 08：元素定位与页面状态

- 实现文本归一化、页面区域、同卡、父子、邻近和唯一候选评分。
- FakeTicket 使用稳定 ID 强证据；大麦 recognizer 使用 profile 关系规则。
- 状态置信度低于 0.90、同分候选、跨卡拼接和旧 frame 全部拒绝。

### 阶段 09：规则决策与动作校验

- `RuleDecisionProvider` 每轮最多产生一个候选动作。
- `ActionValidator` 按运行、模式、身份、新鲜度、状态、关系、任务字段、金额和能力顺序拒绝。
- Provider、LLM、调试入口和执行器都不能绕过 validator。
- 错包、错签名、旧 Observation、错误场次、错误票档和金额超限测试必须为零动作。

### 阶段 10：受控导航与动作执行

- 实现输入、节点点击、边界点击、滑动、返回和后动作页面变化验证。
- 每次动作重新获取目标节点；不复用 AccessibilityNodeInfo 或旋转前 bounds。
- 在 FakeTicket 完成首页到预约页的确定性导航。

### 阶段 11：连续点击与排队停止

- 默认间隔 200 ms、硬下限 100 ms、最多 100 次、最长 15 秒。
- 每次分发前校验身份、状态和停止信号；每 500 ms 或每 5 次重新定位。
- 检测排队、目标移动、包失焦、用户停止、权限撤销或任一上限立即取消。
- 排队后只观察，不刷新、不返回、不自动重排。

### 阶段 12：FakeTicket 端到端联调

- 贯通配置、首页搜索、三亚、预约、开售、排队、精确场次、票档、数量、订单复核和支付页停止。
- 正常流程先连续执行 5 次；任何失败保留 runId、状态序列和脱敏证据。

### 阶段 13：日志回放与有限恢复

- 应用私有目录保存 JSONL、索引、失败快照和哈希引用。
- FakeTicket 只允许确定性有限恢复；真实目标风险、登录、排队失败、未知页和金额问题不自动恢复。
- `FINISHED` 或 `FAILED` 后验证零后续动作。

### 阶段 14：FakeTicket 兼容回归与验收

- 覆盖 Android 10-16 的代表设备或模拟器；每个结果标明设备、系统、分辨率和 ROM。
- 正常流程连续 30 次至少成功 29 次。
- `NETWORK_ERROR`、`BLOCKING_DIALOG`、`UNKNOWN_PAGE` 各执行 10 次。
- 验证启动、旋转、资源释放、停止时延、签名负向、性能和无敏感数据泄露。

## 6. 阶段 15-19 真实大麦计划

### 阶段 15：目标配置与只读识别

- 用户手动打开大麦并将约定页面返回前台。
- 读取当前安装包的公开包名、versionCode、versionName 和签名摘要，人工复核后写入只读 profile。
- 只识别首页、搜索结果、目标卡内三亚、详情、场次、票档、排队、风险和支付特征。
- 整次真机验证动作计数必须为 0；布局或版本不匹配时停在 `READ_ONLY`。

### 阶段 16：非支付导航

- 用户逐次确认并手动将大麦首页置前台。
- AndroidAgent 输入完整标题，选择唯一目标演出卡内三亚，进入详情和预约页。
- 每个动作前后验证身份、唯一候选和页面变化。
- 不进入排队、选票、订单或支付。

### 阶段 17：连续点击与排队观察

- 只对唯一“预约抢票”或“立即购买”目标启用受控连续点击。
- 默认约 5 次/秒，硬上限为 10 次/秒；每次点击仍经过身份和目标验证。
- 识别排队后立即停止点击，只观察成功、失败、售罄或超时结果。

### 阶段 18：选票复核与提交边界

- 选择任务配置的精确场次、首选或有序后备票档、数量和已有实名条目。
- 提交前复核艺人、城市、完整标题、日期、时间、票档、数量和最高总额。
- 允许用户逐次确认的单次任务提交订单；进入支付页后零动作，由用户本人支付。

### 阶段 19：真实目标安全验收

- 汇总三种模式、版本变化、签名变化、布局变化、包失焦、停止、排队、风险、金额和支付边界证据。
- 支持结论只覆盖实测的大麦版本、vivo V2453A、Android 16 和实际布局；其他设备或版本保持未验证。
- 真实订单提交不进入批量、压力或无人值守回归。

## 7. 最终完成定义

以下条件全部满足才可称为项目完成：

- 阶段 02-19 全部 `VERIFIED`；阶段 20 已执行或明确 `SKIPPED_OPTIONAL`。
- FakeTicket 正常 30 次至少成功 29 次，三类异常各 10 次通过。
- 大麦包名、版本、签名和布局均属于已审查 profile。
- `READ_ONLY`、`NAVIGATION`、`PURCHASE_ASSIST` 不能越权。
- 前台包变化、错误签名、旧帧、歧义、验证码、风控、排队、用户停止、金额超限和支付页均满足零后续动作。
- 连续点击符合 200 ms 默认、100 ms 硬下限、100 次和 15 秒上限。
- 真机证据只含脱敏、筛选后的材料；仓库没有账号、个人信息、证书摘要、keystore、私钥或原始大麦截图。
- 最终报告明确列出实际验证过的设备、Android 版本、大麦版本和限制，不宣称支持未测试环境。

## 8. 提交与版本策略

- 每阶段至少拆分实现/测试与证据/状态两个提交，避免把失败证据和业务实现混在一次提交中。
- 提交信息使用团队格式，例如 `[feat]: 重建FakeTicket发现流程`、`[test]: 增加排队停止验证`、`[docs]: 完成阶段02页面骨架`。
- 未提供 Issue 编号时不虚构编号。
- 仅计划和文档变化不提升应用版本。
- 阶段 02-14 的兼容功能变化建议在形成可交付 APK 时提升 MINOR；单纯兼容修复使用 PATCH。
- 未明确要求发布或部署时，不在提交信息中加入 `(build)`，不推送、不创建 PR、不发布 APK。
