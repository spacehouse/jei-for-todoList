# 项目待办总览

本文用于记录 jei-for-todolist（todoList 主模组的 JEI 附属）的整体改动状态，按 `进行中`、`待同步`、`计划中`、`已完成`、`已废弃` 五类维护，分区口径与主仓库 `todoList/TODO.md` 一致。附属自身的待办以本文为准；需要主模组配合的能力只在条目里注明依赖，由主仓库 TODO 立项，本文不重复列。版本矩阵与路线见 `ROADMAP.md`，使用说明见 `README.md`。

更新日期：`2026-12-30`

## 进行中

- 【feat】JEI 配方界面「生成待办列表任务」（2026-11-28 立项；modid `jei_todolist`；首个发布版本 1.0.0，**尚未发布**，发布前一直留在本区）。本分支 `1.21.1`
  - 范围：单按钮 + 悬停调整数量（滚轮 / 上下方向键 / 数字键）+ 点击生成任务导入 JSON v1（目标 + 直接材料，全部 ITEM_COLLECT）；主模组导入网络包为主通道，文件 + 命令 / 剪贴板为兜底。现行设计见 `docs/in-progress/feat-jei-addon.md`，逐轮过程见主仓库同名文档 §6~§11
  - 现状：七条分支（`ROADMAP.md` §1）构建全绿、单机核心冒烟全部 PASS（2026-12-26）。本分支：Fabric / Forge / NeoForge 核心冒烟 PASS（2026-12-26）
  - 未覆盖的验证（`ROADMAP.md` §4）：非 OP 单人、专用服、无主模组兜底、局域网客机；带 NBT / 组件的变体目标只有离线自测，未做实机
  - 收尾项：① 发布准备（见「计划中」，暂缓）；② JEI 声明下限 19.52.0，只验证过 19.76.1.484

## 待同步

> (暂无)

> 多版本分支按同名分支另起。需要同步到其他分支的条目先放这里，各分支落地并实机验证后再移入「已完成」。

## 计划中

> 新需求进入本区前需先通过「需求准入三问」（见文末维护约定）。

- 【fix】数量文案与语义不一致（P1，2026-12-01 用户决定暂不处理）：提示写「目标数量 N」，N 实为配方执行次数，单次产出大于 1 时结果与文案不符，需定改文案还是改语义
- 【chore】发布准备（P2，暂缓）：2026-12-05 用户决定暂不发布，本项保持未启动，以下为恢复时的既定方案——首个发布版本 1.0.0；主模组最低支持版本 1.4.4；参照主模组走 CurseForge + Modrinth，`v*` tag 触发 GitHub Actions；发布命名按主模组格式 `<name>-v<ver>-mc<mc>-<loader>`；暂不随主模组同批上架，独立发布；release 流水线参照主仓库 `.github/workflows/release.yml`（校验 tag 与 `gradle.properties` 版本一致、按版本从 `CHANGELOG.md` 提取发布说明、发布 GitHub Release 与 Modrinth / CurseForge）；发布前把 CHANGELOG 的 `[Unreleased]` 转为 `[1.0.0] - 日期`；CI 构建还需解决主模组编译期 dev jar 来源（当前依赖本机 `../todoList/common/build/devlibs`）与 26.4.x 的 JEI 本地 jar，并先创建 Modrinth / CurseForge 项目页取得项目 ID 与 token secret
- 【feat】团队作用域：主模组导入格式 v2 已支持团队导入（`scope: "team"` + 项目选择器，协议不变），附属需要项目选择 UI 与项目角色权限提示
- 【feat】深层材料展开：借 JEI 完整配方索引按输出反查递归，复用主模组语义规则表 + 简化确认界面
- 【feat】与已有收集任务去重：需主模组侧先定语义（主模组材料反推 §10 遗留问题 1）

## 已完成

- 【docs】补充变更日志 CHANGELOG（2026-12-30）：新增 `CHANGELOG.md` / `CHANGELOG_EN.md`，格式沿用主仓库（中英文两份、按版本分节、日期 `YYYY-MM-DD`）；1.0.0 的内容先记在 `[Unreleased]`，发布时改为 `[1.0.0] - 日期` 供 release 流水线按版本提取发布说明；README 中英文版「文档」区补充链接
- 【chore】添加模组图标（2026-12-29）：图标以主模组 `icon.png` 原图打底（深灰底、彩色像素簇与白框绿对勾原样保留），右下角压一枚 JEI 角标（绿框白底 + 像素 J），存 `common/src/main/resources/assets/jei_todolist/icon.png`（960×960 PNG）；Fabric `fabric.mod.json` 声明 `icon`，Forge `mods.toml` 与 NeoForge `neoforge.mods.toml` 声明 `logoFile`，模组列表与平台页可显示。本分支构建验证：Fabric、Forge、NeoForge 离线 `build` 通过，三个 jar 均含 `assets/jei_todolist/icon.png`，已更新 `dist/`
- 【chore】主模组版本要求提升为 1.4.4 及以上（2026-12-27）：主模组 1.4.4 已于 2026-12-26 在全部版本线发布（`v1.4.4-mc*` tag）。附属元数据下限由 1.4.3 提到 1.4.4（Fabric `suggests` `>=1.4.4`；Forge / NeoForge `[1.4.4,)`，低于即拒绝加载而非降级兜底）；运行时能力探测逻辑不变；README 中英文版、ROADMAP 与设计文档同步更新，原「1.4.4 发布后复核」事项关闭。本分支构建验证：Fabric / NeoForge 离线重建通过（`:common:check` 自测 7/7）；Forge 离线不可用（`forge-1.21.1-52.1.10-userdev.jar` 的离线缓存已过期，`No cached version available for offline mode`），经用户同意后联网重建通过（`maven.neoforged.net` 在本地网络被 DNS 污染，需经用户启用的本地代理访问）；三者均已更新 `dist/`
- 【docs】重写 README、精简 ROADMAP、整理 TODO（2026-12-27）：README 补功能、截图（各线实机截图裁剪，存 `docs/images/`）、安装与使用说明、生成规则、兜底通道、版本矩阵与构建入口，并提供英文版 `README_EN.md`；ROADMAP 只保留版本矩阵、路线、验证覆盖、约束与待定项，历史决策与过程记录归位到设计文档与主仓库文档；TODO 合并「进行中」条目，多版本同步移入「已完成」
- 【feat】多版本分支同步（2026-12-19 立项，2026-12-26 完成）：六条分支（`1.21.1`、`1.21.9-1.21.11`、`26.1.x`、`26.2`、`26.3`、`26.4.x`）均自 `1.20.1` 或近线切出，构建全绿（`:common:check` 7/7 + 各加载器 `build`），实机核心冒烟 15 轮全部 PASS（五线 11 轮 + 26.4 线 4 轮），六条分支已推送 origin。证据 `smoke-reports/20261226-addon-multiline-verify/`、`smoke-reports/20261226-addon-264-verify/`。本分支 `1.21.1` 的适配点：构建体系换线（Gradle 8.11.1 / architectury-loom 1.13.467 / Java 21）；变体目标改 1.21 组件语法 `id[组件ID=SNBT,...]`；`ResourceLocation.fromNamespaceAndPath`；Toast 改 `SystemToastId`；新增 neoforge 模块；JEI 下限提至 19.52.0（`getTagKey` 引入版本，中间版本点击即崩）

- 【fix】去掉导入包成功路径的 Toast（2026-12-05 完成，Fabric + Forge 单机实机 PASS）：2026-11-29 接入导入包时在成功回执上加的「已导入 N 条待办任务」Toast，与第四轮交互定稿（成功路径不弹 Toast，主仓库 §9）相悖。现改为成功静默、反馈靠 HUD 即时刷新；失败 Toast 与剪贴板兜底 Toast 按原决定保留；语言键 `gui.jei_todolist.message.import_success` 一并删除。证据：`smoke-reports/20261201-addon-p0-verify/*-sp-toast-2-after-click.png`（点击后右上角无 Toast，HUD 出现 `收集 箱子 ×2` / `任意木板 ×16`）
- 【fix】清理代码走查缺陷（2026-12-01）：移除两端 `MouseHandlerMixin` 每次滚轮事件无条件输出的 INFO 日志（每次新建 logger）；清理过期注释、`JeiTodoListPlugin` 冗余字段、`TodoDelivery` 重复常量、`forge/build.gradle.kts` 未使用导入；数量文案与语义一项按用户决定暂不处理，留在 `计划中`
- 【chore】工程项（2026-12-01）：补 `.gitattributes` / `.editorconfig`；`gradle.properties` 去掉写死的本机 JDK 路径，`build-local-17.bat` 改为 `JAVA_21_HOME` / `JAVA_17_HOME` 环境变量优先 + 本地回退探测
- 【test】任务 JSON 构建逻辑离线单测（2026-12-01）：纯逻辑抽到 `generate/RecipeImportDocumentBuilder`（与 MC / JEI 运行时解耦），`RecipeImportDocumentBuilderTestMain` 7/7 PASS 并挂入 `:common:check`，覆盖空产出、同物品合并、tag / NBT 判定、多候选说明、饱和算术、500 条上限
- 【fix】Forge 产物未声明 MixinConfigs（2026-12-01 实机发现并修复）：Forge 下滚轮与数字键调整不生效，原因是 `MANIFEST.MF` 缺 `MixinConfigs` 导致两个 mixin 根本不加载；`forge/build.gradle.kts` 增加 `loom { forge { mixinConfig("jei_todolist.mixins.json") } }` 后复验 PASS
- 【test】P0 收尾实机验证（2026-12-01，报告 `smoke-reports/20261201-addon-p0-verify/`）：Fabric / Forge 无主模组（按钮可用、文件 + 剪贴板兜底、`NoClassDefFoundError=0`）、Fabric 非作弊单人（`allowCommands=0`）、Fabric 专用服（`OP_ONLY` + 非 OP 账号，跨 TCP 导入包）均 PASS；Forge 专用服因 Forge 握手需经服务器列表 ping、本机直启环境下未跑通，记为未覆盖
- 【feat】MVP 实机闭环（2026-11-28）：JEI 配方界面出现成书图标按钮，点击产出导入 JSON v1，`/todo import` 落库后 HUD 显示任务树、物品图标与进度；首验即通过（主仓库文档 §6）
- 【fix】第二轮四项反馈（2026-11-28）：tooltip 中文化、聊天刷屏改系统 Toast、固定单文件 + 剪贴板命令、tag 多候选材料加说明；附带修复按钮双回调（§7）
- 【feat】第三轮直通导入通道（2026-11-28）：单人 / 局域网主机且主模组在场时直发导入命令，一键落库，剪贴板降为兜底（§8）
- 【fix】第四轮触发时机与去重提示（2026-11-28）：只响应释放路径，替换 250ms 时间窗去抖；直通模式不再弹 Toast（§9）
- 【feat】数量调整交互定稿（2026-11-29）：单按钮 + 悬停提示框，滚轮 / 上下方向键 / 数字键调整，经原版 `MouseHandler` / `KeyboardHandler` mixin 实现；滚轮、数字键与大数量全链路 PASS，方向键经手工确认（§10 的两键档位方案为中间态，已被 §11 取代）
- 【feat】接入主模组导入网络包（2026-11-29 完成并实机 PASS）：新增 `MainModSupport` / `MainModImportBridge` / `ImportOutcome` 桥接层，导入包为主通道、文件 + 命令为兜底；回执按结果码映射 Toast。实机：箱子配方一键生成 → 服务端落库 2 条（父 1 / 子 1）→ 回执 `success=true code=ok`，证据见 `E:\AI\Todolist-versions\dev\smoke-reports\20261129-addon-import\`
- 【feat】配方变体触发目标（2026-11-29 完成并实机 PASS）：tag 槽位经 `getTagKey()` 生成 `#namespace:path`，带 NBT 的物品按配方变体生成 `id{nbt}`；标题 markup 同步。实机 H2 断言：`#minecraft:planks`、`minecraft:potion{Potion:"minecraft:healing"}` / `{Potion:"minecraft:awkward"}` 均按预期落库
- 【chore】拆分为 common / fabric / forge 三模块（2026-11-30 完成）：common 承载核心与平台抽象，fabric / forge 各自承载元数据、入口、mixin 与 refmap；构建改用 architectury-loom 1.17.491，两加载器产物均构建通过
- 【feat】Forge 模块实机 PASS（2026-11-30）：Forge 47.2.0 + JEI Forge 15.75.0.244 实例中按钮出现并可点击，导入包跨端发送 → 落库 2 条 → 回执 `success=true code=ok`。过程中修复 Forge 侧按钮 active 被重置导致点击不派发的问题（`RecipeTodoButtonController` 在 tick 与悬浮时恢复 active）
- 【chore】独立仓库建立（2026-11-29）：GitHub `spacehouse/jei-for-todoList`，首个提交 `ee3c4cf`
- 【docs】建立 `TODO.md`、`docs/` 与 `ROADMAP.md`（2026-11-29）：五分区待办、按状态分类的 docs 目录与索引、附属现行设计文档、路线与版本矩阵
- 【依赖】主模组侧能力就绪（2026-11-29，1.20.1 主线）：导入网络包（`c94ec42`）、团队项目任务导入 v2（`756865a`）、标签 / NBT 变体触发器（`074d567`）均已完成并实机 PASS；三项都标注「待同步」，其他版本分支尚未同步，附属接入排在 `计划中` 本轮

## 已废弃

验证证伪、实现回退或被取代的条目在此归档，只保留一行结论与文档链接，防止同类方案重复立项。

- 【feat】内存直调通道——2026-11-29 决定改走主模组的导入网络包：直调要求主模组与附属在同一进程，覆盖不了专用服与局域网客机，还需要主模组的 API jar 出现在全部版本 × 加载器组合里；见 `docs/in-progress/feat-jei-addon.md` §2、§9
- 【feat】EMI 适配——2026-11-29 决定不在本附属实现

实现过程中被证伪或取代的技术路线（fabric-screen-api 滚动事件、actionbar 反馈、时间窗去抖、多键档位方案、Shift / Ctrl 修饰键分支等）统一记录在 `docs/in-progress/feat-jei-addon.md` §9，避免重复尝试。

## 维护约定

- 新需求默认先进入 `计划中`
- 开始实际实现后移动到 `进行中`
- 完成开发并通过实机验证后移入 `已完成`；引入多版本分支后，改为先移 `待同步`、其他分支同步完成再移 `已完成`
- 实机验证证伪、实现回退或被新方案取代的条目移入 `已废弃`，只保留一行结论与文档链接，不留排期项
- 需要主模组配合的能力（如导入网络包、tag 级收集触发器）不在本仓库立项：在相关条目注明依赖，由主仓库 `TODO.md` 立项，落地后回填本文
- 如果后续需要拆分优先级，可在条目前追加 `P0 / P1 / P2`

### 需求准入三问（进入 `计划中` 前必答，沿用主仓库 2026-10-25 起的规则）

1. **用户故事**：谁在什么场景下需要它？能写清楚才算想清楚——自造需求是主项目已付出过实机验证代价的风险（Phase Z 教训，见主仓库 `docs/deprecated/feat-trigger-credit-allocation.md` §0）。
2. **验证方案**：实机怎么验、验收标准是什么？先定标准再动手，避免"实现完才发现证伪"。
3. **投入上限**：最多投入多少时间 / token？超出即冻结，止损优先。附属类需求按附属项目独立核算；本附属 MVP 的评审记录见主仓库 `docs/in-progress/feat-jei-addon.md` §0。

补充规则：

- **experimental 转正条件**：拿到社区反馈（Issue / 评论 / 实际使用报告）后方可转正——移入对应正式分区并去掉 experimental 标注；长期无反馈的实验性功能到期冻结或移除。本附属目前没有社区反馈来源（立项评审 §0.1），按 experimental 口径对待。
- 评审模板沿用主仓库 `docs/planned/requirement-review-template.md`，本仓库暂不另存副本。
- 实机验证环境与驱动脚本见主仓库 `docs/in-progress/feat-jei-addon.md` §6；专用服流程与驱动注意事项见 `smoke-reports/20261201-addon-p0-verify/README.md`
