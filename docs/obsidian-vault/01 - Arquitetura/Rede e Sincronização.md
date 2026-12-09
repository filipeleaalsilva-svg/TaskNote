---
tags:
  - arquitetura
  - rede
---
# Rede e Sincronização

Como o NBT do `ItemStack` é autoritativo no servidor em partidas multiplayer, todas as edições feitas no cliente são enviadas ao servidor via `SimpleNetworkWrapper` (canal `tasknote`).

## Endereçamento Seguro (`ClipboardLocation`)
Em vez de assumir apenas a mão principal, os pacotes carregam um `ClipboardLocation`:
- `MAIN_HAND`
- `OFF_HAND`
- `INVENTORY_SLOT` (`slotIndex`)
- `BAUBLES_SLOT` (`slotIndex`)

No servidor, `ClipboardLocator.resolve(player, location)` valida se o `ItemStack` naquele local é realmente um `ItemClipboard` antes de gravar qualquer alteração.

## Pacotes Planejados (C2S)
1. `CPacketSyncClipboard`: envia o `NBTTagCompound` completo após edições na GUI; o servidor sanitiza via `ClipboardNbt.fromNbt(...)` (aplicando limites de [[Modelo de Dados e NBT]]) e marca o inventário como *dirty*.
2. `CPacketToggleTask`: pacote leve para marcar/desmarcar checkbox ou alternar `HudPinned` direto pelo HUD ou GUI.
3. `CPacketImportJeiRecipe`: envia item alvo e ingredientes extraídos de [[Integração JEI e Baubles]] para a página ativa.

Relacionado: [[Regras Forge 1.12.2]] | [[00 - Home]].
