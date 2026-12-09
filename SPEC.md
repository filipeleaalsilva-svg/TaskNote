# Especificação Técnica — TaskNote (Minecraft 1.12.2)

## 1. Visão Geral
**TaskNote** é um mod para **Minecraft 1.12.2 (Forge 14.23.5.x, Java 8)** que adiciona um item de prancheta (**Clipboard**) focado em checklists, listas de tarefas (*to-do*) com subtarefas, fixação na tela (HUD) e integração direta com o **JEI (Just Enough Items)** para importar receitas e acompanhar a coleta de materiais em tempo real.

- **Mod ID:** `tasknote`
- **Dependências:**
  - Obrigatória: Minecraft Forge (`14.23.5.x`)
  - Opcionais (*soft dependencies*): `jei` (Just Enough Items), `baubles`

---

## 2. Item, Uso e Crafting

### 2.1. `ItemClipboard`
- **Stack Size:** `1` (cada item possui seu próprio estado em NBT).
- **Acesso:**
  - Clique direito segurando o item (mão principal ou *offhand*) abre a GUI da prancheta.
  - Keybind configurável (**Abrir Clipboard**) procura o primeiro Clipboard disponível na ordem: Mão Principal -> Offhand -> Slot de Baubles (se instalado) -> Hotbar -> Inventário principal.
  - Keybind configurável (**Alternar HUD Fixado**) alterna a visibilidade/fixação do Clipboard ativo na tela.
- **Sem bloco no mundo:** O Clipboard existe exclusivamente como item (não há bloco nem `TileEntity`).
- **Textura:** Baseada no design fornecido (prancheta cinza escura/metálica com clipe azul no topo, folha branca com linhas/checkboxes e caneta azul/dourada na lateral direita).

### 2.2. Receita de Crafting (Survival)
Receita *shaped* de início de jogo (sem recursos raros):
- Pepita de Ferro (`iron_nugget`), Tábuas de Madeira (`plankWood` via OreDictionary), Papel (`paper`).
- Exemplo de grid 3x3:
  ```text
  [ ] [N] [ ]   N = iron_nugget
  [P] [W] [P]   P = paper
  [ ] [W] [ ]   W = plankWood
  ```

---

## 3. Modelo de Dados e Estrutura NBT

Todos os dados residem no `NBTTagCompound` do `ItemStack` sob a chave raiz `"TaskNoteData"` para evitar conflitos com outros mods e preservar a integridade ao guardar em baús, dropar ou trocar entre jogadores.

### 3.1. Schema NBT
```text
ItemStack.tagCompound
└── "TaskNoteData" (NBTTagCompound)
    ├── "Version"        : int (1)
    ├── "ActivePageId"   : String (UUID da página aberta na GUI)
    ├── "PinnedPageId"   : String (UUID da página fixada no HUD; "" se nenhuma)
    ├── "HudPinned"      : boolean (se o HUD está ativo para este item)
    ├── "ShowCompleted"  : boolean (filtro da GUI: mostrar ou ocultar concluídas)
    └── "Pages"          : NBTTagList<NBTTagCompound>
        └── Page
            ├── "Id"     : String (UUID)
            ├── "Title"  : String (ex: "Base", "Mekanism")
            └── "Tasks"  : NBTTagList<NBTTagCompound>
                └── Task
                    ├── "Id"               : String (UUID)
                    ├── "Title"            : String (texto livre ou nome do item)
                    ├── "Checked"          : boolean (estado manual da checkbox)
                    ├── "AutoCheck"        : boolean (se auto-marca ao atingir RequiredCount)
                    ├── "Expanded"         : boolean (se subtarefas estão visíveis na GUI)
                    ├── "Multiplier"       : int (padrão 1; usado em tarefas de receita)
                    ├── "RequiredCount"    : int (0 = tarefa puramente textual)
                    ├── "Item"             : NBTTagCompound (opcional; resultado de ItemStack.writeToNBT)
                    └── "Subtasks"         : NBTTagList<NBTTagCompound>
                        └── Subtask (mesma estrutura de Task, limitada a 1–2 níveis para clareza)
```

### 3.2. Regras de Integridade e Limites
- **IDs únicos:** Cada página e tarefa usa `UUID.randomUUID().toString()` (ou ID compacto) para edição segura sem depender de índices instáveis.
- **Limites configuráveis (anti-overflow de pacote/NBT):**
  - Máximo de páginas por Clipboard (padrão: `16`).
  - Máximo de tarefas por página (padrão: `64`).
  - Máximo de subtarefas por tarefa (padrão: `32`).
  - Tamanho máximo de título (padrão: `64` caracteres).

---

## 4. Arquitetura de Rede (`SimpleNetworkWrapper`)

Como o NBT do `ItemStack` é autoritativo no servidor em partidas multiplayer, toda modificação feita na GUI ou no HUD envia um pacote para o servidor, que valida, aplica no `ItemStack` correto e sincroniza de volta (ou via atualização normal de slot do inventário).

### 4.1. Endereçamento Seguro do Item
Para evitar depender apenas da mão principal, criamos um `ClipboardLocation`:
- `EnumSource`: `MAIN_HAND`, `OFF_HAND`, `INVENTORY_SLOT`, `BAUBLES_SLOT`
- `int slotIndex` (quando aplicável)

O servidor sempre verifica se o item naquele `ClipboardLocation` realmente é uma instância de `ItemClipboard` antes de aplicar qualquer alteração.

### 4.2. Pacotes Planejados (Canal `tasknote`)
1. `CPacketSyncClipboard` (**Client -> Server**):
   - Envia o `NBTTagCompound` atualizado da `TaskNoteData` (para edições completas na GUI: criar/remover/editar página, adicionar tarefa, multiplicar receita, etc.) junto com `ClipboardLocation`.
   - O servidor valida limites de tamanho/contagem, grava no `ItemStack` e marca o inventário como *dirty*.
2. `CPacketToggleTask` (**Client -> Server**):
   - Pacote leve para alternar rapidamente `Checked` (ou `HudPinned`) pelo HUD ou GUI sem precisar reenviar toda a árvore NBT.
3. `CPacketImportJeiRecipe` (**Client -> Server**):
   - Envia o item alvo, título sugerido, lista de ingredientes (`ItemStack` + quantidade base) e `ClipboardLocation` de destino (último Clipboard ativo ou primeiro encontrado no inventário).
   - O servidor adiciona a tarefa pai + subtarefas na página ativa e sincroniza o slot.

---

## 5. Interface Gráfica (GUI) e Estética

### 5.1. Identidade Visual
Alinhada à textura do item:
- **Moldura externa:** Prancheta cinza escura/metálica com bordas chanfradas e **clipe azul** no topo central.
- **Folha interna:**
  - **Tema Claro (padrão):** Papel branco/creme com linhas pautadas sutis e detalhes em azul.
  - **Tema Escuro (configurável):** Papel cinza-ardósia escuro com texto claro e destaque em azul ciano.
- **Detalhe lateral:** Aba/marcadores de página estilo caderno e referência visual à caneta azul/dourada.

### 5.2. Estrutura da GUI (`GuiClipboard`)
- **Topo (Abas de Páginas):**
  - Lista horizontal de abas com título da página + botão `+` para nova página + duplo clique/ícone de lápis para renomear + botão `x` para excluir (com confirmação se não estiver vazia).
- **Barra de Ações da Página:**
  - Botão **Fixar no HUD (Pin)** (ícone de alfinete).
  - Toggle **Ocultar/Mostrar Concluídas**.
  - Botão **Limpar Concluídas** (remove tarefas já marcadas da página atual).
  - Botão **+ Nova Tarefa** (cria tarefa textual ou vinculada a item).
- **Lista de Tarefas (Área rolável):**
  - **Tarefa Pai:** Checkbox + ícone do item (se houver) + título/nome + contador `atual/necessário` (ex: `12/16`) + multiplicador (`1x`, `-`/`+` quando aplicável) + botão de expandir/recolher subtarefas + botão remover.
  - **Subtarefas:** Recuadas à direita, com checkbox própria, ícone do item, nome, contador `atual/necessário` e botão **Expandir Receita** (se o JEI estiver ativo e houver receita para aquele item).

---

## 6. HUD Fixado na Tela (Pin Overlay)

### 6.1. Ciclo de Exibição
- Renderizado via `RenderGameOverlayEvent.Post` (`ElementType.TEXT` / `ALL`).
- Só aparece quando o jogador possui no inventário (mão principal, *offhand*, inventário ou slot Baubles) pelo menos um `ItemClipboard` com `HudPinned == true` e `PinnedPageId` válido.
- Caso haja mais de um Clipboard fixado, exibe o mais prioritário (mão principal > offhand > baubles > menor índice de slot).

### 6.2. Visual e Interação
- **Estilo Minimalista:** Fundo semitransparente escuro (ou combinando com o tema), largura/altura compactas, exibindo o título da página fixada e as tarefas pendentes (ou todas, conforme configuração).
- **Reposicionamento e Escala:** Configurável via arquivo de config e/ou botão **"Editar Posição do HUD"** dentro da GUI do Clipboard (arrastar e soltar na tela + slider de escala).
- **Interação Direta:**
  - Durante o gameplay normal, o HUD não captura o mouse.
  - Quando o chat está aberto **ou** o jogador segura uma tecla modificadora configurável (ex: `Left Alt` ou `Ctrl`), o cursor interage com as checkboxes do HUD, enviando `CPacketToggleTask` ao servidor.

---

## 7. Integração com a API do JEI (`@JEIPlugin`)

Isolada em pacote dedicado (`integration/jei`) para que o mod funcione normalmente sem o JEI instalado.

### 7.1. Pontos de Entrada no JEI
1. **Botão na Tela de Receita:**
   - Um botão compacto (ícone de prancheta/`+`) adicionado na área de receitas do JEI (próximo ao botão padrão `+` de transferência) utilizando `IGuiScreenHandler` / overlay de receita do JEI 1.12.2 (`IRecipeLayout` / `RecipesGui`).
   - Ao clicar, lê os inputs e outputs visíveis da receita selecionada.
2. **Atalho de Teclado Configurável:**
   - Pressionar a tecla configurada (ex: `C` ou `Shift+Clique`) com o mouse sobre uma receita no JEI ou sobre um item no painel lateral busca a receita padrão daquele item via `IRecipeRegistry` e a envia para o Clipboard ativo.

### 7.2. Comportamento da Importação e Expansão
- **Agrupamento de Ingredientes:** Ingredientes idênticos (mesmo item + metadata + NBT) na grade da receita são somados automaticamente (ex: 8x `Cobblestone` em vez de 8 linhas de 1x).
- **OreDictionary / Alternativas:** Quando um slot de receita aceita múltiplos itens (ex: qualquer `plankWood`), armazena o primeiro item representativo (ou marca como OreDict se suportado) exibindo-o na subtarefa.
- **Multiplicador:** A tarefa pai guarda o `Multiplier` (padrão `1`). Ao alterar para `4x`, todas as subtarefas recalculam visualmente `RequiredCount * Multiplier`.
- **Expansão Sob Demanda:** Na GUI do Clipboard, qualquer subtarefa de item possui um botão **"Expandir"** que consulta o `IRecipeRegistry` do JEI para aquele item, converte a subtarefa em um subgrupo (ou adiciona as matérias-primas necessárias considerando a quantidade exigida) — permitindo descer na árvore de crafting apenas onde o jogador precisar.

---

## 8. Contagem de Itens em Tempo Real

- **Fontes Lidas:**
  1. `player.inventory.mainInventory` (hotbar + inventário) e `offHandInventory`.
  2. **Shulker Boxes** dentro do inventário (leitura de `BlockEntityTag.Items` no NBT).
  3. **Mochilas / Containers de Mods** dentro do inventário que implementem `CapabilityItemHandler.ITEM_HANDLER_CAPABILITY` (`IItemHandler`), com varredura recursiva limitada em profundidade (ex: máx. 2 níveis) para evitar loops.
- **Desempenho:**
  - Construção de um mapa/cache de contagem de itens por tick (ou a cada 5 ticks / quando o inventário muda), evitando percorrer todo o inventário e Capabilities para cada linha de tarefa a cada frame de renderização.
- **Comportamento da Checkbox:**
  - Sempre exibe `atual/necessário` (verde quando `atual >= necessário`).
  - Se `AutoCheck == true`, a tarefa é considerada concluída automaticamente enquanto `atual >= necessário`.
  - Se `AutoCheck == false`, a contagem é apenas informativa e o jogador controla a checkbox manualmente.

---

## 9. Configurações (`@Config`)

- **Geral:**
  - `enableBackpackCounting` (`true`): Ler Shulker Boxes e mochilas (`IItemHandler`) no inventário.
  - `inventoryScanIntervalTicks` (`5`): Intervalo em ticks para atualizar a contagem de itens.
  - `maxPages`, `maxTasksPerPage`, `maxSubtasksPerTask`.
- **Aparência (GUI):**
  - `guiTheme`: `LIGHT` (papel claro, padrão) | `DARK` (papel escuro).
- **HUD:**
  - `hudX`, `hudY`, `hudScale`, `hudOpacity`.
  - `hudShowCompleted` (`false`): Mostrar tarefas já concluídas no HUD.
  - `hudMaxVisibleTasks` (`8`): Limite de tarefas exibidas no HUD para não poluir a tela.
  - `hudInteractWithChat` (`true`): Permitir clicar nas checkboxes do HUD quando o chat estiver aberto.

---

## 10. Estrutura de Pacotes Sugerida

```text
com.leal.tasknote
├── TaskNoteMod.java              // @Mod, proxies, registro de rede e config
├── config/
│   └── TaskNoteConfig.java       // @Config do Forge
├── common/
│   ├── item/
│   │   └── ItemClipboard.java    // Item, abertura de GUI, helpers de NBT
│   ├── data/
│   │   ├── ClipboardData.java    // POJOs: ClipboardData, TaskPage, TaskEntry
│   │   └── ClipboardNbt.java     // Serialização/Deserialização NBT e validação
│   ├── network/
│   │   ├── PacketHandler.java
│   │   ├── CPacketSyncClipboard.java
│   │   ├── CPacketToggleTask.java
│   │   └── CPacketImportJeiRecipe.java
│   └── util/
│       ├── ClipboardLocator.java // Localiza item na mão, offhand, Baubles, inventário
│       └── InventoryCounter.java // Contagem com suporte a Shulker e IItemHandler
├── client/
│   ├── ClientProxy.java
│   ├── Keybinds.java             // Abrir Clipboard, Toggle HUD, Modificador HUD
│   ├── gui/
│   │   ├── GuiClipboard.java     // Tela principal da prancheta
│   │   └── GuiHudEditor.java     // Modo de arrastar/redimensionar o HUD
│   └── hud/
│       └── HudClipboardOverlay.java
└── integration/
    ├── baubles/
    │   └── BaublesCompat.java    // @Optional para ler slot de Baubles
    └── jei/
        ├── TaskNoteJeiPlugin.java // @JEIPlugin
        └── JeiRecipeExtractor.java
```
