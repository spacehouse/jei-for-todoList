# docs 目录索引

> `docs/` 按状态分类存放，目录口径与根目录 `TODO.md` 的分区（进行中 / 待同步 / 计划中 / 已完成 / 已废弃）对应，每份文档标注其对应的 TODO 条目，约定与主仓库 `todoList/docs/` 一致。
> 文档正文内的「状态：」行以文档自身为准；本索引记录整理时点（2026-12-27）的核对结论。
> 附属的立项评审、方案决策与逐轮实机验证过程记录在**主仓库** `todoList` 的 `docs/in-progress/feat-jei-addon.md`；本仓库 `docs/` 存放附属自身的现行设计与后续文档。
> 版本矩阵与推进路线在根目录 `ROADMAP.md`，与 `TODO.md` 一样不按状态分类。
> 安装、操作、生成规则与兜底通道的使用说明在根目录 `README.md`。

## 目录结构

```text
docs/
├── README.md        ← 本索引
├── images/          ← 根目录 README 引用的截图（各分支放本线的实机截图裁剪，文件同名；英文版 README 用同名加 -en 后缀的英文界面截图）
├── completed/       ← 已完成（对应 TODO「已完成」区）——暂无
├── in-progress/     ← 进行中（对应 TODO「进行中」区）
├── planned/         ← 计划中（对应 TODO「计划中」区）——暂无独立文档
├── guides/          ← 指南与流程（长期有效，不对应单一状态）——暂无
├── deprecated/      ← 已废弃（对应 TODO「已废弃」区）——暂无
└── examples/        ← 文档配套示例——暂无
```

标注「暂无」的目录目前没有文档。Git 不跟踪空目录，所以这些目录在仓库里实际不存在，首份文档落位时再创建。

## completed/（已完成）

暂无。MVP 尚未发布，各轮已验证的增量记在 `TODO.md`「已完成」区。

## in-progress/（进行中）

- `feat-jei-addon.md`：JEI 配方界面「生成待办列表任务」MVP 的现行设计（as-built）——源码结构、调用链、交互定稿、生成规则、投递通道、已知限制、已排除的技术路线、构建要点。对应 TODO「进行中」区的 MVP 条目。

## planned/（计划中）

TODO「计划中」区的条目均未立项独立设计文档，进入设计前必须先过需求准入三问（见 `TODO.md` 维护约定）。准入评审模板沿用主仓库的 `requirement-review-template.md`，本仓库不另存副本；附属 / 外部集成类需求的「投入上限」按附属项目独立核算（模板「使用约定」第 4 条）。

## guides/（指南与流程）

暂无。使用说明见根目录 `README.md`；构建入口与工具链要点见 `in-progress/feat-jei-addon.md` §10，多版本移植适配见 §12。

## deprecated/（已废弃）

暂无需求级条目。实现过程中被证伪或取代的技术路线见 `in-progress/feat-jei-addon.md` §9。

## 关联的主仓库文档

| 文档 | 内容 | 在本仓库中的用途 |
| --- | --- | --- |
| [`in-progress/feat-jei-addon.md`](https://github.com/spacehouse/todoList/blob/1.20.1/docs/in-progress/feat-jei-addon.md) | 附属的立项评审（需求准入三问）、方案决策、逐轮实机验证过程记录 | 过程记录的权威出处；本仓库同名文档只记现行设计 |
| [`completed/feat-task-import-format.md`](https://github.com/spacehouse/todoList/blob/1.20.1/docs/completed/feat-task-import-format.md) | 任务批量导入格式 JSON（v1 契约，2026-11-29 扩展 v2 团队作用域），`/todo import` 命令 | 本附属的落库契约 |
| [`in-progress/feat-task-import-network-packet.md`](https://github.com/spacehouse/todoList/blob/1.20.1/docs/in-progress/feat-task-import-network-packet.md) | 任务导入网络包：通道、请求 / 回执负载、权限语义、客户端 API | 附属投递通道的实现目标（`in-progress/feat-jei-addon.md` §7.1） |
| [`in-progress/feat-team-task-import.md`](https://github.com/spacehouse/todoList/blob/1.20.1/docs/in-progress/feat-team-task-import.md) | 团队项目任务导入（格式 v2，`scope: "team"` + 项目选择器） | 团队作用域切片的前提 |
| [`in-progress/feat-trigger-target-tag-and-variant.md`](https://github.com/spacehouse/todoList/blob/1.20.1/docs/in-progress/feat-trigger-target-tag-and-variant.md) | 触发器目标支持物品标签与带 NBT 的变体（`#tag`、`id{nbt}`） | tag 级目标切片的前提 |
| [`completed/feat-material-task-generation.md`](https://github.com/spacehouse/todoList/blob/1.20.1/docs/completed/feat-material-task-generation.md) §0 | 材料反推冻结结论与资产交接 | E11 同物品合并、E12 一律收集语义的出处；§10 遗留问题 1 是去重切片的前提 |
| [`planned/requirement-review-template.md`](https://github.com/spacehouse/todoList/blob/1.20.1/docs/planned/requirement-review-template.md) | 需求准入三问评审模板 | 本仓库计划中条目的准入评审 |
| [`deprecated/feat-trigger-credit-allocation.md`](https://github.com/spacehouse/todoList/blob/1.20.1/docs/deprecated/feat-trigger-credit-allocation.md) §0 | Phase Z 教训 | 需求准入三问的立项动机 |

## 维护约定

- 新增设计文档时：先按状态放入对应目录（评审中放 planned/，开发中放 in-progress/，完成放 completed/），再在本索引对应区补一行，并确认 TODO 对应条目已链接新路径。
- 文档状态流转（计划中 → 进行中 → 已完成 / 已废弃）时，先 `git mv` 移动到对应目录，再更新文档头部「状态：」行与本索引分区。
- 引用文档路径时一律写完整分类路径（如 `docs/in-progress/feat-*.md`），不要写裸 `docs/feat-*.md`。
- 本索引与 TODO.md 分区口径一一对应；TODO 中无对应条目的横切文档（指南 / 模板 / 留档）单列说明。
- 引用主仓库文档时写「主仓库 `todoList` + 完整分类路径」；需要可点击的链接时用带分支名的 GitHub 地址（主仓库默认分支为 `1.20.1`）。
- 附属的代码或行为变化后，现行设计文档（`in-progress/feat-jei-addon.md`）须同步更新；逐轮验证的过程记录仍追加在主仓库文档。
- 根目录 `README.md` 引用的截图统一放在 `images/`，文件名不带版本号；各分支提交本线的实机截图，替换时保持文件名不变。
- 英文版 `README_EN.md` 引用的截图为同名加 `-en` 后缀的文件，取本线英文界面的实机截图裁剪。
