---
tags:
  - arquitetura
  - inventario
  - capabilities
---
# Contagem de Inventário e Mochilas

O `InventoryCounter` calcula quantos itens o jogador possui para exibir o progresso `atual/necessário` em tempo real.

## Fontes Lidas
1. Inventário principal (`mainInventory` + `offHandInventory`).
2. **Shulker Boxes** no inventário (leitura de `BlockEntityTag.Items` no NBT).
3. **Mochilas / Containers de Mods** que exponham `CapabilityItemHandler.ITEM_HANDLER_CAPABILITY` (`IItemHandler`), com profundidade recursiva limitada (máx. 2 níveis) para evitar loops infinitos.

## Desempenho e Regras
- Cache atualizado a cada `inventoryScanIntervalTicks` (padrão `5` ticks em `TaskNoteConfig.general`), evitando varreduras por frame de renderização.
- **Checkbox:** Se `AutoCheck == true`, marca automaticamente quando `atual >= necessário`; caso contrário, apenas destaca a contagem em verde e mantém controle manual.

Voltar para [[00 - Home]].
