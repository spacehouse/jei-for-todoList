# 路线与版本矩阵

> 本轮只做 Stable 1.20.1，Fabric 与 Forge 在同一分支实现，两者都是发布条件。其他 MC 版本与 NeoForge 暂不排期，等主模组把新能力同步到对应版本后再评估。
> 条目状态以 `TODO.md` 为准；分层口径与主仓库 `todoList/ROADMAP.md` 的 Stable / Progressive / Deferred 一致。
> 数据核对时点：2026-11-29。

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

## 3. 本轮矩阵

| 层级 | MC 版本 | 加载器 | 状态 |
|---|---|---|---|
| Stable | 1.20.1 | Fabric | 本轮交付（首个发布版本 1.0.0） |
| Stable | 1.20.1 | Forge | 本轮交付，2026-11-30 实机 PASS |

不做的部分：EMI；1.20.2–1.20.6；1.21.x；26.x；NeoForge。原因见附录 A。

## 4. 分支策略

- 当前 `main` 改名为 `1.20.1`，与主模组同名；本轮单分支维护，Fabric 与 Forge 同分支。
- 其他版本等主模组同步完成后，再按同名分支另起，不与本轮混排。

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

## 附录 A：版本覆盖背景资料（本轮不排期）

保留 2026-11-29 的核对结果，供日后恢复多版本规划时参考。

- **JEI 按钮 API 的覆盖线**：1.20.1（15.38.0+）、1.21 / 1.21.1（19.27.0+）、1.21.11（27.3.0+）、26.1.x / 26.2 / 26.3（首发即有，推断）。
- **JEI 已停更、无按钮 API 的线**：1.20.2–1.20.6、1.21.2–1.21.10。
- **Forge**：JEI 只在 1.20.1、1.21 / 1.21.1 提供；主模组的 Forge 覆盖也只在这两线。
- **主模组覆盖面**：22 个 MC 版本、44 个「版本 × 加载器」组合（Fabric 22、Forge 6、NeoForge 16）。
- **JEI API 一致性**：附属用到的 8 个方法在 6 条活跃线上签名一致（签名比对，非编译验证）。
- **原版键盘入口**：1.20.1 / 1.21.1 为 `keyPress(long,int,int,int,int)`；1.21.11 起为 `keyPress(long,int,KeyEvent)`。滚轮入口 `MouseHandler.onScroll(long,double,double)` 各线一致。
- **恢复多版本的前置条件**：主模组把导入包、团队导入 v2、标签 / NBT 触发器同步到目标版本分支。
