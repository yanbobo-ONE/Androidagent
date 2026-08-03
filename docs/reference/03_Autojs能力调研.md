# Auto.js 能力调研

版本：v1.0  
调研结论：仅作能力和 API 设计参考，不作为项目依赖或运行时  
资料范围：仅使用批准设计中列出的 Auto.js Pro 官方文档链接；文档页面访问核对日期为 2026-08-03。

## 1. 结论摘要

Auto.js Pro 官方文档证明其在特定版本中覆盖无障碍操作、坐标动作、截图、OCR、图片处理、OpenCV 和 APK 项目配置。它适合帮助确认移动端自动化所需能力，但本项目正式实现固定为两个原生 Kotlin APK。

Auto.js 的能力存在 API 代际、Pro 版本、Android 版本、授权状态和设备 ROM 条件，不能把某个版本页面上的函数外推为所有 Auto.js 或所有 Android 设备均可用。

## 2. 官方能力核对

| 能力 | 官方文档能够确认的事实 | 版本/条件限定 | 本项目对应设计 |
| --- | --- | --- | --- |
| 无障碍查询与动作 | V9 `accessibility` 模块列出 `select`、`currentPackage`、`currentActivity`、`click`、`clickText`、`inputText`、`setText`、`swipe`、`performGesture(s)`、`back` 和 `performGlobalAction` | 属于 V9 第二代 API；调用依赖无障碍权限；部分全局动作另有 Android 版本要求 | 原生 `AccessibilityService` 节点观测、点击、输入、滑动、返回和事件驱动循环 |
| 事件监听 | V9 提供 `nextEvent`、`nextEventOrNull`，无障碍实例和窗口/事件接口 | V9；实际事件完整度取决于目标 UI 和系统无障碍实现 | Kotlin `callbackFlow`/`Flow` 适配系统事件，不假设每次页面变化都有完整事件 |
| 坐标动作 | 第一代坐标 API 文档提供 Android 7.0 以上的 `click`、`press`、`swipe` 和手势；页面标记该部分为 Stable | Android 7.0 以上；坐标受分辨率影响；Root/ADB 相关 API 是另一组能力，不是本项目方案 | 只执行当前观测推导且通过校验的坐标，不采用 Root/ADB，也不依赖固定坐标缩放 |
| 无障碍截图 | V9 `accessibility.takeScreenshot(displayId?)` 返回图片 Promise | 官方明确要求 Android 11 及以上 | Android 11 至 15 首选 `AccessibilityService.takeScreenshot` |
| 授权截图 | 第一代 `images` 文档提供 `requestScreenCapture`、`captureScreen`、异步截图事件和 `stopScreenCapture` | `$images.requestScreenCapture(options)` 标为 Pro 8.0 新增；需用户截图授权；后台弹授权界面在部分定制 ROM 或高版本 Android 上可能阻塞 | Android 10 使用 MediaProjection；Android 11 以上无障碍截图失败时降级到 MediaProjection |
| OCR | `$ocr` 创建 OCR、检测图片并返回文本、置信度和范围 | 官方明确标为 Pro 9.2 新增；基于 PaddleOCR；使用前需从 Pro 插件商店下载官方插件；官方明确说明打包时插件可随 APK 一并打包，无需在目标设备单独安装；OCR 区域参数标为 9.3 新增 | 项目不采用该插件；MVP 使用随 APK 打包的离线 ML Kit 中文 OCR，接口借鉴文本/置信度/边界输出 |
| 图片处理 | `images` 提供读取/保存、裁剪、缩放、旋转、灰度、二值化、找色、模板匹配和特征匹配 | 多项 API 在页面中标明 Pro/具体版本；Image 占用内存，需要及时回收；普通模板匹配对分辨率变化兼容性较差 | MVP 只实现截图和 OCR 所需最小处理；OpenCV 和模板匹配不作为默认兜底 |
| OpenCV | V9 文档说明 Auto.js Pro 9 将 OpenCV 适配为内置 `@autojs/opencv` 模块，无需执行 `npm i` | 仅说明 Pro 9 模块形态；OpenCV 本身较大，使用者仍需理解外部 API | 原生 OpenCV 保留为可选评估项，不进入 MVP 依赖图 |
| 项目与 APK | `project.json` 可配置入口、包名、版本、图标、Android 资源、权限、发布和优化；官方描述 APK 构建的准备、构建、优化、签名和打包阶段 | 项目模板标为 Pro 8.7 以上；`permissionConfig` 标为 Pro 8.8.1 新增；部分 ignore 配置标为 Pro 9.3 以上 | 原生 Gradle/Android Plugin 构建两个 APK，避免商业运行时和脚本打包约束 |

## 3. Pro 9.2 PaddleOCR 插件结论

批准范围内的官方 OCR 页面明确给出以下组合事实：

1. `$ocr` 模块是 Pro 9.2 新增。
2. 内置 OCR 模块基于 PaddleOCR。
3. 使用前需要在 Auto.js Pro 插件商店下载官方 PaddleOCR 插件。
4. 构建 APK 时，该插件可以一并打包进 APK，目标设备无需另行安装插件。
5. 检测结果包括文本、`0..1` 置信度和文本范围；OCR 对象不再使用时应释放。

因此，可以确认“Pro 9.2 官方 PaddleOCR 插件可随 APK 打包”是官方文档陈述。该结论只适用于对应的 Auto.js Pro 版本与官方插件工作流，不表示本项目选择 PaddleOCR，也不表示插件在所有 Android 版本、ABI 或设备上表现相同。

## 4. 为什么只作参考

- 交付目标是可维护的原生 Kotlin `:fake-ticket-app` 与 `:android-agent`，不需要额外 Auto.js Pro 运行时或脚本工程。
- Auto.js Pro 属于独立商业工具链；正式依赖会把授权、Pro 版本、插件安装来源和 APK 打包行为引入交付边界。
- 官方文档同时存在第一代 V8 路径、第二代 V9 路径和按 Pro 小版本新增的能力，升级时需要承担 API 与构建差异。
- 原生实现可直接把包白名单、状态机、动作校验、审计日志和停止路径做成不可绕过的 Kotlin 边界。
- 本项目要求离线中文 OCR 随 APK 打包；选择 ML Kit 是项目架构决策，Auto.js 的 PaddleOCR 能力仅作为替代引擎评估依据。

## 5. 设备与系统限制

- V9 无障碍截图只覆盖 Android 11 及以上；Android 10 必须采用另一条用户授权截图路径。
- 截图授权需要系统 UI。官方图片文档提示，部分定制 ROM 或高版本 Android 不允许后台弹出界面，调用可能阻塞；因此授权必须由前台控制台发起并设超时。
- 无障碍节点是否暴露文本、ID、点击能力取决于目标 UI。Canvas、自定义渲染和错误的语义配置会降低节点可见性。
- 前台包检测可能受获得焦点的悬浮窗影响。项目遇到包名不匹配时必须暂停，不能假设仍在目标应用。
- 坐标与普通模板匹配受分辨率、密度、旋转、分屏和系统栏影响。官方图片文档也明确指出普通找图对不同分辨率兼容性较差。
- OCR 初始化和推理时间受 CPU 架构、核心调度、图片大小、文字数量、温度和低电量状态影响，必须在真实设备矩阵测量。
- 图片对象占用较大内存，连续处理必须有界并及时释放；不能由 API 存在推导出长时间运行稳定。

这些限制说明能力验证必须按具体 Android 版本和实际设备记录，不形成全机型支持承诺。

## 6. 对原生实现的可借鉴点

- 以无障碍语义定位为主，坐标动作只消费当前节点或 OCR 边界。
- 截图能力分为 Android 11 以上无障碍截图和用户授权截图两条适配路径。
- OCR 统一输出原文、归一化文本、置信度和帧内边界，并显式释放图像资源。
- 所有异步动作返回明确结果，后续再用页面变化验证业务效果。
- 图像模板匹配的分辨率风险进入测试和限制文档，而不是被隐藏在坐标缩放中。

## 7. 官方参考链接

- [Auto.js Pro 文档首页](https://www.autojs.plus/docs/)
- [OCR/Pro 9.2 PaddleOCR 插件](https://www.autojs.plus/docs/v8/ocr.html)
- [第一代坐标自动化](https://www.autojs.plus/docs/v8/coordinatesBasedAutomation.html)
- [第一代图片处理与截图](https://www.autojs.plus/docs/v8/images.html)
- [V9 无障碍模块](https://www.autojs.plus/docs/v9/generated/modules/accessibility.html)
- [V9 内置 OpenCV 模块](https://www.autojs.plus/docs/v9/generated/modules/opencv.html)
- [项目配置与 APK 构建](https://www.autojs.plus/docs/guide/project.html)
