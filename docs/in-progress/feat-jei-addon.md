# 设计方案（进行中）：JEI 附属模组 jei-for-todolist

> 状态：🚧 进行中（2026-11-28 立项；MVP 交互已定稿并实机验证，首个发布版本 1.0.0 尚未发布）
> 对应 TODO.md 条目：进行中「JEI 配方界面『生成待办列表任务』MVP」
> 与主仓库同名文档的分工：主仓库 `todoList/docs/in-progress/feat-jei-addon.md`
> （[GitHub](https://github.com/spacehouse/todoList/blob/1.20.1/docs/in-progress/feat-jei-addon.md)）记录立项评审（需求准入三问）、方案决策与逐轮实机验证过程，是**过程记录的权威出处**；
> 本文记录代码的**现行设计**（as-built），随代码同步更新。
> 关联：主仓库 `docs/completed/feat-task-import-format.md`（任务导入格式 JSON v1，本附属的落库契约）、
> `docs/completed/feat-material-task-generation.md` §0（材料反推冻结结论；E11 同物品合并、E12 一律收集语义的出处）

## 1. 定位与范围

- 作用：在任意模组的 JEI 配方界面一键生成 todoList 收集任务。跨模组的配方索引由 JEI 提供，补上主模组材料反推只覆盖原版 7 类配方的缺口。
- 目标平台：MC 1.20.1 / Fabric / Java 17；modid `jei_todolist`，包 `com.todolist.jei`，许可证 MIT（随主模组）。
- MVP 范围：单条配方 → 目标物 + 直接材料各一条「收集」任务；仅个人任务；只做 JEI，EMI 不在本附属范围。
- 投入对照（上限见主仓库文档 §0.3）：生产代码 9 个 Java 文件约 750 行，未超「≤ 1,000 行 / ≤ 15 文件」；实机验证共 6 轮（首验 + 五轮反馈迭代），超出立项时「≤ 3 轮」的预算，超出部分均为用户反馈驱动的交互调整。

## 2. 方案决策与落地状态

立项决策（2026-11-28 用户拍板）摘自主仓库文档 §1，落地状态核对至 2026-11-29。

| # | 决策项 | 立项结论 | 落地状态 |
|---|---|---|---|
| 1 | 落库通道 | C 双通道：附属唯一产物是任务导入格式 JSON；主模组在场时内存直调导入服务，不在场时落文件走命令 | **已切换，2026-11-29 单机实机 PASS**：主模组导入网络包为主通道，文件 + 命令 + 剪贴板为兜底；原内存直调方案已废弃。实现见 §7.1 |
| 2 | 首选集成 | JEI 先行，EMI 后接 | **改为只做 JEI**：EMI 不在本附属实现（2026-11-29 决定）。JEI 侧已落地 15.38+ 的 `addRecipeButtonFactory` 通道，适用于任意模组的配方界面 |
| 3 | 目标平台 | 1.20.1 / Fabric，Java 17 | 已落地 |
| 4 | 入口形态 | JEI 配方界面加按钮，不影响主模组现有功能 | 已落地：单按钮 + 悬停调整数量；附属与主模组零编译耦合，只靠命令与文件交接 |
| 5 | 团队项目 | v1 不做，等导入格式 v2 的团队作用域 | **前置已具备**：主模组导入格式 v2（`scope: "team"` + 项目选择器）与导入网络包均已就绪，协议不随作用域变化；附属侧需要项目选择 UI 与权限提示，本轮不排期 |

## 3. 源码结构

三个模块：`common`（核心 + 平台抽象 + 主模组桥接）、`fabric`、`forge`（各自承载元数据、入口、mixin 与 refmap）。下表路径相对 `common/src/main/java/com/todolist/jei/`，加载器专属项单独标注。

| 文件 | 职责 |
|---|---|
| `JeiTodoListPlugin` | 插件入口：`@JeiPlugin`；`registerAdvanced` 里创建成书图标、注册按钮工厂、挂接输入事件桥与导入回执监听。Fabric 经 `jei_mod_plugin` entrypoint，Forge 经注解扫描 |
| `button/RecipeTodoButtonFactory` | JEI 每创建一条配方布局回调一次，为该布局生成一个控制器；所有布局共享同一份数量状态 |
| `button/RecipeTodoButtonController` | 按钮行为：图标、悬浮提示（每帧续期悬停）、点击生成；tick 与悬浮时恢复 active（Forge 兼容） |
| `button/RecipeQuantityState` | 布局 → 数量的弱引用表；悬停会话判定；数字输入缓冲 |
| `generate/RecipeTaskJsonBuilder` | JEI / MC 适配入口：从配方布局提取槽位快照，委派给纯逻辑构建器；桥接原版 `I18n` 文案 |
| `generate/RecipeImportDocumentBuilder` | 任务导入文档纯逻辑（与 MC / JEI 运行时解耦，可离线单测）：目标判定、材料合并、饱和算术、JSON 序列化 |
| `bridge/TodoDelivery` | 投递：导入包优先，文件 + 命令 / 剪贴板兜底；成功静默，失败与兜底时 Toast 提示 |
| `bridge/MainModSupport` | 主模组能力探测与调用入口（存在性判断 + 能力探测） |
| `bridge/MainModImportBridge` | 主模组 API 隔离桥：直接引用 `ClientImportSupport`，仅主模组在场时加载 |
| `bridge/ImportOutcome` | 与主模组解耦的回执类型（成功 / 结果码 / 计数） |
| `bridge/ScreenScrollWatcher` | 输入事件桥：判定悬停期的滚轮 / 按键是否消费，并写入数量状态（类名沿用早期只处理滚轮时的命名） |
| `platform/PlatformSupport` | 平台抽象：mod 加载判断与配置目录，由各加载器入口注入实现 |
| `fabric/.../JeiTodoListFabric`（fabric 模块） | Fabric 初始化：注册 `PlatformSupport` 实现；`fabric.mod.json` 的 `main` entrypoint |
| `forge/.../JeiTodoListForge`（forge 模块） | Forge `@Mod` 入口：注册 `PlatformSupport` 实现；元数据见 `META-INF/mods.toml` |
| `mixin/MouseHandlerMixin`（各加载器模块各一份） | 原版 `MouseHandler.onScroll(JDD)V` HEAD 注入，事件被消费时取消原版分发 |
| `mixin/KeyboardHandlerMixin`（各加载器模块各一份） | 原版 `KeyboardHandler.keyPress(JIIII)V` HEAD 注入，事件被消费时取消原版分发 |

## 4. 调用链

```text
JEI 创建配方布局 ──► RecipeTodoButtonFactory ──► RecipeTodoButtonController（每布局一个）

悬停   getTooltips（每帧）──► RecipeQuantityState.touchHover(layout)    续期；新会话则重置数量
滚轮   MouseHandlerMixin.onScroll(HEAD) ──┐
按键   KeyboardHandlerMixin.keyPress(HEAD) ─┴─► ScreenScrollWatcher.tryConsume*
                                                悬停存活 → 调整数量 + 取消原版分发
                                                非悬停   → 放行
点击   onPress（忽略 simulate 路径）
         └─► RecipeTaskJsonBuilder.buildImportJson(layout, N)
               ├─ 无产物 ──► Toast「该配方没有产物物品。」
               └─ 有产物 ──► TodoDelivery.deliverImportJson
                               ├─ 主模组导入包可用 ──► ClientImportSupport.requestImport（主通道）
                               │                         └─ 回执 ──► 成功：静默（HUD 即时刷新即反馈）
                               │                                    失败：系统 Toast（按结果码）
                               └─ 否则 ──► 覆盖写 config/jei_todolist/import.json
                                            ├─ 单人/局域网主机且主模组在场 ──► 直发 /todo import
                                            └─ 否则 ──► 命令写入剪贴板 + 系统 Toast
```

## 5. 交互定稿（2026-11-29 实机验证）

| 操作 | 行为 |
|---|---|
| 悬停按钮 | 提示框两行：「生成待办列表任务」+「目标数量 N（可通过滚轮、上下箭头、数字键进行调整）」；N 只在悬停期有效 |
| 滚轮 | 上滚 +1 / 下滚 −1；悬停期内的滚轮事件一律消费，JEI 配方列表不翻页 |
| ↑ / ↓ | ±1；按下与长按重复均生效，可按住连续调整；调整会清空数字缓冲 |
| 数字键 0–9（主键盘与小键盘） | 仅按下生效，长按不重复；1.5 s 内连输按十进制拼接（"1"、"6" → 16），超时重开；输入 0 时数量取下限 1 |
| 点击 | 仅释放路径触发；按当前 N 生成 |
| 离开超过 300 ms 后重新悬停 | 视为新会话：数量重置为 1，数字缓冲清空 |

- 数量范围 `[1, 99,999,999]`。数字缓冲与配方数量乘法都防 int 溢出：乘法用 long 运算并钳制到 `Integer.MAX_VALUE`。
- 触发时机：JEI 的 `onPress` 有两条回调路径——按下瞬间的模拟路径（`isSimulate()==true`）与释放路径。控制器只处理释放路径，一次物理点击只生成一次。

## 6. 生成规则（导入 JSON v1）

- 取数：OUTPUT 槽位取第一个非空的显示物品作为目标物；INPUT 槽位逐个取显示物品作为直接材料。
- 合并：跨槽位的同物品合并求和（主模组 E11 语义）。
- 任务树：目标任务（`id=target`，根任务）+ 每种材料一条子任务（`id=m0…`，`parentId=target`）；标题为 `收集 [item:<物品ID>] ×<数量>`；触发器一律 `ITEM_COLLECT`（E12 语义）。
- 数量语义是「按该配方做 N 次」：目标数量 = 单次产出 × N，材料数量 = 合计消耗 × N。
- tag 输入（如箱子可由任意木板合成）：槽位 `getTagKey()` 有值且为物品标签时，生成 `#namespace:path` 目标，标题用 `[item:#namespace:path]`，不再附候选说明。
- 带 NBT 的物品（如药水、附魔书）：按配方给出的物品栈生成 `id{nbt}`（不筛选 NBT 键），标题用 `[item:id{nbt}]`。
- 兜底：槽位没有标签但存在多候选时，按所见变体记录，并在该材料任务 `description` 附 `tag_note` 说明。
- 上限：单批最多 500 条（含目标任务），与主模组 `TaskImporter.MAX_TASKS` 一致。
- 纯逻辑落在 `generate/RecipeImportDocumentBuilder`：输入是与 JEI / MC 类型解耦的 `SlotSnapshot` 列表，文案经 `TextProvider` 注入（运行时为 `I18n`，单测为确定性实现）。同物品合并为饱和加法、倍率为饱和乘法（均钳制到 `Integer.MAX_VALUE`），倍率小于 1 时按 1 处理；空 NBT（`null` / 空串 / `{}`）归约为裸 ID。离线自测 `common/src/test/.../RecipeImportDocumentBuilderTestMain`，由 `:common:recipeTaskJsonTest` 执行并挂入 `:common:check`。

示例（箱子 ×1，木板为 tag 输入；字段顺序与代码一致，中文标题取决于客户端语言）：

```json
{
  "formatVersion": 1,
  "tasks": [
    {
      "id": "target",
      "title": "收集 [item:minecraft:chest] ×1",
      "trigger": {
        "type": "ITEM_COLLECT",
        "target": "minecraft:chest",
        "targetCount": 1
      }
    },
    {
      "id": "m0",
      "parentId": "target",
      "title": "收集 [item:minecraft:oak_planks] ×8",
      "description": "该配方材料存在多种可选物品（标签输入），当前按配方界面所显示物品记录；如需更换，可在待办界面编辑该任务的触发目标。",
      "trigger": {
        "type": "ITEM_COLLECT",
        "target": "minecraft:oak_planks",
        "targetCount": 8
      }
    }
  ]
}
```

## 7. 投递通道

- 固定文件：`<游戏目录>/config/jei_todolist/import.json`，每次生成都覆盖写（UTF-8）。
- 导入命令：`/todo import "<正斜杠路径>"`。路径统一正斜杠并加引号：brigadier 的 `string()` 把 `\` 当转义序列，含空格的路径必须加引号。
- 直通门控（`canAutoImport`）：集成服务端在场（单人 / 局域网主机）且主模组已加载且玩家就绪且命令不超过 256 字符。满足则用 `sendCommand` 直发命令本体，不经聊天框；反馈只有主模组的一行聊天回显，不弹 Toast。
- 兜底：不满足门控时把命令写入系统剪贴板，并弹系统 Toast：「已生成 N 条待办任务」+「未检测到待办列表主模组，导入命令已复制到剪贴板」。
- 其他提示：配方没有产物 → Toast「该配方没有产物物品。」；写文件失败 → Toast「导入文件写入失败：%s」并记录日志。
- 提示用原版系统 Toast（`SystemToast.multiline`，token 借用 `PERIODIC_NOTIFICATION`）：渲染在 Screen 之上、自动消失、不进聊天记录。
- 落库位置：`/todo import` 不带项目参数时，任务落入玩家当前激活的个人项目；激活项目不是个人项目时回退到默认个人项目（主仓库 `CommandBootstrap#resolveProjectIdForCommandTaskAdd`）。

### 7.1 导入网络包（已实现，2026-11-29 单机实机 PASS）

主模组 2026-11-29 在 1.20.1 主线完成导入网络包，附属 2026-11-29 完成接入：

- 客户端 API：`ClientImportSupport.isAvailable()` / `requestImport(json, projectSelector)` / `addReceiptListener`；附属不自行编码包。
- 通道：`todolist:import_tasks`、`todolist:import_tasks_chunked`、`todolist:import_tasks_result`。
- 上限：JSON 5 MiB、500 条；编码后超过 28000 字节自动分块。
- 权限：不检查命令权限，任何玩家可写自己的个人任务桶；服务端仍校验项目归属。
- 回执：结果码 + 计数（`ok` / `validation_failed` / `project_not_found` / `project_not_personal` / `project_not_allowed` / `storage_failed` 等）。**成功时静默，不弹 Toast**（沿用主仓库 §9 第四轮的交互定稿「成功路径不弹 Toast」，反馈靠 HUD 即时刷新；包通道成功时主模组也只写日志、不发聊天消息）；失败按结果码映射系统 Toast。2026-12-05 去掉了 11-29 接入时加在成功回执上的「已导入 N 条待办任务」Toast 及其语言键，Fabric / Forge 单机实机 PASS（`smoke-reports/20261201-addon-p0-verify/` 的 `*-sp-toast-2-after-click.png`）。
- 注意区分：主模组自己的「任务完成」通知（`TodoToastRenderer`）在任何任务完成时出现。若导入的收集目标玩家身上已经有（如测试存档里手持箱子），任务会瞬间判定完成并触发该通知，这不是附属的提示。
- 兜底：主模组缺席、版本低于 1.4.4 或通道不可用时，回退 §7 的「文件 + 命令 / 剪贴板」。
- Forge 约束：主模组的 Forge 网络是自有 `SimpleChannel`，第三方无法直接发包，Forge 上只能调用 `ClientImportSupport`；因此附属对主模组有编译期依赖（`compileOnly`），调用隔离在 `MainModImportBridge`，主模组缺席时不加载。
- 实机验证（2026-11-29，`smoke-reports/20261129-addon-import/`）：箱子配方点击 → 服务端落库 2 条（父 1 / 子 1）→ 回执 `success=true code=ok`；H2 断言 tag 目标 `#minecraft:planks` 与 NBT 目标 `minecraft:potion{Potion:"minecraft:healing"}` 落库正确。
- 权限与跨端验证（2026-12-01，`smoke-reports/20261201-addon-p0-verify/`）：Fabric 非作弊单人（`allowCommands=0`）PASS；Fabric 专用服（`commandAccessMode=OP_ONLY`，非 OP 账号）跨 TCP 导入包 PASS，服务端日志 `[task-import] imported 2 personal tasks`。两场都没有做「同一账号同一配置下 `/todo import` 被拒」的反向对照，「不经命令权限」同时依据主模组文档的权限语义。Forge 专用服未覆盖（Forge 握手需经服务器列表 ping，本机直启环境未跑通）。

## 8. 已知限制

第 1、2 条是 2026-11-29 的代码走查结论（附属源码 + 主仓库 `CommandBootstrap`），均已由「接入导入包」解决（第 1 条 2026-12-01 非作弊单人 / Fabric 专用服实机证实），仅作历史保留。其余来自实机记录。

1. **（已解决）直通导入依赖命令权限**。`/todo import` 是主模组的 EDIT 类命令，要求 OP 或 `commandAccessMode=FULL`；旧直通门控不检查权限。**改走导入网络包后解决，兜底命令通道只在主模组缺席 / 旧版时触发。**
2. **（已解决）兜底通道只有世界宿主自己执行时可用**。剪贴板里的命令指向本机文件，专用服和局域网客机粘贴执行会得到「文件不存在」。**改用导入网络包后解决。**
3. **JEI 版本区间**：`fabric.mod.json` 声明 `jei >=15.38.0`（`addRecipeButtonFactory` 的起点版本），实机只验证过 15.75.0.243。
4. **tag 与 NBT 变体**：已按配方生成 `#tag` / `id{nbt}`，需要主模组 1.4.4+（触发器与标题 markup 同时支持）。旧版主模组会按裸字符串落库但永不匹配，属未支持版本。
5. **单条配方粒度**：只生成目标物与直接材料，不展开深层材料。
6. **仅个人任务**：导入包当前按个人任务落库。主模组导入格式 v2 已支持团队作用域，附属侧待做项目选择与权限提示。
7. **主模组版本依赖**：主模组最低支持版本为 1.4.4（导入包随该版本发布）。本地开发 jar 的版本号仍为 1.4.3，按版本号门控不可靠，运行时改用能力探测（能否加载 `ClientImportSupport` 且通道可用），失败则回退命令通道；1.4.4 实际发布后复核声明。元数据不硬锁版本（Forge 依赖下限 1.4.3），避免 1.4.3 上直接拒绝加载。
8. **Forge 按钮状态**：Forge 侧按钮的 active 会被重置为 false（提示框正常但点击不派发）。控制器在 tick 与悬浮期间恢复 active；2026-11-30 Forge 实机 PASS。
9. **JEI Forge 与 Forge 版本组合**：JEI Forge 15.75.0.244 + Forge 47.2.0 在 JEI 自身的 mod 名 tooltip 路径报一次 `NoSuchMethodError`（JEI 捕获后继续，不影响附属）。升级 Forge 或换 JEI 版本可消除。
10. **Forge 专用服联机**：Forge 握手要求两端网络渠道一致（JEI 的硬依赖 `mezz_config` 在客户端注册了渠道），服务端须同装 JEI + `mezz_config`；且 Forge 客户端须经服务器列表 ping 才走 modded 握手。2026-12-01 未能在本机直启环境下跑通，记为未覆盖；跨 TCP 导入包链路已由 Fabric 专用服覆盖。
11. **数量文案与语义**：提示写「目标数量 N」，N 实为配方执行次数，单次产出大于 1 时（木板、火把等）结果与文案不符。2026-12-01 用户决定暂不处理，见 `TODO.md` 计划中。

## 9. 已排除的技术路线（勿重复尝试）

「出处」指主仓库 `docs/in-progress/feat-jei-addon.md` 的章节号。

| 路线 | 结论 | 出处 |
|---|---|---|
| `IRecipeCategoryDecorator` 接收滚轮 / 按键 | 只有 draw / tooltips，收不到输入 | §10 |
| 用 `IIconButtonController` 扩展滚轮 / 键盘回调 | 1.20.1 第三方 API 只有点击回调 + tooltip + 图标 | §10 |
| Shift / Ctrl 修饰键分支 | 鼠标事件的 `getModifiers()` 恒为 0 | §10 |
| 悬停浮现的侧边按钮、横排按钮 | 堆叠只有纵向；坐标由 JEI 按可见性分配，隐藏后再显示的按钮拿不到坐标 | §10 |
| `IRecipeExtrasBuilder.addButton`（15.63.0） | 配方 category 拥有者专用，第三方不可用 | §3 |
| fabric-screen-api 的 `ScreenMouseEvents` 滚动事件 | 1.20.1 实测不触发，改混入原版 `MouseHandler.onScroll` | §11 |
| actionbar 作为点击反馈 | 打开 Screen 时不渲染，改用系统 Toast | §7 |
| 250 ms 时间窗去抖 | 改为只响应释放路径 | §7、§9 |
| 每次生成一份时间戳文件 | 改为固定单文件覆盖写 | §7 |
| 三键 / 两键档位方案（×1 / ×10 / ×64） | 改为单按钮 + 悬停调整 | §10 → §11 |
| 命令直发 `/todo import` 作为主投递通道 | 已降级为兜底（2026-11-29 实现）：主通道改走导入网络包，命令通道保留给旧版主模组与大清单 | 本文 §2、§7.1 |

## 10. 构建与工具链（1.20.1 分支）

> 本节描述 `1.20.1` 分支的工具链；其他版本分支按 §12 的矩阵换线。

- 结构：`settings.gradle.kts` 引入 `common` / `fabric` / `forge` 三个子项目。`common` 用 architectury-loom 编译核心代码并生成 mixin refmap 所需的注解处理；`fabric` / `forge` 各自应用 architectury-loom、打包 `common` 输出并生成自己命名空间的 refmap。
- 工具链：**architectury-loom 1.17.491 + Gradle 9.8.0**（architectury-loom 与 fabric-loom 1.17 同代，额外支持 Forge，并能消费 JEI 15.75.x 的新版 loom 模块元数据）。`forge` 子项目用 `forge/gradle.properties` 的 `loom.platform=forge` 声明平台（loom 1.17 起旧属性 `loom.forge` 废弃）。
- JVM：loom 1.17 要求 Gradle 本体跑在 JDK 21+；模组字节码仍是 Java 17，由 toolchain 指定。构建入口 `.\build-local-17.bat build`：优先读 `JAVA_21_HOME`（Gradle 运行时）与 `JAVA_17_HOME`（toolchain）环境变量，未设置时回退探测本机 `D:\JAVA\JDK` 下的安装；`gradle.properties` 不再写死本机路径，Gradle 未自动发现 Java 17 时用 `-Porg.gradle.java.installations.paths=<jdk17>` 指定。
- **Forge mixin 注册**：`forge/build.gradle.kts` 必须声明 `loom { forge { mixinConfig("jei_todolist.mixins.json") } }`。Forge 1.20.1 通过 `META-INF/MANIFEST.MF` 的 `MixinConfigs` 加载 mixin，缺失时 `MANIFEST.MF` 只有 `Manifest-Version`、mixin 配置也不关联 refmap，两个 mixin 根本不加载（2026-12-01 实机发现：Forge 下滚轮 / 数字键不生效；修复后复验 PASS）。Fabric 走 `fabric.mod.json`，不受影响。
- 机制（2026-12-05 反汇编 47.2.0 的库核实）：Forge 的 `MixinPlatformAgentMinecraftForge` 只改写了 `getSideName()`，`prepare()` 继承 Mixin 原版 `MixinPlatformAgentDefault`，只读 jar MANIFEST 的 `MixinConfigs` 等属性；加载器各 jar 中没有读取 `mods.toml` `[[mixins]]` 的代码。所以 `mods.toml` 里的 `[[mixins]]` 声明单独存在时不生效，必须经 `mixinConfig(...)` 写进 MANIFEST。
- 离线自测：`:common:recipeTaskJsonTest`（`RecipeImportDocumentBuilderTestMain`，无外部测试框架）已挂入 `:common:check`，`build` 会一并执行。
- 依赖：`common` 用 `modCompileOnly` 引 `jei-1.20.1-common-api`；`fabric` 用 `modRuntimeOnly` 引 `jei-1.20.1-fabric`（dev 运行期便于调试），版本取 `gradle.properties` 的 `jei_version`，仓库为 maven.blamejared.com。Forge 侧不需要 JEI 参与编译（JEI 相关代码都在 common）。
- 主模组依赖：`compileOnly` 引主模组 common dev jar（`ClientImportSupport`、`TaskImportPackets.Receipt`），运行期可选；调用隔离在独立桥接类，主模组缺席时不加载。路径由 `gradle.properties` 的 `todolist_devlibs` 指定，可用 `-Ptodolist_api_jar` 覆盖。Forge 侧无法绕开该依赖，原因见 §7.1。
- 本地联调（2026-11-29 已确认可用）：主模组本地构建的三个 dev jar（`common` / `fabric` / `forge` 的 `build/devlibs/*-1.4.3-dev.jar`）均已含 `ClientImportSupport` 与 `TaskImportPackets`。编译期指向 devlibs，运行期把生产 jar 或 dev jar 放入测试实例 mods。对外声明的最低主模组版本为 1.4.4；**运行时用能力探测而非版本号**——本地 jar 版本号仍是 1.4.3，能加载 `ClientImportSupport` 且 `isAvailable()` 为真才走包通道。元数据不硬锁版本（Fabric `suggests` 与 Forge 依赖下限均为 1.4.3），避免 1.4.3 上直接拒绝加载。
- 产物：`fabric/build/libs/jei-for-todolist-fabric-1.20.1-<ver>.jar`、`forge/build/libs/jei-for-todolist-forge-1.20.1-<ver>.jar`。
- mixin：各加载器模块 `loom { mixin { useLegacyMixinAp = true } }` 必须显式开启——loom 1.17 起默认关闭，不开启就不生成 refmap。Fabric refmap 生成 intermediary 映射，Forge 生成 SRG（官方类名 + `m_*` 方法名）。注入目标描述符必须与实际方法一致：`KeyboardHandler.keyPress` 实为 `(JIIII)V` 五参。
- 资源：`common/src/main/resources/pack.mcmeta` 必须有，否则 Forge 启动会提示「未能加载有效的 ResourcePackInfo」。
- 实机环境：实例需要 JEI ≥ 15.38 并带上 `mezz_config`（JEI 15.75 的硬依赖）；maven 缓存里的 JEI jar 是未处理的模板形态，运行时 jar 要取 Modrinth Release。Forge 实例实测 JEI Forge 15.75.0.244 与 Forge 47.2.0 组合会在 JEI 自身 tooltip 路径报一次 `NoSuchMethodError`（捕获后继续，不影响附属按钮）。
- 已知可移植性问题：architectury-loom 的插件标记未必在离线缓存，`settings.gradle.kts` 用 `resolutionStrategy` 直接映射到已缓存的模块。

## 11. 过程记录索引

逐轮实机验证的细节在主仓库 `docs/in-progress/feat-jei-addon.md`，章节对照如下：

| 章节 | 内容 |
|---|---|
| §0 | 需求准入三问（用户故事 / 验证方案 / 投入上限） |
| §1 | 方案决策 |
| §2 | 交互流与架构 |
| §3 | JEI API 实证结论 |
| §4 | 工具链与项目结构 |
| §5 | 后续切片 |
| §6 | 首验：实机冒烟记录（2026-11-28） |
| §7 | 第二轮：四项反馈修复（2026-11-28） |
| §8 | 第三轮：直通导入通道（2026-11-28） |
| §9 | 第四轮：触发时机修正 + 去重提示（2026-11-28） |
| §10 | 第五轮：数量档位按钮组（2026-11-28，中间态） |
| §11 | 数量调整交互最终形态（2026-11-29） |

## 12. 多版本分支移植（2026-12-19 起）

> 背景：主模组导入网络包 / 团队导入 v2 / tag+NBT 触发器 2026-12-14 完成其余八分支同步、2026-12-15 全量在线构建补验 PASS，附属按 `ROADMAP.md` §1 矩阵跟进。构建验证 2026-12-19 全绿，实机核心冒烟 2026-12-26 全线 PASS（§12.6、§12.7）。

### 12.1 分支矩阵与构建参数

| 分支 | MC | 加载器 | JEI | Java | Gradle / architectury-loom | 验证结论 |
|---|---|---|---|---|---|---|
| `1.21.1` | 1.21.1 | Fabric + Forge + NeoForge | 19.76.1.484 | 21 | 8.11.1 / 1.13.467 | 构建全绿 + 实机核心冒烟三平台 PASS（2026-12-26） |
| `1.21.9-1.21.11` | 仅 1.21.11 | Fabric + NeoForge | 27.55.0.122 | 21 | 9.5.0 / 1.17.491 | 构建全绿 + 实机核心冒烟双平台 PASS（2026-12-26） |
| `26.1.x` | 仅 26.1.2 | Fabric + NeoForge | 29.54.0.123 | 25 | 9.5.0 / 1.17.491 | 构建全绿 + 实机核心冒烟双平台 PASS（2026-12-26）；26.1 / 26.1.1 档已收敛 |
| `26.2` | 26.2 | Fabric + NeoForge | 30.48.0.244 | 25 | 9.5.0 / 1.17.491 | 构建全绿 + 实机核心冒烟双平台 PASS（2026-12-26） |
| `26.3` | 26.3 | Fabric + NeoForge | 31.25.0.136 | 25 | 9.5.0 / 1.17.491 | 构建全绿 + 实机核心冒烟双平台 PASS（2026-12-26） |
| `26.4.x` | 26.4 / 26.4.1 | Fabric + NeoForge | 32.5.0.18 | 25 | 9.5.0 / 1.17.495 | 构建全绿（双档）+ 实机核心冒烟四轮 PASS（2026-12-26） |

- `1.20.x`（MC 1.20.2–1.20.6）与 `1.21.x`（MC 1.21.2–1.21.10）不做：JEI 停更无按钮 API。主模组 `26.x` 分支独立为 `26.4.x` 线后，附属已于 2026-12-26 同步落地（见 `26.4.x` 分支本文档 §12.7）。
- `1.21.9-1.21.11` 分支内 JEI 仅覆盖 1.21.11（1.21.9 / 1.21.10 冻结），附属在该分支只支持 1.21.11，metadata pin 精确到 1.21.11。

### 12.2 每线适配点（as-built）

- **变体语法（唯一实质移植点）**：主模组 `TriggerTarget` 自 1.21.1 起拒绝 `id{nbt}`，变体目标改为 `id[组件ID=SNBT,...]`（组件键完整资源 ID、按字典序、空 `[]` 退化裸 ID）。附属 `RecipeTaskJsonBuilder.variantSnapshot` 取 `ItemStack.getComponentsPatch()`，经 `registryAccess().createSerializationContext(NbtOps.INSTANCE)` + `DataComponentType.codecOrThrow()` 逐组件编码 SNBT（任一组件失败整体回退裸 ID）；`RecipeImportDocumentBuilder.formatItemTarget` 增加空包裹 `[]` 归一化，`SlotSnapshot.displayedNbt` 更名 `displayedVariant`；离线自测用例同步改写（`minecraft:potion[minecraft:potion_contents={potion:"minecraft:healing"}]`）。
- **资源 ID 类**：1.21.1 用 `ResourceLocation.fromNamespaceAndPath`；1.21.11 起改名 `net.minecraft.resources.Identifier`（1.21.9 / 1.21.10 仍为 ResourceLocation，附属在该分支只做 1.21.11）。
- **键盘 mixin**：1.21.1 仍为 `keyPress(JIIII)V`，mixin 不变；1.21.11 起为 `keyPress(long, int action, KeyEvent)`——`net.minecraft.client.input.KeyEvent` record 携带 key/scancode/modifiers（反汇编 GLFW 回调接线确认第二参仍为动作值），mixin 处理器取 `event.key()` + action；方法描述符写 `keyPress(JILnet/minecraft/client/input/KeyEvent;)V`，loom 1.17 legacy AP 正确产出 intermediary refmap（`method_1466` / `class_11908`）。滚轮 `onScroll(JDD)V` 各线一致。
- **1.21.9+ Toast 访问器改名**：`Minecraft.getToasts()` → `getToastManager()`（返回 `ToastManager`，1.21.1 上仍为 `ToastComponent`/`getToasts`）；`SystemToast.SystemToastId` 与 `multiline` 签名两线一致。
- **1.21.9-1.21.11 分支移除 forge 模块**：主模组该分支为 common/fabric/neoforge 三模块（forge_supported=false），附属 `settings.gradle.kts` 同步移除 forge。
- **Toast**：`SystemToastIds` → 内嵌 `SystemToast.SystemToastId`（`PERIODIC_NOTIFICATION` 常量同名保留）；成功路径静默的交互决策不变。
- **neoforge 模块**（1.21.1 起新增，后续分支复用）：`neoforge/gradle.properties` 声明 `loom.platform=neoforge`；依赖加到 `neoForge` 配置（含 forge 配置名兜底，主模组同款）；`META-INF/neoforge.mods.toml` 用 `[[mixins]]` 声明 mixin 配置——NeoForge 自身 jar 即此做法（其 FML loader 4.0.42 不读 MANIFEST `MixinConfigs`，与 Forge 1.20.1 相反，见 §10）；依赖写法用 NeoForge 21 线的 `type = "required"/"optional"`。
- **元数据**：`fabric.mod.json` / `mods.toml` 的 minecraft 与 JEI 下限按线更新（JEI 下限 = 各线按钮 API 起点：1.21.1→19.52.0（2026-12-26 自 19.27.0 提限至 `getTagKey` 引入版本），1.21.11→27.3.0）；`pack.mcmeta` 按主模组同分支取值（1.21.1 → 34）。
- **mixin compatibilityLevel**：跟随主模组同分支取值（1.21.1 仍为 JAVA_17）。
- **sponge-mixin**：按线对齐 fabric-loader 内置版本（1.21.1 → `0.13.3+mixin.0.8.5`，Gradle 缓存可命中）。

### 12.3 构建体系移植注意（loom 1.13.467 实测）

- loom 版本统一由根 `gradle.properties` 的 `loom_version` 经 `settings.gradle.kts` 注入（主模组 1.21.1 同款），模块内插件声明不带版本号。
- **`loom.ignoreDependencyLoomVersionValidation = true` 必须保留**：fabric-api 0.116.9+1.21.1 的 MANIFEST 带 `Fabric-Loom-Version=1.17.20`，loom 1.13 在缓存未命中时重映射该依赖会直接抛「Mod was built with a newer version of Loom」；该开关把校验降级为警告（loom 1.13 `ArtifactMetadata.validateLoomVersion`，warnOnly 分支走 stderr）。主模组同组合能过是因为命中了已重映射缓存，不能依赖。
- Forge 模块的 `loom { forge { mixinConfig(...) } }` 在 loom 1.13 下同样生效（产物 MANIFEST 已含 `MixinConfigs`，复验过）。
- **仓库内容过滤（2026-12-19 实测必要）**：本机对 `maven.neoforged.net` 存在 DNS 污染（解析到无关 IP 后连接超时），而 Gradle 解析链里任何仓库的连接异常都会中断整条解析（不是 404 跳过）。`build.gradle.kts` 因此：blamejared 置于平台仓库之前并 `includeGroup` 限定 `mezz.jei` + `net.mezzdev.config`（JEI 传递依赖）；Fabric / Architectury / Forge / NeoForged 四个平台仓库 `excludeGroup("net.minecraft")` + `excludeGroupByRegex("remapped\\..*")`——loom 的本地中间产物（minecraft-merged、remapped 重映射产物）由 loom 注入的本地 minecraftMaven 仓库解析，不应触达远端。
- 构建入口：`.\build-local-21.bat <tasks>`（Java 21 固定 JAVA_HOME）；`build-local-17.bat` 已随 forge 模块在本分支裁剪（1.20.1 分支仍保留）。
- 首跑需在线拉 JEI 新线构件（blamejared maven）；FAPI / loader / NeoForge / Forge 与 loom 映射缓存本机均有。

### 12.4 26.x 线特有适配（as-built，2026-12-19）

- **MC 26.1+ 已去混淆**：游戏与全部生态产物直接使用官方名，Mojang 不再发布官方映射——`officialMojangMappings()` 直接失败。全部模块改用 architectury-loom 的 **`dev.architectury.loom-no-remap`** 插件（settings 的 eachPlugin 对两个插件 id 同样映射到 `dev.architectury:architectury-loom`）；删除 `mappings(...)`、`loom { mixin { useLegacyMixinAp } }`、sponge-mixin AP——**mixin 无 refmap**，目标串按官方名在运行期解析（`defaultRequire=1` 兜底）；依赖用普通 `implementation`/`compileOnly`/`runtimeOnly`（无 `mod*` 配置）；`implementation(project(":common"))` 平铺；`remapJar` 不存在，jar 直出。
- **JEI 构件名随线不随档**：JEI 29.54.0.123 只发布在 `jei-26.1.2-*` 构件名下（26.1 / 26.1.1 构件名是旧版本残留），26.1 / 26.1.1 用户也安装 26.1.2 构建（Modrinth game_versions 覆盖三档）。附属用 `jei_mc` 属性（默认回退 `minecraft_version`）解析 JEI 构件名。
- **三档矩阵驱动**：`gradle/version-matrix.properties`（键 `<档>.<属性名>`，值与主模组 26.1.x 分支同源）+ `build-local-26x.bat <档> <任务>`（Java 25 固定 JAVA_HOME；findstr 键匹配必须带尾随 `=`，否则 `minecraft_version` 会被 `minecraft_version_range` 前缀串扰；-P 参数整引号转发防止依赖范围里的 `<` `>` 被 cmd 当重定向）。
- **元数据占位符**：`fabric.mod.json`（fabricloader / minecraft / jei）与 `neoforge.mods.toml`（neoforge / minecraft / jei versionRange）改 `${...}` 占位符，由 processResources 按档展开（`fabric_minecraft_dependency` / `minecraft_version_range` / `neoforge_loader_range` / `jei_dependency`）。
- **26.2 Toast 再改名**：`SystemToast.multiline(Minecraft, …)` 移除，`add` / `addOrUpdate` 直接收 `ToastManager`；manager 取自 `Minecraft.gui`（public 字段）的 `toastManager()` 访问器——`getToastManager()`（1.21.9~26.1）与 `getToasts()`（≤1.21.1）在 26.2 均不存在。
- **26.3 SDL 输入世代（GLFW 从 MC 移除）**：`org.lwjgl.glfw` 包不存在——`ScreenScrollWatcher` 的键码 / 动作常量全部改 `com.mojang.blaze3d.platform.InputConstants`（SDL 扫描码域：`PRESS=1/RELEASE=0/REPEAT=-1`、`KEY_UP=82`；数字键非 ASCII 顺序 `KEY_1=30…KEY_9=38、KEY_0=39`，逐键判等）；mixin 取 `KeyEvent.shortcutKey()`（vanilla 自身与 KeyMapping 比较所用的访问器，无独立小键盘常量）；`keyPress` / `onScroll` 在 26.3 变 public，HEAD 注入不受影响。原版键盘入口与滚轮入口在 SDL 世代仍保留（javap 实证）。
- **26.3 组件补丁 API**：`DataComponentPatch.entrySet()` 移除，改 `split()` → `added`（DataComponentMap，只含有值变更）/ `removed`（Set）；逐项 `TypedDataComponent.encodeValue(ops)` 编码 SNBT（免泛型转换）。
- **26.x API 实证**（未混淆 merged jar javap）：`keyPress(long,int,KeyEvent)` / `onScroll(JDD)V` / `getToastManager()` / `getComponentsPatch()` / `Identifier.fromNamespaceAndPath` / `Level.registryAccess()` 与 1.21.11 一致，源码相对 1.21.11 分支零改动。

### 12.5 JEI 26.x 三线按钮 API 预检（2026-12-19）

下载 `jei-26.1.2-common-api:29.54.0.123`、`jei-26.2-common-api:30.48.0.244`、`jei-26.3-common-api:31.25.0.136`（blamejared maven），javap 核验 `IAdvancedRegistration#addRecipeButtonFactory`、`IRecipeButtonControllerFactory#createButtonController(IRecipeLayoutDrawable<T>)`、`IRecipeSlotView#getTagKey()/getItemStacks()/getDisplayedItemStack()`、`IButtonState#setIcon()/setActive()`、`IJeiUserInput#isSimulate()`——签名与 1.20.1 一致，2026-11-29 版本覆盖核对时对 26.x 线的推断升级为实证。

### 12.6 五线实机验证（2026-12-26）

核心冒烟 11 轮（Quick Play 单机、悬停+R、数字键/滚轮/点击、导入包回执与落库断言），证据 `smoke-reports/20261226-addon-multiline-verify/`（逐轮截图 + log-hits + README）。26.3：Fabric PASS、NeoForge PASS（SDL 输入世代：shortcutKey 域数字键、滚轮、点击全链路实机生效）。驱动脚本 `run_line_check.py`（多线参数化，部署在脚本外逐轮显式执行）。

实机发现（均已修复并提交）：① 1.21.1 线 JEI 下限低于 getTagKey 引入版本（19.52），中间版本 JEI 点击即崩——元数据提限（0cd1104）；② Fabric Loader 对 Maven 区间写法与 JEI 四段版本号的比较不匹配（模组解析直接失败）——`jei_dependency` 改 `>=` 写法（各分支各自提交）；③ 26.3-NeoForge 特有坑：实例旧任务树使主模组 HUD 大面板盖住 JEI 列表并吃掉鼠标事件，临时 `enableHud=false` 跑完后恢复；④ Forge 52.1.10 开局 LootModifierManager 竞态崩（与附属无关），重试通过；⑤ SDL 世代 `keybd_event` 注入的 R 不再被接收，`PostMessage` 与 `mouse_event` 正常——驱动脚本对 26.3 需用后两者。

### 12.7 26.4.x 线（2026-12-26）

- 主模组 `26.4.x` 分支已适配 MC 26.4 / 26.4.1 双端（680431f）。附属自 26.3 切出，**源码零改动**——26.4.1 merged jar javap 实证：`keyPress(long,int,KeyEvent)` / `onScroll(JDD)V` / `Gui.toastManager()` / `getComponentsPatch().split()` / `Identifier` / `InputConstants`（SDL 扫描码域常量同值）全部与 26.3 一致。
- 构建参数：MC 26.4.1（默认档）+ 26.4 双档矩阵（主模组同源）、FAPI 0.170.1+26.4.1、NeoForge 26.4.1.5-beta（neoforge range `[26.4.1,)`）、loom **1.17.495**（26.4.x 主模组升版）、Gradle 9.5.0、Java 25。
- JEI 32.5.0.18（26.4 线首代）：minecraft `>=26.4 <26.5` 范围 pin、mezz_config `>=0.7.0`——mezz_config-26.4-fabric 0.7.5 同为范围 pin（**26.1 时代的精确锁单档问题已修复**），双档通用。按钮 API / `getTagKey` javap 预检通过；`ITooltipBuilder.add` 收 `FormattedText`（Component 兼容）、`getSlotViews` 返回 List，均兼容。
- **JEI 26.4 线不再发布 blamejared maven**（pom/jar 404，仅 Modrinth）：common 编译期 JEI 依赖改本地 jar 供给（`resolveJeiApiJar`：`jei_devlibs` 目录 / `-Pjei_api_jar`，取 `jei-<jei_mc>-fabric-*.jar` 最新——完整 jar 内含全部 API 类），与 `todolist_devlibs` 同款范式；fabric 模块 dev 运行期同源。
- 构建验证：26.4 / 26.4.1 双档 `:common:check` 7/7 + Fabric / NeoForge build 全绿（2026-12-26）。
- 实机核心冒烟 2026-12-26 四轮全 PASS（26.4 / 26.4.1 × Fabric / NeoForge，证据 `smoke-reports/20261226-addon-264-verify/`）。过程坑：r16 首次部署把 jar 拷到实例根目录（游戏不加载实例根 jar，`Loading N mods` 清单核对可发现）；SDL 世代 JEI 列表行位置按截图标定且 R 走 PostMessage（keybd_event 失效同 26.3）。
