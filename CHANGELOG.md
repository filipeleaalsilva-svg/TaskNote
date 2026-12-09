# Changelog

Todas as mudanças relevantes deste projeto são documentadas neste arquivo, seguindo [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/) e [Versionamento Semântico](https://semver.org/lang/pt-BR/).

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
