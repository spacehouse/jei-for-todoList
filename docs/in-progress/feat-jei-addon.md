# 设计方案（进行中）：JEI 附属模组 jei-for-todolist

> 状态：🚧 进行中（2026-11-28 立项；MVP 交互已定稿并实机验证，版本 0.1.0 尚未发布）
> 对应 TODO.md 条目：进行中「JEI 配方界面『生成待办列表任务』MVP」
> 与主仓库同名文档的分工：主仓库 `todoList/docs/in-progress/feat-jei-addon.md`
> （[GitHub](https://github.com/spacehouse/todoList/blob/1.20.1/docs/in-progress/feat-jei-addon.md)）记录立项评审（需求准入三问）、方案决策与逐轮实机验证过程，是**过程记录的权威出处**；
> 本文记录代码的**现行设计**（as-built），随代码同步更新。
> 关联：主仓库 `docs/completed/feat-task-import-format.md`（任务导入格式 JSON v1，本附属的落库契约）、
> `docs/completed/feat-material-task-generation.md` §0（材料反推冻结结论；E11 同物品合并、E12 一律收集语义的出处）

## 1. 定位与范围

- 作用：在任意模组的 JEI 配方界面一键生成 todoList 收集任务。跨模组的配方索引由 JEI 提供，补上主模组材料反推只覆盖原版 7 类配方的缺口。
- 目标平台：MC 1.20.1 / Fabric / Java 17；modid `jei_todolist`，包 `com.todolist.jei`，许可证 MIT（随主模组）。
- MVP 范围：单条配方 → 目标物 + 直接材料各一条「收集」任务；仅个人任务；JEI 先行，EMI 后接。
- 投入对照（上限见主仓库文档 §0.3）：生产代码 9 个 Java 文件约 750 行，未超「≤ 1,000 行 / ≤ 15 文件」；实机验证共 6 轮（首验 + 五轮反馈迭代），超出立项时「≤ 3 轮」的预算，超出部分均为用户反馈驱动的交互调整。

## 2. 方案决策与落地状态

立项决策（2026-11-28 用户拍板）摘自主仓库文档 §1，落地状态核对至 2026-11-29。

| # | 决策项 | 立项结论 | 落地状态 |
|---|---|---|---|
| 1 | 落库通道 | C 双通道：附属唯一产物是任务导入格式 JSON；主模组在场时内存直调导入服务，不在场时落文件走命令 | **部分落地**：已实现「覆盖写固定文件 + 直发导入命令」的直通通道和剪贴板兜底；内存直调（不落盘）未做。直通通道受命令权限与同 JVM 两项限制，见 §7、§8 |
| 2 | 首选集成 | JEI 先行，EMI 后接 | 已落地：JEI 15.38+ 的 `addRecipeButtonFactory` 通道，适用于任意模组的配方界面 |
| 3 | 目标平台 | 1.20.1 / Fabric，Java 17 | 已落地 |
| 4 | 入口形态 | JEI 配方界面加按钮，不影响主模组现有功能 | 已落地：单按钮 + 悬停调整数量；附属与主模组零编译耦合，只靠命令与文件交接 |
| 5 | 团队项目 | v1 不做，等导入格式 v2 的团队作用域 | 未做（按计划） |

## 3. 源码结构

路径相对 `src/main/java/com/todolist/jei/`。

| 文件 | 职责 |
|---|---|
| `JeiTodoListPlugin` | 插件入口：`@JeiPlugin` + `jei_mod_plugin` entrypoint；`registerAdvanced` 里创建成书图标、注册按钮工厂、挂接输入事件桥 |
| `button/RecipeTodoButtonFactory` | JEI 每创建一条配方布局回调一次，为该布局生成一个控制器；所有布局共享同一份数量状态 |
| `button/RecipeTodoButtonController` | 按钮行为：图标、悬浮提示（每帧续期悬停）、点击生成 |
| `button/RecipeQuantityState` | 布局 → 数量的弱引用表；悬停会话判定；数字输入缓冲 |
| `generate/RecipeTaskJsonBuilder` | 读取配方布局的槽位，构建导入 JSON v1 |
| `bridge/TodoDelivery` | 投递：覆盖写固定文件，直发导入命令或剪贴板兜底；Toast 提示 |
| `bridge/ScreenScrollWatcher` | 输入事件桥：判定悬停期的滚轮 / 按键是否消费，并写入数量状态（类名沿用早期只处理滚轮时的命名） |
| `mixin/MouseHandlerMixin` | 原版 `MouseHandler.onScroll(JDD)V` HEAD 注入，事件被消费时取消原版分发 |
| `mixin/KeyboardHandlerMixin` | 原版 `KeyboardHandler.keyPress(JIIII)V` HEAD 注入，事件被消费时取消原版分发 |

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
                               ├─ 覆盖写 config/jei_todolist/import.json
                               ├─ 满足直通门控 ──► 直发 /todo import（反馈 = 主模组聊天回显）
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
- tag 多候选输入（如箱子可由任意木板合成）：按 JEI 当前显示的变体记录（所见即所得），并给该材料任务的 `description` 附说明。
- 上限：单批最多 500 条（含目标任务），与主模组 `TaskImporter.MAX_TASKS` 一致。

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

## 8. 已知限制

第 1、2 条是 2026-11-29 的代码走查结论（附属源码 + 主仓库 `CommandBootstrap`），尚未实机验证；其余来自实机记录。

1. **直通导入依赖命令权限**。`/todo import` 是主模组的 EDIT 类命令，要求 OP（权限等级 ≥ 2）或 `commandAccessMode=FULL`，而主模组默认值是 `OP_ONLY`。附属的直通门控不检查权限：在非作弊单人世界或未切到 FULL 的服务器里，命令会被服务端拒绝，玩家只收到一条原版命令错误，附属也不会回退剪贴板兜底。历次实机验证都在 `allowCommands=1` 的存档完成，没有覆盖这个场景。
2. **兜底通道只有世界宿主自己执行时可用**。剪贴板里的命令指向本机文件，而 `/todo import` 在服务端按服务端的游戏目录解析路径。专用服和局域网客机粘贴执行会得到「文件不存在」，这些场景目前没有可用链路；兜底文案「未检测到待办列表主模组」对专用服也不准确。
3. **JEI 版本区间**：`fabric.mod.json` 声明 `jei >=15.38.0`（`addRecipeButtonFactory` 的起点版本），实机只验证过 15.75.0.243。
4. **tag 多候选**：按配方界面所见的变体记录（JEI 对 tag 输入会轮换显示候选物品，生成时取点击瞬间所见）。根治需要主模组支持 tag 级收集触发器，已在主仓库 TODO 计划中。
5. **单条配方粒度**：只生成目标物与直接材料，不展开深层材料。
6. **仅个人任务**：受导入格式 v1 限制。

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

## 10. 构建与工具链

- 工具链：fabric-loom 1.17.20 + Gradle 9.8.0，与 JEI 1.20.1 分支同款。JEI 15.75.x 的模块元数据由 loom 1.17.20 构建，旧版 loom 消费会报 "Mod was built with a newer version of Loom"。
- JVM：loom 1.17.20 要求 Gradle 本体跑在 JDK 21+；模组字节码仍是 Java 17，由 toolchain 指定（`org.gradle.java.installations.paths`）。构建入口 `.\build-local-17.bat build`，脚本内把 `JAVA_HOME` 设为 JDK 21。
- 依赖：`modCompileOnly` 引 `jei-1.20.1-common-api`，`modRuntimeOnly` 引 `jei-1.20.1-fabric`（dev 运行期带完整 JEI 便于调试），版本取 `gradle.properties` 的 `jei_version`，仓库为 maven.blamejared.com。主模组不在编译依赖里。
- mixin：`loom { mixin { useLegacyMixinAp = true } }` 必须显式开启——loom 1.17 起默认关闭，不开启就不生成 refmap，运行期解析失败。注入目标的描述符必须与实际方法一致：`KeyboardHandler.keyPress` 实为 `(JIIII)V` 五参，写成 `(JIII)V` 会导致 refmap 映射失败、运行期崩溃。
- 实机环境：实例需要 JEI ≥ 15.38 并带上 `mezz_config`（JEI 15.75 的硬依赖）；maven 缓存里的 JEI jar 是未处理的模板形态，运行时 jar 要取 Modrinth Release。
- 已知可移植性问题：`gradle.properties` 与 `build-local-17.bat` 写死了本机 JDK 路径（待办见 `TODO.md`）。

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
