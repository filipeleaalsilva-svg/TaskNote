<p align="center">
  <img src="src/main/resources/assets/tasknote/logo.png" alt="TaskNote Logo" width="240" />
</p>

<h1 align="center">TaskNote</h1>

<p align="center">
  Checklists, multi-page to-do tasks with subtasks, pinnable HUD overlay, and JEI recipe import for <strong>Minecraft 1.12.2 (Forge)</strong>.
</p>

<p align="center">
  <strong>English</strong> | <a href="README.pt-br.md">Português (BR)</a>
</p>

---

## Features

- **Standalone Item with NBT Persistence:** Each **Task Clipboard** (`tasknote:clipboard`) stores its own pages, tasks, and settings inside the `ItemStack` NBT — store them in chests, organize by topic, or hand them to other players in multiplayer.
- **Multiple Pages & Subtasks:** Create, rename, and delete tabs within a single clipboard, group goals with collapsible subtasks, and filter or clear completed entries.
- **Real-Time Item Counter:** Item-linked tasks display live `current/required` progress across your main inventory, offhand, **Shulker Boxes**, and modded **backpacks** (`IItemHandler`), with an optional `AutoCheck` toggle (`[A]`).
- **Minimalist & Interactive HUD:** Pin any page on screen while the clipboard is in your inventory (or *Baubles* slot). Drag and resize it with the visual editor (`HUD`) and toggle checkboxes directly while chat is open or by holding `Left Alt`.
- **Optional JEI Integration:**
  - Click the **`+T`** button directly on JEI recipe views or press **`C`** over items/recipes to import grouped ingredients.
  - Adjust the recipe multiplier (`1x`, `2x`, `4x`...) and click **`E`** on any ingredient to expand sub-recipes on demand while merging duplicate raw materials.
- **Optional Baubles Integration:** Equip the clipboard as a *Trinket*, keep the HUD active, and open it anytime via keybind.

---

## Crafting (Survival)

Shaped recipe (`minecraft:writable_book`, `minecraft:iron_ingot`, `stickWood`, `plankWood`, and `dyeBlue`):

```text
[S] [I] [S]   S = Stick (OreDict: stickWood) | I = Iron Ingot (minecraft:iron_ingot)
[W] [B] [W]   B = Book and Quill (minecraft:writable_book)
[W] [D] [W]   W = Wooden Planks (OreDict: plankWood) | D = Blue Dye (OreDict: dyeBlue)
```

---

## Default Keybinds (Configurable)

| Action | Default Key |
|---|---|
| Open Clipboard from Inventory / Baubles | `N` |
| Toggle Pinned HUD | `H` |
| Direct HUD Click Modifier | `Left Alt` |
| Import JEI Recipe to Clipboard | `C` |

---

## Requirements & Build

- **Minecraft:** `1.12.2`
- **Minecraft Forge:** `14.23.5.2859+` (`14.23.5.2860`)
- **Java:** JDK `8` (`1.8`)
- **Optional Mods:** `JEI` (`4.16.1+`) and `Baubles`

```bash
# Run unit tests and asset validation (JUnit 5)
./gradlew test

# Build reobfuscated JAR into build/libs/
./gradlew build

# Launch development client or dedicated server
./gradlew runClient
./gradlew runServer
```

---

## Changelog

- [CHANGELOG.md](CHANGELOG.md) — Release history and version notes
