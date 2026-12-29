# Changelog (English)

All notable changes to this project will be documented in this file.

Date format: `YYYY-MM-DD`

## [Unreleased]

### New Features

- **Minecraft 1.21.1 support**: Fabric, Forge and NeoForge; requires JEI 19.52.0 or later (Java 21).
- **One-click task generation**: click the book-icon button on JEI's recipe screen to turn a recipe into todoList collect tasks — the output becomes a parent task and each direct ingredient becomes a sub-task, all using "collect" triggers that complete automatically once you have enough. Works with recipes from any mod; at most 500 tasks per click.
- **Adjust quantity while hovering**: with the mouse on the button, use the scroll wheel, the up/down arrow keys or the number keys to set how many times to craft the recipe (1 to 99,999,999). The quantity is shown in the tooltip, and the scroll wheel does not scroll JEI's recipe list while hovering.
- **Tags and item variants**: when an ingredient is a tag input (such as "any planks" in the chest recipe), the task targets the item tag so collecting any kind of plank makes progress; items with NBT / data components (potions, enchanted books, …) are recorded as the exact variant shown in the recipe, and only that variant counts.
- **Network packet import**: with todoList 1.4.4 or later installed, tasks are imported directly through the import network packet; works in singleplayer, on LAN and on dedicated servers, with no OP permission required.
- **File + command fallback**: when todoList is missing or too old, the button still works — the add-on writes `config/jei_todolist/import.json` and copies the `/todo import` command to the clipboard (it runs automatically in singleplayer or as the LAN host when command permission is available).

### Other

- **Client-side only**: install it in the client's `mods` folder; servers do not need it.
- **Bilingual UI**: interface text is available in Simplified Chinese and English.
- **Mod icon**: a dedicated icon is shown in the mod list and on the platform pages.
