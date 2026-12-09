---
tags:
  - arquitetura
  - nbt
  - dados
---
# Modelo de Dados e NBT

Toda a lógica de estado reside em `ClipboardData` (Java puro, sem dependências de renderização do Minecraft), facilitando testes unitários via [[Matriz de Testes]].

## Schema NBT (`TaskNoteData`)
Armazenado em `ItemStack.getTagCompound().getCompoundTag("TaskNoteData")`:

- `Version` (`int`): versão atual `1`
- `ActivePageId` (`String`): UUID da página selecionada
- `PinnedPageId` (`String`): UUID da página fixada no HUD
- `HudPinned` (`boolean`): se o HUD está ativo para este item
- `ShowCompleted` (`boolean`): filtro da GUI
- `Pages` (`NBTTagList`): lista de `TaskPage`
  - `Id` (`String`), `Title` (`String`, máx 64 chars)
  - `Tasks` (`NBTTagList`): lista de `TaskEntry`
    - `Id`, `Title`, `Checked`, `AutoCheck`, `Expanded`
    - `Multiplier` (`int`, mínimo `1`), `RequiredCount` (`int`, `0` = textual)
    - `Item` (`String` com NBT serializado do `ItemStack`, opcional)
    - `Subtasks` (`NBTTagList` até 1 nível de profundidade)

## Limites de Segurança
- Máx. páginas por Clipboard: `16`
- Máx. tarefas por página: `64`
- Máx. subtarefas por tarefa: `32`
- Máx. caracteres por título: `64`

Relacionado: [[Rede e Sincronização]] | [[00 - Home]].
