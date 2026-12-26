# 路线与版本矩阵

> 1.20.1 主线已收尾（见 §3 / §5）；2026-12-19 起按 §3 多分支矩阵推进其他版本同步（前置条件：主模组 2026-12-14 完成导入类能力八分支同步、2026-12-15 全量在线构建补验 PASS）。
> 条目状态以 `TODO.md` 为准；分层口径与主仓库 `todoList/ROADMAP.md` 的 Stable / Progressive / Deferred 一致。
> 数据核对时点：2026-11-29（初版）；2026-12-19（多分支矩阵实证更新）。

## 0. 决策记录

| # | 决策项 | 结论 |
|---|---|---|
| 1 | 本轮范围 | 只完善 Stable 1.20.1；其他版本、NeoForge 暂不排期 |
| 2 | EMI | 不在本附属实现，已从范围中移除 |
| 3 | 分支 | 当前 `main` 改名为 `1.20.1`，与主模组同名；Fabric 与 Forge 在同一分支实现 |
| 4 | 投递通道 | 接入主模组导入网络包；文件 + 命令保留为兜底 |
| 5 | 触发器目标 | 按 JEI 配方生成：tag 输入写 `#tag`，槽位物品带 NBT 就写 `id{nbt}`，不筛选 NBT 键 |
| 6 | 数量调整 | 不做固定数量回退版本 |
| 7 | Forge | 本轮发布条件，与 Fabric 同批交付；2026-11-30 三模块拆分完成并实机 PASS |
| 8 | 发布渠道 | 参照主模组：CurseForge + Modrinth，`v*` tag 触发 GitHub Actions |
| 9 | 主模组依赖 | 直接用本地已编译 jar 做编译与实机测试，不做版本号门控，改能力探测 |
| 10 | 版本与支持范围 | 附属首个发布版本 1.0.0；主模组最低支持版本 1.4.4；暂不随主模组同批上架 |
| 11 | 发布时机 | 2026-12-05 决定暂不发布；发布准备保持未启动，方案见 §5 P2 |
| 12 | 多分支同步（2026-12-19） | 主模组导入类能力八分支同步完成后，按 JEI 按钮 API 覆盖面同步五条同名分支（`1.21.1`、`1.21.9-1.21.11` 仅 1.21.11、`26.1.x`、`26.2`、`26.3`），均自 `1.20.1` 切出；`1.20.x`、`1.21.x` 因 JEI 停更无按钮 API 不做，主模组 `26.x` 分支暂为镜像暂缓；本轮口径＝构建验证，实机按线另行排期 |

## 1. 主模组侧现状（2026-11-29 核对，1.20.1 分支）

| 能力 | 代码 / 文档 | 对附属的意义 |
|---|---|---|
| 导入网络包 | `common/.../network/TaskImportPackets.java`、`common/.../client/ClientImportSupport.java`，文档 `docs/in-progress/feat-task-import-network-packet.md` | 改为调用 `ClientImportSupport.requestImport(json, selector)` |
| 团队项目任务导入（格式 v2） | 提交 `756865a`，文档 `docs/in-progress/feat-team-task-import.md` | 团队作用域可做，导入协议不变 |
| 标签 / NBT 变体触发器 | 提交 `074d567`，`TriggerTarget` 支持 `#tag` 与 `id{nbt}`，文档 `docs/in-progress/feat-trigger-target-tag-and-variant.md` | 可生成 tag 级与变体级收集目标 |
| 导入命令与文件通道 | 既有 `/todo import` | 保留为兜底 |

三项新能力都标注「待同步」：只在主模组 1.20.1 主线有，其他版本分支尚未同步。这直接决定了本轮只做 1.20.1。

### 1.1 导入包协议要点

- 通道：`todolist:import_tasks`（单包）、`todolist:import_tasks_chunked`（分块）、`todolist:import_tasks_result`（回执）。
- 客户端 API：`ClientImportSupport.isAvailable()` / `requestImport(json, projectSelector)` / `addReceiptListener(listener)`。
- 上限：JSON 5 MiB、单批 500 条；编码后超过 28000 字节自动分块（最多 256 片）。
- 权限：不检查命令权限，与现有 GUI 网络包一致；服务端仍校验项目归属（个人项目须无主或本人所有）。
- 回执：只带结果码与计数（`ok`、`validation_failed`、`project_not_found`、`project_not_personal`、`project_not_allowed`、`storage_failed` 等），文案由附属自行映射。

### 1.2 Forge 侧的关键约束

主模组的 Forge 网络是自有 `SimpleChannel`（`todolist:bridge`，包内再用内层 channelId 分发），第三方模组无法直接向其发送。因此 **Forge 上只能调用主模组的 `ClientImportSupport`**。Fabric 虽然可以直接发原生 payload，但为保持一条代码路径，也统一调用该 API。

### 1.3 用本地已编译 jar 测试（已确认可用）

主模组本地构建已包含导入包，无需等正式发布即可开发和实机验证：

| 用途 | 产物 |
|---|---|
| 编译期（公共 API） | `common/build/devlibs/todolist-common-1.4.3-dev.jar`（named 映射，适合编译） |
| Fabric 运行期 | `fabric/build/devlibs/todolist-fabric-1.20.1-1.4.3-dev.jar` 或 `build/libs/` 的生产 jar |
| Forge 运行期 | `forge/build/devlibs/todolist-forge-1.20.1-1.4.3-dev.jar` 或 `build/libs/` 的生产 jar |

- 2026-11-29 22:36 构建的三个 dev jar 均含 `ClientImportSupport`、`TaskImportPackets` 与 `TriggerTarget`，可直接用于本轮开发。
- 用法：附属用 `modCompileOnly(files(...))` 指向主模组 devlibs；`runClient` / 实机实例用生产 jar 或 dev jar 放入 mods。
- **能力探测替代版本门控**：本地 jar 的版本号仍是 1.4.3（能力在 `[Unreleased]` 之后），按版本号判断不可靠。改为运行时探测——能加载 `ClientImportSupport` 且 `isAvailable()` 为真才走包通道，否则回退命令通道。
- 正式发布时对外声明：主模组最低支持版本 **1.4.4**（主模组下一个版本号，导入包将随该版本发布）。运行时仍用能力探测，避免开发期本地 jar 版本号滞后导致误判。

## 2. 代码分层与模块

本轮在 `1.20.1` 单分支内按主模组方式拆模块：

```text
jei-for-todolist/
├── common/   核心层 + 输入层 + 主模组桥接层
├── fabric/   Fabric 元数据与入口
└── forge/    Forge 元数据与入口
```

| 层 | 内容 | 位置 |
|---|---|---|
| 核心层 | 插件注册、按钮工厂与控制器、数量状态、JSON 构建 | `common` |
| 主模组桥接层 | 导入包调用、回执监听、能力探测、兜底切换 | `common`，隔离在独立类里 |
| 输入层 | 滚轮 / 键盘 mixin | `common`（1.20.1 单一实现） |
| 加载器层 | mod 元数据、mixin 注册、依赖声明 | `fabric` / `forge` |

- 主模组依赖用 `modCompileOnly`，运行期可选；调用隔离在独立桥接类里，仅在能力探测通过时加载，避免主模组缺席时 `NoClassDefFoundError`。
- 只依赖主模组的公共类（`ClientImportSupport`、`TaskImportPackets.Receipt`），不依赖其内部实现。

## 3. 版本矩阵

### 3.1 Stable 1.20.1（已交付）

| 层级 | MC 版本 | 加载器 | 状态 |
|---|---|---|---|
| Stable | 1.20.1 | Fabric | 已交付（首个发布版本 1.0.0，尚未发布） |
| Stable | 1.20.1 | Forge | 已交付，2026-11-30 实机 PASS |

### 3.2 多分支同步矩阵（2026-12-19 启动，构建验证口径）

均自 `1.20.1` HEAD 按同名分支另起；加载器组合对齐主模组同分支；JEI 版本为 Modrinth / blamejared maven 2026-12-19 核实的最新版。

| 分支 | MC | 加载器 | JEI 版本（构件 `jei-<mc>-{common-api,<loader>}`） | Java | Gradle / architectury-loom | 状态 |
|---|---|---|---|---|---|---|
| 分支 | MC | 加载器 | JEI 版本（构件 `jei-<mc>-{common-api,<loader>}`） | Java | Gradle / architectury-loom | 状态 |
|---|---|---|---|---|---|---|
| `1.21.1` | 1.21.1 | Fabric + Forge + NeoForge | 19.76.1.484（下限 19.52.0，2026-12-26 提限至 getTagKey 引入版本） | 21 | 8.11.1 / 1.13.467 | 构建验证全绿（2026-12-19）+ 实机核心冒烟 PASS 三平台（2026-12-26，NeoForge 于实例升 21.1.268 后补跑） |
| `1.21.9-1.21.11` | 仅 1.21.11 | Fabric + NeoForge | 27.55.0.122（下限 27.3.0） | 21 | 9.5.0 / 1.17.491 | 构建验证全绿（2026-12-19）+ 实机核心冒烟 PASS 双平台（2026-12-26） |
| `26.1.x` | 仅 26.1.2 | Fabric + NeoForge | 29.54.0.123 | 25 | 9.5.0 / 1.17.491 | 构建验证全绿（2026-12-19）+ 实机核心冒烟 PASS 26.1.2 双平台（2026-12-26）；26.1/26.1.1 档已收敛——JEI 依赖栈断在 mezz_config（全版本精确锁 26.1.2、无 26.1/26.1.1 构件），这两个版本上 JEI 与附属实际不可运行 |
| `26.2` | 26.2 | Fabric + NeoForge | 30.48.0.244 | 25 | 9.5.0 / 1.17.491 | 构建验证全绿（2026-12-19）+ 实机核心冒烟 PASS 双平台（2026-12-26） |
| `26.3` | 26.3 | Fabric + NeoForge | 31.25.0.136 | 25 | 9.5.0 / 1.17.491 | 构建验证全绿（2026-12-19）+ 实机核心冒烟 PASS 双平台，SDL 输入世代（2026-12-26） |
| `26.4.x` | 26.4 / 26.4.1 双档 | Fabric + NeoForge | 32.5.0.18 | 25 | 9.5.0 / 1.17.495 | 构建验证全绿双档 + 实机核心冒烟 PASS 四轮（2026-12-26） |
不做并记录原因：`1.20.x`（MC 1.20.2–1.20.6）与 `1.21.x`（MC 1.21.2–1.21.10）——JEI 在这两段停更、无 `addRecipeButtonFactory` 通道，核心功能无法实现；主模组 `26.x` 分支——其代码树目前与 `1.21.9-1.21.11` 无差异镜像、尚非独立 MC 线，待其独立后再评估；EMI 依旧全程不做。`1.21.9-1.21.11` 分支内 JEI 仅覆盖 1.21.11（1.21.9 / 1.21.10 JEI 冻结），故附属在该分支只支持 1.21.11。

## 4. 分支策略

- `1.20.1` 与主模组同名维护，Fabric 与 Forge 同分支；多版本分支按同名另起、不与已交付线混排。
- 每条分支完成开发并通过构建验证后按分支提交；条目在 `TODO.md` 留「进行中」，全部落地并实机验证后统一移入「已完成」（见 `TODO.md` 维护约定）。

## 5. 路线

### P0 接入导入包（Fabric + Forge）

> 状态：Fabric 2026-11-29 实机 PASS、Forge 2026-11-30 实机 PASS（单机：导入包跨端发送、落库与回执）；2026-12-01 补验 Fabric 非作弊单人（非 OP）与 Fabric 专用服（`OP_ONLY` + 非 OP 账号）PASS；Forge 专用服与局域网客机未覆盖（Forge 专用服卡在 Forge 握手需经服务器列表 ping，本机直启环境未跑通，详见 `smoke-reports/20261201-addon-p0-verify/README.md`）。

1. 新增主模组桥接层，用 `ClientImportSupport.requestImport` 替换命令直发作为主通道。
2. 回执按结果码分类：成功静默（不弹 Toast，HUD 即时刷新即反馈；2026-12-05 按第四轮交互定稿去掉成功 Toast），失败映射为 Toast 文案（项目不存在 / 无权限 / 存储失败 / 校验失败等）。
3. 兜底：能力探测失败（主模组缺席或版本不含导入包）→ 走现有文件 + 命令 / 剪贴板通道。
4. 实机：非作弊单人（非 OP）、专用服、局域网客机各一轮。

### P0 配方变体目标（tag + NBT）

> 状态：2026-11-29 实机 PASS（H2 断言 `#minecraft:planks` 与 `minecraft:potion{Potion:"minecraft:healing"}` 等目标落库）。

1. 用 `IRecipeSlotView#getTagKey()` 判定 tag 输入，生成 `#namespace:path` 目标；标题用 `[item:#namespace:path]`。
2. 槽位物品带 NBT 时，按配方给出的物品栈生成 `id{nbt}` 目标（不筛选键）；标题用 `[item:id{nbt}]`。
3. 去掉「存在多种可选物品」的说明文案；取不到 tag key 且无 NBT 时保持裸 ID。
4. 实机：箱子（tag）与药水 / 附魔书（NBT 变体）各一轮。

### P0 Forge 模块（发布条件）

> 状态：已完成（2026-11-30 实机 PASS；2026-12-01 补修 Forge 产物未声明 `MixinConfigs` 导致滚轮 / 按键 mixin 不加载的缺陷并复验 PASS）。

1. 按主模组方式拆 `common` / `fabric` / `forge`，补 Forge 元数据、入口与 mixin 注册。
2. 验证 Forge 下调用 `ClientImportSupport`（含主模组对未发布本地服的放行逻辑）与类加载隔离。
3. 实机：Forge 实例的配方按钮、数量调整与导入全通。

### P1 清理与工程项

滚轮日志刷屏、过期注释 / 冗余字段、`.gitattributes` / `.editorconfig`、构建路径写死已于 2026-12-01 完成；数量文案与语义按用户决定暂不处理，留在 `TODO.md` 计划中。

### P2 离线单测

任务 JSON 构建纯逻辑已抽到 `RecipeImportDocumentBuilder` 并补离线自测（2026-12-01，7/7 PASS，挂入 `:common:check`）。

### P0 多分支同步（2026-12-19 启动）

> 状态：进行中。矩阵与口径见 §3.2；每线适配点见 `docs/in-progress/feat-jei-addon.md` 多版本移植章节。

1. 每条分支：前置核对主模组同分支构建参数 → 建分支 → 构建体系换线 → 代码适配（变体组件语法、`Identifier`、键盘 mixin 签名、Toast API、neoforge 模块）→ `:common:check` + 全部加载器 `build` → 文档与提交。
2. 26.x 三线按钮 API 已于 2026-12-19 javap 实证（附录 A），无需再预检。
3. 实机验证按线另行排期（实例已具备：1.21.1 三平台，其余线双平台）。

### P2 发布准备

> 状态：暂缓——2026-12-05 用户决定暂不发布，发布准备未启动。以下为恢复时的既定方案。

参照主模组：CurseForge + Modrinth，`v*` tag 触发 GitHub Actions；发布命名 `<name>-v<ver>-mc<mc>-<loader>`；首个发布版本 **1.0.0**，主模组最低支持版本 **1.4.4**；暂不随主模组同批上架，独立发布。

## 6. 验收口径

| 场景 | 验收 |
|---|---|
| 非作弊单人（非 OP） | 点按钮 → 任务落库 → HUD 出现任务树，无命令错误。2026-12-01 Fabric PASS（`allowCommands=0`） |
| 专用服连接 | 同上。2026-12-01 Fabric PASS（`OP_ONLY` + 非 OP 账号，跨 TCP 导入包落库 + 回执）；Forge 专用服未覆盖（握手需经服务器列表 ping，驱动受限） |
| 局域网客机 | 未覆盖 |
| tag 配方（如箱子） | 生成 `#minecraft:planks` 目标，任意木板均推进进度 |
| NBT 变体配方（如药水） | 生成 `id{nbt}` 目标，仅该变体推进进度 |
| 大清单（编码后 > 28000 字节） | 走分块通道成功导入。未覆盖 |
| 主模组缺席 / 旧版 | 回退文件 + 命令或剪贴板，不崩溃。2026-12-01 Fabric + Forge PASS（`NoClassDefFoundError=0`，文件 + 剪贴板兜底） |
| Forge 实例 | 2026-11-30 PASS：按钮、点击生成、导入包回执成功；2026-12-01 补验滚轮 / 数字键调整（修复 `MixinConfigs` 缺失后 PASS） |

## 7. 依赖与风险

| # | 项 | 影响 | 对策 |
|---|---|---|---|
| 1 | 主模组能力探测 | 本地 jar 版本号仍为 1.4.3，按版本号门控会误判 | 对外声明最低 1.4.4；运行时用类加载 / `isAvailable()` 探测，失败回退命令通道 |
| 2 | Forge 桥接类的类加载隔离 | 只装附属不装主模组时可能崩 | 2026-12-01 实机 PASS（Forge 无主模组 `NoClassDefFoundError=0`） |
| 3 | Forge 侧按钮 active 被重置 | 提示框正常但点击不派发 | 已在控制器 tick 与悬浮时恢复 active（2026-11-30 实机 PASS） |
| 4 | JEI Forge 15.75.0.244 与 Forge 47.2.0 | JEI 自身在 tooltip 路径报 `NoSuchMethodError`（非致命，捕获后继续） | 属 JEI 与 Forge 版本的兼容问题；升级 Forge 或换 JEI 版本可消除 |
| 5 | Forge 专用服联机 | Forge 握手要求两端网络渠道一致（JEI 的硬依赖 `mezz_config` 注册了渠道），且客户端须经服务器列表 ping 才走 modded 握手；服务端须同装 JEI + `mezz_config` | 属主模组侧验证范围；待用 PCL 正常启动 + 服务器列表连接补验 |
| 3 | tag 目标 | 部分模组配方未声明 tag，`getTagKey` 为空 | 回退裸 ID（或所见变体） |
| 4 | NBT 变体 | 按配方物品栈整段写入 NBT，含 Damage 等字段会锁死变体 | 按决策执行；若实机发现误锁，再评估是否排除特定键 |
| 5 | 双加载器同分支 | 构建与实机成本翻倍 | 与主模组共用构建脚本与实例矩阵 |
| 6 | 团队导入 v2 需要项目角色权限 | 附属做团队作用域需要项目选择 UI 与错误提示 | 本轮不排期 |
| 7 | 主模组其他版本分支尚未同步新能力 | 附属不能跨版本 | 本轮只做 1.20.1 |

## 8. 待定项

1. 附属整体是否标注 experimental（按 `TODO.md` 维护约定默认 experimental，发布前确认）。
2. 图标与 README 的发布内容。
3. 主模组 1.4.4 实际发布后复核支持范围声明（若导入包未随 1.4.4 发布，需顺延）。

## 附录 A：版本覆盖背景资料

### A.1 2026-11-29 初版核对（1.20.1 单分支时期）

- **JEI 按钮 API 的覆盖线**：1.20.1（15.38.0+）、1.21 / 1.21.1（19.27.0+）、1.21.11（27.3.0+）、26.1.x / 26.2 / 26.3（首发即有，当时为发布日期推断）。
- **JEI 已停更、无按钮 API 的线**：1.20.2–1.20.6、1.21.2–1.21.10。
- **Forge**：JEI 只在 1.20.1、1.21 / 1.21.1 提供；主模组的 Forge 覆盖也只在这两线。
- **主模组覆盖面**：22 个 MC 版本、44 个「版本 × 加载器」组合（Fabric 22、Forge 6、NeoForge 16）。
- **原版键盘入口**：1.20.1 / 1.21.1 为 `keyPress(long,int,int,int,int)`；1.21.11 起为 `keyPress(long,int,KeyEvent)`。滚轮入口 `MouseHandler.onScroll(long,double,double)` 各线一致。
- ~~恢复多版本的前置条件~~：主模组已把导入包、团队导入 v2、标签 / NBT 触发器同步到目标版本分支（2026-12-14，2026-12-15 全量在线构建补验 PASS）。

### A.2 2026-12-19 多分支实证更新

- **主模组导入 API 全分支字节级一致**（GitHub blob SHA 核验）：`ClientImportSupport` / `TaskImportPackets.Receipt`（7 字段 record）/ 11 个结果码 / 分块阈值 28000×256 / `TaskImporter` 上限与 H2 schema v4（`trigger_target VARCHAR(2048)`）在 1.20.1~26.x 各分支同 blob——附属桥接层与纯逻辑构建器语法之外零适配，编译期可沿用 1.20.1 dev jar。
- **触发器变体语法是唯一实质移植点**：`id{nbt}` 在 1.21.1+ 全线被主模组 `TriggerTarget.parse` 判非法；改为 `id[组件ID=SNBT,...]`（组件键完整资源 ID、按字典序规范化、空 `[]` 退化为裸 ID），例 `minecraft:potion[minecraft:potion_contents={potion:"minecraft:healing"}]`；`#tag` 不变。附属侧对应 `RecipeTaskJsonBuilder.variantSnapshot`（数据组件补丁整段编码，不筛选键）。
- **JEI 各线最新版与按钮 API 实证**（Modrinth + blamejared maven 2026-12-19；26.x 三线 `-common-api` jar javap 核验 `addRecipeButtonFactory` / `IRecipeButtonControllerFactory#createButtonController` / `getTagKey` / `getItemStacks` / `getDisplayedItemStack` / `setIcon` / `setActive` / `isSimulate` 签名与 1.20.1 一致）：1.21 / 1.21.1 → 19.76.1.484（Fabric + Forge + NeoForge 三加载器齐发）、1.21.11 → 27.55.0.122（Fabric + NeoForge）、26.1.x → 29.54.0.123、26.2 → 30.48.0.244、26.3 → 31.25.0.136（后四线均 Fabric + NeoForge）。
- **1.21.11 起 `ResourceLocation` 改名 `net.minecraft.resources.Identifier`**（1.21.9 / 1.21.10 仍为 ResourceLocation；附属在该分支只做 1.21.11 档，直接按 Identifier 编写）。
- **NeoForge mixin 声明方式**（证据：NeoForge 21.1.219 自身 jar 的 `META-INF/neoforge.mods.toml` 即用 `[[mixins]]` 声明 `neoforge.mixins.json`，其 FML loader 4.0.42 不读 MANIFEST `MixinConfigs`）：附属 neoforge 模块在 `neoforge.mods.toml` 声明 `[[mixins]]`；`loom.platform=neoforge` 项目属性与 `neoForge` 依赖配置（主模组同款写法）触发 loom 的 NeoForge 平台。
- **构建参数（主模组同分支 gradle.properties / version-matrix.properties 为准）**：1.21.1 → Gradle 8.11.1 + loom 1.13.467 + Forge 52.1.10 + NeoForge 21.1.219 + Fabric API 0.116.9+1.21.1；1.21.9-1.21.11（1.21.11 档）→ Gradle 9.5.0 + loom 1.17.491 + NeoForge 21.11.42 + Fabric API 0.141.6+1.21.11；26.x 三线 → Gradle 9.8.x + loom 1.17.491 + Java 25。
