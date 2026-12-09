---
name: mod-feature-testing
description: Creating tests for every feature implemented in a Minecraft 1.12.2 (Forge/Cleanroom) mod or addon, covering blocks, items, entities, recipes, tile entities, GUIs, network messages, capabilities, config, commands, mixins, and compat integrations. Use whenever the user finishes or adds a block, item, entity, recipe, mixin, packet, or addon integration and wants tests, a test plan, a QA checklist, a test matrix, or verification that it works, or says things like "test everything I implemented", "write tests for each item", or "make sure nothing broke", even if they do not say "unit test".
---

# Test every implemented feature (Minecraft 1.12.2 mods)

Goal: every feature the mod implements gets at least one test at the right layer, tracked in a test matrix, with an honest report of what was actually run.

"Feature" means each implemented block, item, entity, recipe, tile entity, GUI/container, network message, capability, config option, command, world-gen piece, mixin, and addon integration.

## Core rules

1. **One row per feature, one test class per feature.** No feature is "covered" by a vague shared test.
2. **Pick the cheapest layer that can catch the bug** (see the layer table). Most 1.12.2 logic can be tested without launching the game if it is kept out of Minecraft classes.
3. **Never claim a test passed unless it was run.** If Gradle, the game, or a server cannot run in this environment, say so and hand over the exact commands plus a manual checklist.
4. **A test must be able to fail.** Before trusting a new test, confirm what would make it fail (briefly break the behavior, or reason through it). Tests that only assert "the code ran" are not tests.
5. **Do not mock Minecraft heavily.** If a class needs the game bootstrap just to be constructed, extract the logic into a plain Java class and test that (see "Design for testability").
6. Verify versions and coordinates (JUnit, Gradle plugin) before writing them into build files; do not invent them.

## Workflow

1. **Inventory the features.**
   - Run `python scripts/feature_inventory.py <project-root>` (add `--out docs/test-matrix.md` to save it). It finds registry names in the Java sources and checks the matching blockstate, model, texture, lang key, recipe, and loot table.
   - The script is heuristic. Complete the list by reading the code for what regex misses: entities, tile entities, GUIs, packets, capabilities, commands, config, mixins, optional-mod integrations. If the project uses git, use the history or diff to find recently added features when the user wants only new work covered.
2. **Write or update the test matrix** (`docs/test-matrix.md` unless the user prefers another place): feature, kind, test IDs, layer, status.
3. **Write the tests** for each row using the checklists and templates in `references/test-templates.md`.
4. **Run what can be run**: `./gradlew test`, the asset checks, and a dedicated-server smoke test. Record the real results.
5. **Report** the matrix with a status per row: passed (run), failed (with the error), manual (needs the game; checklist provided), or not covered (with the reason).

## Test layers

| Layer | Needs the game? | Good for |
|---|---|---|
| **Unit** (JUnit on plain Java) | No | calculations, state machines, recipe-like logic, serialization to `ByteBuf`/`NBTTagCompound` when the classes allow it, config validation |
| **Asset/data** (JUnit reading `src/main/resources`) | No | JSON parses, blockstate/model/texture references resolve, lang keys exist, recipes reference real items, `mcmod.info` is valid |
| **Server smoke** (`runServer`) | Server only | mod loads, registries fill, no client class on the server, mixins apply, no startup exceptions |
| **In-game** (`runClient` + a dev-only test command) | Yes | right-click behavior, placement/breaking, drops, tile entity ticking, entity spawning, GUI/container flow |
| **Manual checklist** | Yes | rendering, sounds, animations, anything visual or auditory |

## Per-kind checklist (minimum tests)

- **Block**: registered with the expected name; has `ItemBlock`; blockstate, model, texture, and lang key exist; loot table or drops correct; hardness/harvest level; right-click behavior; correct render layer if transparent. If it has a tile entity, see the tile entity row.
- **Item**: registered; model, texture, and lang exist; use/right-click behavior; stack size and durability; creative tab; NBT handling if any.
- **Tile entity**: NBT write then read gives the same state; ticking changes state as expected; sync packet content if it has one.
- **Entity**: registered with a valid ID; attributes; spawn works on the server; render is registered client-side only.
- **Recipe / loot table**: JSON parses; ingredients and outputs exist; counts correct; no duplicate or conflicting recipe.
- **Network message**: `toBytes` then `fromBytes` round-trips every field; handler schedules world access on the main thread; works on the right side only.
- **Capability**: serialization round-trip; attach/detach; data survives player death/clone if intended.
- **Config**: defaults valid; bounds enforced; changes applied after reload.
- **Command**: arguments parsed; permission level; error messages for bad input.
- **Container / GUI logic**: slot rules and shift-click behavior (`transferStackInSlot`) tested if extracted; the visuals go in the manual checklist.
- **Mixin**: the config is listed and loaded, the target exists, the injection applies (no apply-failure lines in the log), and the changed behavior is exercised in-game.
- **Addon integration**: works with and without the optional mod; classes that reference the other mod are only loaded behind `Loader.isModLoaded`; recipes and APIs referenced from the other mod exist.

## Design for testability

When writing or refactoring code, keep decisions in plain Java classes (calculators, state holders, serializers) and keep the Minecraft-facing class thin (the "humble object" pattern). Then the logic gets fast unit tests, and only the thin glue needs in-game checks. Suggest this refactor only where it clearly pays off and keep changes small.

## Naming and layout

- Tests under `src/test/java/<package>/`, one class per feature: `RubyBlockTest`, `EnergyCapabilityTest`.
- Test method names state behavior: `rightClick_withFullBucket_fillsTank`.
- Put shared helpers in `src/test/java/<package>/support/`.
- Keep the matrix file in sync every time a feature is added or removed.

## Final answer format

Give the matrix (feature, test IDs, layer, status), the exact commands used to run things, what was not run and why, and the next manual steps. Keep it short and factual.
