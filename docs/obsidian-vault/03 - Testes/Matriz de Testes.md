---
tags:
  - testes
  - matriz
---
# Matriz de Testes

A fonte canônica da matriz no repositório é `docs/test-matrix.md`.

## Regras
- **1 linha por feature, 1 classe de teste por feature.**
- **Camadas:**
  - `Unit`: lógica Java pura (ex: `ClipboardDataTest`).
  - `Asset/data`: JSONs, modelos, receitas, texturas, `.lang` e `mcmod.info` (`AssetJsonTest`).
  - `Server smoke`: `./gradlew runServer` (verifica registries e ausência de classes client no servidor).
  - `In-game`: `./gradlew runClient` + [[Checklist Manual In-Game]].

## Estado Atual (`./gradlew build`: 36/36 passaram + `reobfJar` OK)
- `ClipboardDataTest`: **Passou (5/5)** — `src/test/java/com/leal/tasknote/common/data/ClipboardDataTest.java`.
- `ClipboardNbtTest`: **Passou (3/3)** — `src/test/java/com/leal/tasknote/common/data/ClipboardNbtTest.java`.
- `ClipboardViewHelperTest`: **Passou (3/3)** — `src/test/java/com/leal/tasknote/common/data/ClipboardViewHelperTest.java`.
- `InventoryCounterTest`: **Passou (6/6)** — `src/test/java/com/leal/tasknote/common/util/InventoryCounterTest.java`.
- `ClipboardLocatorTest`: **Passou (3/3)** — `src/test/java/com/leal/tasknote/common/util/ClipboardLocatorTest.java`.
- `CPacketToggleTaskTest`: **Passou (3/3)** — `src/test/java/com/leal/tasknote/common/network/CPacketToggleTaskTest.java`.
- `CPacketImportJeiRecipeTest`: **Passou (3/3)** — `src/test/java/com/leal/tasknote/common/network/CPacketImportJeiRecipeTest.java`.
- `JeiIntegrationTest`: **Passou (3/3)** — `src/test/java/com/leal/tasknote/integration/jei/JeiIntegrationTest.java`.
- `BaublesCompatTest`: **Passou (2/2)** — `src/test/java/com/leal/tasknote/integration/baubles/BaublesCompatTest.java`.
- `CPacketSyncClipboardTest`: **Passou (1/1)** — `src/test/java/com/leal/tasknote/common/network/CPacketSyncClipboardTest.java`.
- `TaskNoteConfigTest`: **Passou (2/2)** — `src/test/java/com/leal/tasknote/config/TaskNoteConfigTest.java`.
- `AssetJsonTest`: **Passou (2/2)** — `src/test/java/com/leal/tasknote/AssetJsonTest.java` (inclui paridade EN/PT-BR).
- Todas as features do `SPEC.md` estão implementadas e compiladas em `build/libs/tasknote-1.0.0.jar`; próximo passo é a validação visual em jogo via [[Checklist Manual In-Game]].

Ver [[Como Rodar Testes e Build]] | [[00 - Home]].
