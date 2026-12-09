---
tags:
  - arquitetura
  - integracao
  - jei
  - baubles
---
# Integração JEI e Baubles

Ambas as integrações são **opcionais** (*soft dependencies*) e nunca devem impedir o mod de iniciar no cliente ou no servidor dedicado sem elas.

## JEI (`integration/jei/`)
- Plugin anotado com `@JEIPlugin` (`TaskNoteJeiPlugin`).
- **Pontos de entrada:**
  1. Botão dedicado na tela de receitas do JEI (próximo ao botão `+`).
  2. Atalho de teclado configurável sobre qualquer receita ou item no painel lateral do JEI.
- **Comportamento:**
  - `JeiRecipeExtractor` agrupa ingredientes idênticos (mesmo item, metadata e NBT).
  - Cria uma tarefa pai com multiplicador `1x` e subtarefas para os ingredientes diretos.
  - Cada subtarefa possui botão **Expandir** na GUI para consultar sub-receitas sob demanda no `IRecipeRegistry`.
  - Envia para o servidor via `CPacketImportJeiRecipe` (ver [[Rede e Sincronização]]).

## Baubles (`integration/baubles/`)
- Classes que importam `baubles.api.*` ficam isoladas em `BaublesCompat` atrás de `Loader.isModLoaded("baubles")` e `@Optional`.
- Permite que [[Visão Geral]] encontre e abra o Clipboard equipado em slots de Baubles via *keybind* e exiba seu HUD.

Voltar para [[00 - Home]].
