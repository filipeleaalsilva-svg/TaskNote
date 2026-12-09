# Changelog

Todas as mudanças relevantes deste projeto são documentadas neste arquivo, seguindo [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/) e [Versionamento Semântico](https://semver.org/lang/pt-BR/).

## [Unreleased]

### Added
- Inline line clicking in `GuiClipboard`: click any empty ruled line to create a task directly on the paper (with continuous `Enter` flow) or click an existing task to edit it inline.
- Multi-line text wrapping (up to 2 ruled lines) with full-text hover tooltip when truncated.
- Per-clipboard color customization (`Style` / `Cores` panel saved in NBT): clip accent color, text color, and paper style (`Auto`, `Light`, `Dark`, `Sepia`).
- `Paste` (`Ctrl+V`) multi-line checklist import and `Export` (`Ctrl+C` + `tasknote-exports/<page>.txt`).
- Undo last deleted page (`Undo` / `Desfazer` button) preserved in NBT.
- Resizable `GuiClipboard` (drag right edge or bottom-right corner) and interactive pen scrollbar on the right side, plus `"TaskNote"` branding on the top clip.
- Horizontal (`W-`/`W+` or drag right edge) and vertical (`H-`/`H+` or drag bottom edge) resizing in `GuiHudEditor`.
- Waist-mounted 3D clipboard render on the player model when equipped in a Baubles slot (`IRenderBauble`).

### Changed
- Updated survival crafting recipe to `Book and Quill` (`writable_book`), `Iron Ingot`, `Stick`, `Wooden Planks`, and `Blue Dye`.
- Redesigned JEI/HEI recipe import button to match native button dimensions and alignment with a mini clipboard icon, avoiding overlap.

## [1.0.0] - 2026-12-08

### Added
- Item **Prancheta de Tarefas** (`tasknote:clipboard`) com receita de início de jogo, persistência em NBT (`TaskNoteData`) e traduções completas em Inglês (`en_us`) e Português do Brasil (`pt_br`).
- Interface temática `GuiClipboard` (temas `LIGHT` e `DARK`) com múltiplas páginas/abas, tarefas e subtarefas recolhíveis, multiplicador de receitas e filtros de ocultar/limpar concluídas.
- Contador de itens em tempo real (`InventoryCounter`) somando inventário, *offhand*, Shulker Boxes e mochilas compatíveis com `IItemHandler`, com marcação automática opcional (`AutoCheck`).
- Overlay de HUD fixável na tela (`HudClipboardOverlay`) com editor visual de posição e escala (`GuiHudEditor`) e interação direta com checkboxes via chat aberto ou tecla modificadora (`Left Alt`).
- Sincronização cliente-servidor (`CPacketSyncClipboard`, `CPacketToggleTask`, `CPacketImportJeiRecipe`) com resolução segura de slot (`ClipboardLocator`).
- Integração opcional com **JEI** (`@JEIPlugin`): botão `+T` na tela de receitas, atalho `C` sobre itens/receitas e expansão sob demanda de sub-receitas (`[E]`).
- Integração opcional com **Baubles**: suporte a slot *Trinket* via `CAPABILITY_ITEM_BAUBLE` sem dependência obrigatória.
- Suíte com 36 testes automatizados (JUnit 5) cobrindo modelo de dados, NBT, pacotes de rede, contagem de containers, integrações isoladas e validação de JSONs/traduções.
