# JEI for todoList (`jei_todolist`)

[简体中文](README.md) | **English**

A JEI add-on for [todoList](https://github.com/spacehouse/todoList): one button on JEI's recipe screen turns the output and ingredients of a recipe into todoList collect tasks.

> **This branch `26.4.x`**: Minecraft 26.4 / 26.4.1 · Fabric and NeoForge · JEI 32.5.0+ · Java 25
> Version 1.0.0, not released yet. Other Minecraft versions live in branches with the same name; see "Supported versions" below.

## Features

- **One-click task generation**: works with recipes from any mod, not just vanilla. The output becomes a parent task and each direct ingredient becomes a sub-task. All of them are "collect" triggers that complete on their own once you have enough.
- **Adjust the quantity while hovering**: with the mouse on the button, use the scroll wheel, the up/down arrow keys or the number keys to set how many times to craft the recipe. No extra screen is needed.
- **Tags and variants**: when an ingredient is a tag input (the planks in the chest recipe, for example), the task targets the item tag, so any kind of plank counts. Items with NBT / data components (potions, enchanted books, …) are recorded as the specific variant shown.
- **Automatic import**: with the todoList mod installed, tasks are sent through its import network packet, which works in singleplayer, on LAN and on dedicated servers and needs no OP permissions.
- **Works without todoList too**: if the todoList mod is missing or too old, the button still works and falls back to writing a file and copying the import command.

## Screenshots

The screenshots below were taken on 26.4 / Fabric with the game language set to Chinese. They were captured between December 24 and 26, when vanilla renders chests as wrapped presents. In English the tooltip reads "Generate todoList tasks" and "Target quantity N (adjust via scroll wheel, up/down arrows, number keys)", and the HUD rows read "Collect Chest ×2" and "Collect Any Planks ×16".

**① Hover the button**: the tooltip shows the button name on the first line and the current quantity on the second (1 by default)

![The generate button on JEI's recipe screen and its tooltip](docs/images/usage-1-hover.png)

**② Keep hovering and scroll up one notch**: the quantity becomes 2

![The tooltip after adjusting the quantity](docs/images/usage-2-quantity.png)

**③ Click the button**: the tasks are imported into todoList right away, and the HUD in the top-right corner shows the parent task "Collect Chest ×2" with the sub-task "Collect Any Planks ×16". Nothing pops up on success; the refreshed HUD is the feedback

![The generated tasks in the HUD](docs/images/usage-3-hud.png)

## Installation

### Requirements

Loader versions are the ones used in the in-game test environments; older versions are untested.

| Requirement | Version | Notes |
|---|---|---|
| Minecraft | 26.4 / 26.4.1 | |
| Fabric | Fabric Loader 0.19.5+, Fabric API 0.170.1+26.4.1 | |
| NeoForge | 26.4 / 26.4.1 (tested with 26.4.0.34-beta / 26.4.1.5-beta; declared range 26.4+) | |
| JEI | 32.5.0+ | Required. The recipe button API has been available since the first JEI release on this line; tested with 32.5.0.18 |
| todoList | The build for this Minecraft version | Optional but strongly recommended. Automatic import needs a todoList build that includes the task-import network packet (1.4.4 or later on the 1.20.1 line; use the latest build for this Minecraft version on other lines). If it is missing or too old, the add-on falls back to file + command |

This add-on is **client-side only**: put it in the client's `mods` folder. Servers do not need it (they only need todoList and JEI as desired).

### Steps

1. Get the jar that matches this branch's Minecraft version and loader (not released yet, so build it yourself; see "Building from source" below): `jei-for-todolist-fabric-26.4.1-1.0.0.jar` or `jei-for-todolist-neoforge-26.4.1-1.0.0.jar`; for the 26.4 target replace `26.4.1` in the file name with `26.4`.
2. Put the add-on jar, JEI (with its dependencies) and the todoList mod into the `mods` folder.
3. Launch the game, open the recipe screen of any item in JEI, and check that a book icon appears to the right of the output slot.

## Usage

1. **Open the recipe screen**: hover over an item in JEI's item list and press `R` (JEI's default recipe key).
2. **Find the button**: a book-icon button sits to the right of the output slot in the recipe layout. Hovering it shows a two-line tooltip: "Generate todoList tasks" and "Target quantity N".
3. **Adjust the quantity** (optional; N = 1 by default): keep hovering and use any of the following.

   | Input | Effect |
   |---|---|
   | Scroll wheel | +1 per notch up, −1 per notch down |
   | `↑` / `↓` | ±1; hold to repeat |
   | Number keys `0`–`9` (main row and numpad) | Type the quantity directly: digits pressed within 1.5 seconds are concatenated (`1` then `6` gives 16); `0` is treated as 1 |

   - N means "craft this recipe N times": output count = yield per craft × N, ingredient count = consumed per craft × N.
   - Range: 1 to 99,999,999. Moving the mouse away for more than 0.3 seconds and coming back resets N to 1.
   - While hovering, the scroll wheel does not scroll JEI's recipe list.

4. **Click the button**: the tasks are imported into the todoList **personal project that is currently active**. Press `K` (the default todoList key) to open the todo screen and view, edit or delete them; todoList's `J` / `H` keys toggle the HUD.

## What gets generated

Example: the chest recipe with N = 2.

```text
Collect Chest ×2           ← parent task: the recipe output (1 per craft × 2)
└─ Collect Any Planks ×16   ← sub-task: direct ingredient (8 per craft × 2)
```

- **Output**: the first item in the recipe's output slot becomes the parent task.
- **Ingredients**: each input slot's item becomes one sub-task; the same item across several slots is merged into one sub-task with the amounts added up.
- **Tag inputs** (the planks in the chest recipe): the target is the item tag (for example `#minecraft:planks`), so collecting any kind of plank makes progress. The HUD shows it as "Any Planks".
- **Items with NBT / data components** (potions, enchanted books, …): recorded as the exact variant shown in the recipe; only that variant makes progress.
- **One level only**: only direct ingredients are used, and ingredients of ingredients are not expanded. At most 500 tasks are generated per click.
- **Personal tasks only**: tasks go to the personal project that is currently active; if the active project is not a personal project, they go to the default personal project.
- Recipes without an output item cannot be generated; the add-on shows "This recipe has no output item."

The import JSON fields and the title markup are documented in `docs/in-progress/feat-jei-addon.md` §6 (in Chinese).

## Import channels and fallbacks

On click, the add-on uses the first of these channels that is available:

| Situation | Behaviour |
|---|---|
| todoList is installed and includes the import network packet | **Import network packet**. Works in singleplayer, on LAN and on dedicated servers; command permissions are not checked, so every player can import their own personal tasks |
| todoList is installed but too old to have the import network packet | Writes `config/jei_todolist/import.json`. In singleplayer, or as the LAN host, the add-on runs `/todo import "<path>"` automatically (command permission required); otherwise the command is copied to the clipboard with a notification |
| todoList is not installed | Writes `config/jei_todolist/import.json` and copies the import command to the clipboard with a notification. The command can only be pasted once the mod is installed (command permission required, and `import.json` must be on the machine that runs the command) |

### Notifications you may see

Nothing is shown on success. The following situations show a system notification in the top-right corner:

| Notification | Cause and what to do |
|---|---|
| Generated N tasks / No usable todoList import channel; import command copied to clipboard | The file fallback was used. Paste the command from the clipboard into chat once the todoList mod is installed |
| This recipe has no output item. | The recipe has no output, so nothing can be generated |
| Failed to write import file: <error> | `config/jei_todolist/import.json` could not be written; check disk space and folder permissions |
| Import failed: Target project not found / Target is not a personal project / No permission to write to that personal project | The server rejected the import target; switch to a personal project you own and try again |
| Import failed: Task validation failed / Import parsing failed / Invalid request | The todoList mod rejected the generated tasks; please open an issue with the log attached |
| Import failed: Storage write failed / Storage is under maintenance, try again later | todoList storage is temporarily unavailable; try again later |

## Supported versions

Each Minecraft version has its own branch with the same name; features and usage are identical across them. This branch: **`26.4.x`**. The branch list is in the [GitHub repository](https://github.com/spacehouse/jei-for-todoList).

| Branch | Minecraft | Loaders | JEI (minimum / tested) | Java |
|---|---|---|---|---|
| `1.20.1` | 1.20.1 | Fabric and Forge | 15.38.0 / 15.75.0.243 (Fabric) / .244 (Forge) | 17 |
| `1.21.1` | 1.21.1 | Fabric, Forge and NeoForge | 19.52.0 / 19.76.1.484 | 21 |
| `1.21.9-1.21.11` | 1.21.11 only | Fabric and NeoForge | 27.3.0 / 27.55.0.122 | 21 |
| `26.1.x` | 26.1.2 only | Fabric and NeoForge | 29.54.0 / 29.54.0.123 | 25 |
| `26.2` | 26.2 | Fabric and NeoForge | 30.48.0 / 30.48.0.244 | 25 |
| `26.3` | 26.3 | Fabric and NeoForge | 31.25.0 / 31.25.0.136 | 25 |
| **`26.4.x`** | 26.4 / 26.4.1 | Fabric and NeoForge | 32.5.0 / 32.5.0.18 | 25 |

- On 1.21.1, NeoForge 21.1.238 or later is needed (a requirement of JEI 19.76).
- Unsupported versions: MC 1.20.2–1.20.6 and 1.21.2–1.21.10 (JEI is no longer updated there and has no recipe button API); MC 1.21.9 / 1.21.10 (same); MC 26.1 / 26.1.1 (JEI's dependencies only support 26.1.2).
- No EMI support.

## Building from source

### Requirements

- JDK 25. Gradle and the compiler share JDK 25; the script reads `JAVA_25_HOME` first.
- The common dev jar of the todoList mod (the compile-time dependency for `ClientImportSupport` and other public classes): by default the newest `todolist-common-*-dev.jar` under `../todoList/common/build/devlibs` is used; override it with `-Ptodolist_api_jar=<jar>`. This API is byte-identical across the mod's version branches, so any branch's dev jar works.
- A local JEI jar (JEI for the 26.4 line is not published to a maven repository): put it in the `jei_devlibs/` directory, or pass `-Pjei_api_jar=<jar>` / `-Pjei_devlibs=<dir>`; use `jei-26.4-fabric-*.jar`.

### Commands

```bat
.\build-local-26x.bat 26.4.1 build
```

For the 26.4 target, replace `26.4.1` in the command with `26.4`.

Offline self-test only (the task JSON builder logic, 7 cases, no game required):

```bat
.\build-local-26x.bat 26.4.1 :common:check
```

Artifacts:

- `fabric/build/libs/jei-for-todolist-fabric-<26.4 or 26.4.1>-<version>.jar`
- `neoforge/build/libs/jei-for-todolist-neoforge-<26.4 or 26.4.1>-<version>.jar`

Add `--offline` when the dependencies are already cached.

## Documentation

The documents below are written in Chinese.

- [TODO.md](TODO.md): task overview (in progress / pending sync / planned / done / dropped)
- [ROADMAP.md](ROADMAP.md): version matrix, roadmap, test coverage and open questions
- [docs/](docs/README.md): the as-built design document `docs/in-progress/feat-jei-addon.md` (interaction spec, generation rules, delivery channels, rejected approaches, build notes, porting notes per version line (§12))
- The main repository [todoList](https://github.com/spacehouse/todoList): the add-on's review notes and round-by-round in-game test records are in the main repo's `docs/in-progress/feat-jei-addon.md`

## License

MIT, see [LICENSE](LICENSE).
