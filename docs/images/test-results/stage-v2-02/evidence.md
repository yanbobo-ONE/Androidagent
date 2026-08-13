# 阶段 02 真机与自动化证据

- 阶段：`02 FakeTicket 真实布局页面骨架`
- 结论：`VERIFIED`
- 日期：2026-08-13
- 工作目录：`/Users/yanbo/project/android-agent`
- 被测模块：`:fake-ticket-app`，`versionName = 1.0.0`
- 真机：vivo V2453A，Android 16（API 36），USB ADB

## 自动化门禁

| 命令 | 退出码 | 结果 |
| --- | ---: | --- |
| `./gradlew :fake-ticket-app:testDebugUnitTest :android-agent:testDebugUnitTest --rerun-tasks --console=plain` | 0 | JVM 153 项，失败 0、错误 0、跳过 0；FakeTicket 71 项，AndroidAgent 82 项 |
| `./gradlew :fake-ticket-app:lintDebug :android-agent:lintDebug --rerun-tasks --console=plain` | 0 | FakeTicket 7 条 Warning、AndroidAgent 50 条 Warning，Error 0 |
| `./gradlew :fake-ticket-app:assembleDebug :android-agent:assembleDebug :fake-ticket-app:assembleDebugAndroidTest --rerun-tasks --console=plain` | 0 | 两个 debug APK 与 FakeTicket test APK 构建成功 |
| `ANDROID_SERIAL="$TASK_DEVICE_SERIAL" ./gradlew :fake-ticket-app:connectedDebugAndroidTest --rerun-tasks --console=plain` | 0 | 最终真机重验 8 项，失败 0、错误 0、跳过 0，用时 20.487 秒 |
| `./gradlew :fake-ticket-app:lintDebug --rerun-tasks --console=plain` | 0 | 最终调整后复跑，构建成功，6 条既有 Warning、Error 0 |

完整门禁首次记录到 FakeTicket 7 条 Warning，其中 1 条 Compose Modifier 参数命名提示由本阶段引入；提交后审计已修复，最终 FakeTicket 只剩 6 条既有 SDK、Launcher 图标与默认 Locale 警告，Error 0。AndroidAgent 仍为 50 条既有 Warning、Error 0。APK 产物为 `fake-ticket-app-debug.apk`（9,908,251 bytes）、`android-agent-debug.apk`（54,886,674 bytes）和 `fake-ticket-app-debug-androidTest.apk`（997,314 bytes）。

## 真机覆盖

`FakeTicketDiscoveryFlowTest` 和 `MainActivityTest` 覆盖：

- 启动首页并显示稳定页面根。
- 输入完整标题后只展示目标演出卡，三亚动作位于同一卡片内；不完整标题不暴露目标卡或三亚动作。
- 首页到搜索结果、三亚详情、预约选择页的完整导航及系统返回栈。
- 搜索结果页与详情页切换横屏后，页面根、目标标题和三亚关系仍可识别。
- 首页 `input_home_search` 与 `action_home_search` 通过 `uiautomator dump` 暴露为稳定 resource-id；临时节点文件已删除。
- 测试结束后设备旋转设置恢复为 `accelerometer_rotation=0`、`user_rotation=0`、`fixed-to-user-rotation=default`。

## 筛选截图

四张截图来自 FakeTicketApp 私有目录中的原始测试截图，人工确认只包含 FakeTicketApp 页面，无通知、账号、其他应用或个人信息后纳入仓库。测试使用的临时外部导出文件已清理，未提交原始节点树、OCR 文本或运行日志。

| 页面 | 方向 | 文件 | 用途 |
| --- | --- | --- | --- |
| 首页 | 竖屏 | [01-home-portrait.png](01-home-portrait.png) | 搜索入口、品牌层级和底部导航 |
| 搜索结果 | 竖屏 | [02-search-results-portrait.png](02-search-results-portrait.png) | 目标演出卡及卡内青岛/三亚/南京关系 |
| 三亚详情 | 竖屏 | [03-performance-detail-portrait.png](03-performance-detail-portrait.png) | 完整标题、城市与预约入口 |
| 预约选择 | 竖屏 | [04-reservation-select-portrait.png](04-reservation-select-portrait.png) | 页面骨架及禁用的确定按钮 |

人工检查确认：四页文字无截断和遮挡，没有卡片嵌套卡片；CTA 未遮挡内容；横屏内容可滚动；系统返回顺序正确。横屏测试截图只用于本地人工检查，未纳入筛选证据。

## 首个失败与修复

1. 测试先行时，`DiscoveryContentTest` 因发现页 fixture 尚不存在而失败；补充固定标题、城市和详情内容后转绿。
2. 首次真机发现流程有 4 项失败，首页缺少 `input_home_search`；实现四页 Compose 骨架和 canonical 导航后转绿。
3. vivo 真机旋转期间直接等待 Compose idle 曾触发布局测量异常，且从测试进程执行 UIAutomator dump 不稳定；旋转用例改为每页独立启动，并通过只读 Accessibility 根节点断言当前有效布局，最终 8 项全绿。
4. 初次 Unified Test Platform 运行时设备锁屏导致安装生命周期失败；仅使用标准唤醒和关闭系统键盘锁后重跑通过，未绕过设备安全机制。
5. 提交后 Lint 审计发现本阶段新增 1 条 `ModifierParameter` Warning；将 `DetailLine` 的参数改为 Compose 约定名称 `modifier` 后复跑消除。

## 限制与下一门禁

- 本阶段只验证 vivo V2453A / Android 16；Android 10–15、其他 ROM、分辨率和字体缩放尚未验证。
- 预约页只提供页面根、标题和禁用确定按钮；场次、票档、数量、订单与支付停止边界属于阶段 03。
- 本阶段未连接网络、真实账号、支付 SDK 或真实大麦，也未执行 AndroidAgent 自动化动作。
- 阶段 03 只有在本证据、阶段 02 状态和提交范围确认后才可开始；本次任务在阶段 02 交接后停止。
