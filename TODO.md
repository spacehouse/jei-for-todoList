# 项目待办总览

本文用于记录 jei-for-todolist（todoList 主模组的 JEI 附属）的整体改动状态，按 `进行中`、`待同步`、`计划中`、`已完成`、`已废弃` 五类维护，分区口径与主仓库 `todoList/TODO.md` 一致。附属自身的待办以本文为准；需要主模组配合的能力只在条目里注明依赖，由主仓库 TODO 立项，本文不重复列。路线、版本矩阵与验收口径见 `ROADMAP.md`。

更新日期：`2026-12-19`

## 进行中

- 【feat】JEI 配方界面「生成待办列表任务」MVP（2026-11-28 立项，MC 1.20.1 / Fabric + Forge / Java 17，modid `jei_todolist`，首个发布版本 1.0.0，尚未发布）：单按钮 + 悬停提示框调整数量（滚轮 / 上下方向键 / 数字键）+ 点击生成任务导入 JSON v1（目标 + 直接材料，全部 ITEM_COLLECT）；投递以主模组导入网络包为主通道，文件 + 命令 / 剪贴板为兜底。六轮实机验证后交互定稿，现行设计见 `docs/in-progress/feat-jei-addon.md`，逐轮过程见主仓库 `docs/in-progress/feat-jei-addon.md` §6~§11。本轮收尾（P0/P1 见 `ROADMAP.md` §5）：① 立项验收项「主模组不在场时按钮仍可用」2026-12-01 已定向验证 PASS（Fabric + Forge，证据 `smoke-reports/20261201-addon-p0-verify/`）；② JEI 只验证过 15.75.0.243（Fabric）/ 15.75.0.244（Forge），声明下限为 15.38.0；③ 非 OP 单人与 Fabric 专用服 2026-12-01 PASS，Forge 专用服因测试驱动方式受限未覆盖（详见实机报告），局域网客机待补
- 【feat】多版本分支同步（2026-12-19 启动）：主模组导入网络包 / 团队导入 v2 / tag+NBT 触发器已于 2026-12-14 完成其余八分支同步、2026-12-15 全量在线构建补验 PASS，附属按 `ROADMAP.md` §3 矩阵跟进。按 JEI 按钮 API 覆盖面同步五条同名分支：`1.21.1`（Fabric + Forge + NeoForge，JEI 19.76.1.484）、`1.21.9-1.21.11`（仅 1.21.11，JEI 27.55.0.122）、`26.1.x`（JEI 29.54.0.123）、`26.2`（JEI 30.48.0.244）、`26.3`（JEI 31.25.0.136）；`1.20.x` 与 `1.21.x` 分支 JEI 停更无按钮 API 不做，主模组 `26.x` 分支暂为 `1.21.9-1.21.11` 无差异镜像暂缓。本轮验证口径对齐主模组八分支同步轮＝构建验证（`:common:check` + 各加载器 `build`）。实机（2026-12-26，核心冒烟 11 轮，证据 `smoke-reports/20261226-addon-multiline-verify/`）：`1.21.1` 分支 2026-12-19 构建验证全绿（`:common:check` 自测 7/7，Fabric / Forge / NeoForge build PASS，新增 neoforge 模块）；`1.21.9-1.21.11` 分支（仅 1.21.11 档，Fabric + NeoForge）2026-12-19 构建验证全绿——`Identifier` 改名、键盘 mixin 换 `keyPress(long,int,KeyEvent)` 签名、Toast 访问器改 `getToastManager`、移除 forge 模块；`26.1.x` 分支（26.1 / 26.1.1 / 26.1.2 三档全构建，Fabric + NeoForge，Java 25）2026-12-19 构建验证全绿——MC 26.x 起去混淆改用 loom-no-remap（无 mappings / refmap），三档元数据占位符展开与 build-local-26x.bat 矩阵驱动；`26.2` 分支（Fabric + NeoForge）2026-12-19 构建验证全绿——Toast 静态工厂改收 ToastManager（`multiline(Minecraft,…)` 移除，经 `Minecraft.gui` 字段取 manager）；`26.3` 分支（Fabric + NeoForge，SDL 输入世代）2026-12-19 构建验证全绿——GLFW 从 MC 移除，输入常量改 InputConstants（SDL 扫描码域）、键盘 mixin 取 `KeyEvent.shortcutKey()`、组件补丁遍历改 `split().added()` + `TypedDataComponent.encodeValue`。五条分支构建验证全部完成 26.3：Fabric PASS、NeoForge PASS（SDL 输入世代：shortcutKey 域数字键、滚轮、点击全链路实机生效）；过程发现并修复：1.21.1 线 JEI 下限低于 getTagKey 引入版本（点击即崩，已提限）、Fabric Loader 不认 Maven 区间写法与四段 JEI 版本的比较（三分支改 >= 写法）。

## 待同步

> (暂无)

> 多版本分支按同名分支另起（自 `1.20.1` 切出）；各分支功能条目先留在「进行中」，全部分支同步完成并实机验证后统一移入「已完成」。

## 计划中

> 新需求进入本区前需先通过「需求准入三问」（见文末维护约定）。

### 本轮（Stable 1.20.1）

- 【fix】数量文案与语义不一致（P1，2026-12-01 用户决定暂不处理）：提示写「目标数量 N」，N 实为配方执行次数，单次产出大于 1 时结果与文案不符，需定改文案还是改语义
- 【chore】发布准备（P2，暂缓）：2026-12-05 用户决定暂不发布，本项保持未启动，以下为恢复时的既定方案——首个发布版本 1.0.0；主模组最低支持版本 1.4.4；参照主模组走 CurseForge + Modrinth，`v*` tag 触发 GitHub Actions；发布命名按主模组格式 `<name>-v<ver>-mc<mc>-<loader>`；暂不随主模组同批上架，独立发布

### 后续

- 【feat】团队作用域：主模组导入格式 v2 已支持团队导入（`scope: "team"` + 项目选择器，协议不变），附属需要项目选择 UI 与项目角色权限提示
- 【feat】深层材料展开：借 JEI 完整配方索引按输出反查递归，复用主模组语义规则表 + 简化确认界面
- 【feat】与已有收集任务去重：需主模组侧先定语义（主模组材料反推 §10 遗留问题 1）
- 【feat】其他 MC 版本与 NeoForge 适配：2026-12-19 起按 JEI 覆盖面推进五条分支，转入「进行中」（见该条目）；主模组 `26.x` 分支独立成线后再评估跟进

## 已完成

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

- 【feat】内存直调通道——2026-11-29 决定改走主模组的导入网络包：直调要求主模组与附属在同一进程，覆盖不了专用服与局域网客机，还需要主模组的 API jar 出现在全部版本 × 加载器组合里；见 `ROADMAP.md` §0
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
