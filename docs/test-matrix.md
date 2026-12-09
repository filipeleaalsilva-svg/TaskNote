# Matriz de Testes — TaskNote (Minecraft 1.12.2)

> Gerada a partir de [SPEC.md](../SPEC.md).  
> **Estado atual do projeto:** Todas as 5 etapas de código do `SPEC.md` implementadas (Base Forge 1.12.2 + `GuiClipboard` + `Keybinds` + `InventoryCounter` + `HudClipboardOverlay` + `GuiHudEditor` + `CPacketToggleTask` + Integração JEI + Integração Baubles). Última execução (`./gradlew build`): **36 testes executados, 0 falhas, 0 erros, 0 pulados** e `build/libs/tasknote-1.0.0.jar` gerado (`reobfJar`).

## 1. Matriz de Features e Camadas de Teste

| Feature | Tipo | Classe de Teste Planejada | Casos de Teste / IDs | Camada | Status |
|---|---|---|---|---|---|
| `ItemClipboard` | Item | `ItemClipboardTest` + `AssetJsonTest` | `clipboard_stackSizeIsOne`, `clipboard_modelAndTextureExist`, `clipboard_langKeyExists`, `clipboard_rightClickOpensGui` | Asset/data + In-game | Parcial (`AssetJsonTest` 2/2 passou; falta in-game) |
| Receita do Clipboard | Recipe | `ClipboardRecipeTest` | `recipe_jsonParses`, `recipe_ingredientsAndOutputExist`, `recipe_craftsIn3x3Grid` | Asset/data + In-game | Parcial (`AssetJsonTest` passou; falta in-game) |
| `ClipboardData` (Modelo de Dados) | Plain Logic | `ClipboardDataTest` | `addPage_enforcesMaxPagesLimit`, `addTask_enforcesMaxTasksLimit`, `addSubtask_enforcesMaxSubtasksLimit`, `multiplier_scalesSubtaskRequiredCount`, `clearCompleted_removesOnlyCheckedTasksAndSubtasks` | Unit | Passou (5/5) |
| Serialização NBT (`ClipboardNbt`) | NBT / Data | `ClipboardNbtTest` | `nbtRoundTrip_preservesPagesTasksAndSubtasks`, `nbtRead_handlesNullSafelyWithDefaultPage`, `nbtWrite_truncatesOverlongTitles` | Unit | Passou (3/3) |
| `CPacketSyncClipboard` | Network Message | `CPacketSyncClipboardTest` | `roundTrip_keepsLocationAndNbtPayload`, `handler_rejectsNonClipboardSlot`, `handler_runsOnMainThread` | Unit + Server smoke | Parcial (`CPacketSyncClipboardTest` 1/1 passou; falta server smoke) |
| `CPacketToggleTask` | Network Message | `CPacketToggleTaskTest` | `roundTrip_keepsTaskIdPageIdAndState`, `applyTaskToggle_togglesOnlyTargetAndDisablesAutoCheck`, `applyTaskToggle_ignoresInvalidIds` | Unit + Server smoke | Passou (3/3 unitários; falta server smoke) |
| `CPacketImportJeiRecipe` | Network Message | `CPacketImportJeiRecipeTest` | `roundTrip_keepsOutputAndIngredients`, `applyImportToData_appendsTaskToActivePageAndEnforcesTaskLimit`, `packet_clampsOversizedIngredientsPayload` | Unit + Server smoke | Passou (3/3 unitários; falta server smoke) |
| `ClipboardLocator` | Plain Logic / Util | `ClipboardLocatorTest` | `locator_prefersMainHandOverOffhandAndInventory`, `locator_findsPinnedClipboardByPriority`, `locator_returnsNullWhenAbsent` | Unit | Passou (3/3) |
| `InventoryCounter` | Capability / Util | `InventoryCounterTest` | `count_sumsMainAndOffhandStacks`, `count_readsShulkerBoxNbtWhenEnabled`, `count_readsIItemHandlerBackpacksAndAvoidsDoubleCountingNbt`, `count_respectsRecursionDepthLimit`, `count_matchesMetadataWildcardAndCustomNbt`, `autoCheck_marksRowCheckedOnlyWhenInventoryMeetsEffectiveRequirement` | Unit + In-game | Passou (6/6 unitários; falta validação manual in-game) |
| `TaskNoteConfig` | Config | `TaskNoteConfigTest` | `config_defaultsAreValid`, `config_hudScaleAndOpacityInRange` | Unit | Passou (2/2) |
| Lógica da UI (`ClipboardViewHelper`) | Plain Logic / GUI | `ClipboardViewHelperTest` | `buildVisibleRows_respectsShowCompletedAndExpandedFlags`, `removeRow_removesSubtaskOrParentCleanly`, `togglePinActivePage_switchesBetweenPagesAndUnpins` | Unit | Passou (3/3) |
| `GuiClipboard` & `Keybinds` | GUI / Input | `AssetJsonTest` (chaves `.lang`) | Renderização da prancheta, abas, filtros, multiplicador, atalhos `N` e `H` | Asset/data + Manual checklist | Implementado (`AssetJsonTest` 2/2 passou; falta validação visual in-game) |
| `HudClipboardOverlay` & `GuiHudEditor` | HUD / Overlay | `AssetJsonTest` (chaves `.lang`) | Visibilidade só com item no inventário, arrastar/redimensionar, clique via chat/tecla modificadora | Asset/data + Manual checklist | Implementado (`AssetJsonTest` 2/2 passou; falta validação visual in-game) |
| Integração JEI (`TaskNoteJeiPlugin`) | Addon Integration | `JeiIntegrationTest` | `recipeExtractor_groupsIdenticalIngredientsIgnoringStackCountField`, `expandRecipeIntoTask_scalesBatchesAndMergesDuplicateMaterials`, `jeiBridge_reportsUnavailableCleanlyWhenModNotLoaded` | Unit + Server smoke + Manual | Passou (3/3 unitários sem JEI no runtime; falta in-game) |
| Integração Baubles (`BaublesCompat`) | Addon Integration | `BaublesCompatTest` | `mod_handlesAbsentBaublesWithoutLoadingOptionalClasses`, `baublesLocation_roundTripsSlotAndSelectsBeforeMainInventory` | Unit + Server smoke + Manual | Passou (2/2 unitários sem Baubles no runtime; falta in-game) |

---

## 2. Checklist Manual In-Game (`runClient` / `runServer`)

Executar após a criação do projeto Gradle e implementação das features:

### 2.1. Item & Crafting
- [ ] Craftar o Clipboard no Survival com pepita de ferro, tábuas (`plankWood`) e papel.
- [ ] Verificar que a textura (prancheta cinza escura, clipe azul, folha com checkboxes, caneta lateral) renderiza corretamente no inventário, na mão e no chão.
- [ ] Clicar com botão direito na mão principal e na *offhand* abre a `GuiClipboard`.
- [ ] Pressionar a *keybind* de abrir Clipboard com ele apenas no inventário (ou slot Baubles) abre a GUI.

### 2.2. GUI, Páginas e Tarefas
- [ ] Criar, renomear e excluir múltiplas páginas/abas.
- [ ] Criar tarefa textual e tarefa com item; alternar checkbox manual e modo `AutoCheck`.
- [ ] Testar botões **Ocultar Concluídas** e **Limpar Concluídas**.
- [ ] Alternar tema **Claro** e **Escuro** nas configs e verificar legibilidade.
- [ ] Guardar o Clipboard no baú, relogar ou entregar a outro jogador em multiplayer e confirmar que o NBT permanece intacto.

### 2.3. HUD Fixado na Tela
- [ ] Fixar uma página e confirmar que o HUD aparece enquanto o Clipboard está no inventário e desaparece ao guardar no baú.
- [ ] Testar a *keybind* de alternar visibilidade do HUD.
- [ ] Abrir o editor de posição/escala do HUD, arrastar para outro canto e confirmar que a posição salva.
- [ ] Segurar a tecla modificadora (ou abrir o chat) e clicar em uma checkbox diretamente no HUD; confirmar sincronização com a GUI e servidor.

### 2.4. JEI & Contagem de Mochilas
- [ ] Na tela de receita do JEI, clicar no botão de exportar para o Clipboard e testar o atalho de teclado sobre uma receita/item.
- [ ] Alterar o multiplicador (`1x` -> `4x`) e verificar se as quantidades das subtarefas escalam.
- [ ] Clicar em **Expandir** em uma subtarefa que possui receita no JEI e verificar a expansão sob demanda.
- [ ] Colocar parte dos materiais no inventário, parte em uma Shulker Box e parte em uma mochila (`IItemHandler`) e confirmar que a contagem `atual/necessário` soma todas as fontes.

### 2.5. Compatibilidade Sem Dependências Opcionais
- [ ] Iniciar `runServer` e `runClient` **sem** JEI e **sem** Baubles para garantir que nenhuma classe opcional é carregada fora de `Loader.isModLoaded`.
