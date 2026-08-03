# Android Agent Executable Documentation System Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Create one executable project entry, 14 required stage task packs, one optional LLM stage, five technical references, and a centralized image catalog.

**Architecture:** Documentation is split by execution milestone rather than technical topic. `00_项目执行总览.md` controls sequence and gates, `docs/stages/` contains self-contained task packs, and `docs/reference/` contains stable cross-stage contracts and research. Images are centralized under `docs/images/`.

**Tech Stack:** Markdown, Git, Android/Kotlin terminology, Gradle command contracts

## Global Constraints

- The product is two native Kotlin APKs and runs without a PC or backend.
- `minSdk` is 26; full compatibility validation targets Android 10 through 15.
- MVP uses AccessibilityService, local screenshots, ML Kit Chinese OCR, state machine, rules, and action validation.
- LLM is optional stage 15 and does not block MVP; OpenCV is not a required MVP dependency.
- Agent actions are restricted to the FakeTicketApp package allowlist.
- All document images live under `docs/images/`.
- Existing root documents remain historical drafts and are not deleted.
- Every required stage includes prerequisites, file scope, steps, tests, evidence, failure handling, and a next-stage gate.

---

### Task 1: Entry Documents

**Files:**
- Create: `README.md`
- Create: `00_项目执行总览.md`

**Interfaces:**
- Consumes: approved design specification
- Produces: canonical entry, phase ledger, reusable AI execution prompt

- [ ] Write the repository README with canonical links, safety boundary, architecture choice, and historical-document notice.
- [ ] Write the execution overview with all 15 stages, dependency order, status table, execution rules, commands policy, evidence policy, and final acceptance.
- [ ] Verify every stage link uses a relative path and exactly matches its planned filename.
- [ ] Commit the entry documents.

### Task 2: Foundation and Fake App Stages

**Files:**
- Create: `docs/stages/01_工程初始化与质量基线.md`
- Create: `docs/stages/02_FakeTicketApp页面骨架与导航.md`
- Create: `docs/stages/03_FakeTicketApp业务数据与正常购票闭环.md`
- Create: `docs/stages/04_FakeTicketApp开售库存与异常场景.md`
- Create: `docs/stages/05_Agent控制台任务配置与权限引导.md`

**Interfaces:**
- Consumes: canonical package names and Gradle layout from references
- Produces: two buildable app modules and a deterministic FakeTicketApp contract

- [ ] Write each stage using the standard 16-section task-pack structure.
- [ ] Define concrete output files, tests, Gradle commands, manual checks, evidence, and stop conditions.
- [ ] Ensure stage dependencies are strictly 01 to 05 and do not require OCR, rules, LLM, or OpenCV early.
- [ ] Commit stages 01 through 05.

### Task 3: Observation and Decision Stages

**Files:**
- Create: `docs/stages/06_Accessibility节点观测与基础动作.md`
- Create: `docs/stages/07_截图管线页面快照与资源管理.md`
- Create: `docs/stages/08_OCR集成文本归一化与元素定位.md`
- Create: `docs/stages/09_页面状态检测与状态机.md`
- Create: `docs/stages/10_规则决策动作校验与包名白名单.md`

**Interfaces:**
- Consumes: FakeTicketApp semantic IDs and page states
- Produces: Observation, OCR result, AgentState, AgentAction, DecisionProvider, and ActionValidator contracts

- [ ] Write each stage using the standard task-pack structure.
- [ ] Keep action execution behind package validation and define deterministic fallback paths.
- [ ] Add exact unit/instrumented test expectations and permission-specific manual checks.
- [ ] Commit stages 06 through 10.

### Task 4: Execution, Recovery, and Optional LLM Stages

**Files:**
- Create: `docs/stages/11_高频点击限速停止与超时.md`
- Create: `docs/stages/12_端到端购票流程联调.md`
- Create: `docs/stages/13_日志失败快照回放与异常恢复.md`
- Create: `docs/stages/14_设备兼容性能回归与最终验收.md`
- Create: `docs/stages/15_LLM决策扩展_可选.md`

**Interfaces:**
- Consumes: validated observations, states, rules, and actions
- Produces: controlled rapid clicker, complete workflow, recovery artifacts, release report, and optional LLM provider

- [ ] Define rapid-click safety invariants, interruption rules, and tests.
- [ ] Define the end-to-end scenario and final 30-run acceptance evidence.
- [ ] Define structured logging, finite recovery, device matrix, performance measurements, and report formats.
- [ ] Keep stage 15 explicitly optional and require schema validation plus ActionValidator for any LLM output.
- [ ] Commit stages 11 through 15.

### Task 5: References and Image Catalog

**Files:**
- Create: `docs/reference/01_总体架构与技术选型.md`
- Create: `docs/reference/02_页面状态与数据契约.md`
- Create: `docs/reference/03_Autojs能力调研.md`
- Create: `docs/reference/04_测试策略与设备矩阵.md`
- Create: `docs/reference/05_安全边界与限制.md`
- Create: `docs/images/README.md`
- Create directories: `docs/images/architecture/`, `docs/images/flows/`, `docs/images/screens/`, `docs/images/ocr/`, `docs/images/test-results/`

**Interfaces:**
- Consumes: approved architectural and safety decisions
- Produces: stable shared contracts and image lifecycle rules

- [ ] Write architecture and data-contract references with exact names used by stage documents.
- [ ] Write Auto.js research with official URLs, version-qualified claims, and the native-Kotlin decision.
- [ ] Write test matrix and safety references without claiming universal Android compatibility.
- [ ] Write the image catalog with naming, provenance, and runtime-evidence separation rules.
- [ ] Commit references and image catalog.

### Task 6: Whole-Set Validation

**Files:**
- Modify: documentation files only when validation finds an inconsistency

**Interfaces:**
- Consumes: all generated documentation
- Produces: a coherent, linkable, placeholder-free execution system

- [ ] Count required files and verify exactly 15 stage files, five reference files, one image index, and two root entry files.
- [ ] Search for placeholders, contradictory PC/backend requirements, mandatory LLM/OpenCV language, and universal-device claims.
- [ ] Validate every relative Markdown link and every stage dependency.
- [ ] Confirm each stage has tests, evidence, failure handling, completion record, and next-stage gate.
- [ ] Review Git diff and commit final consistency fixes.
