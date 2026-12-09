---
tags:
  - arquitetura
  - gui
  - hud
---
# GUI e HUD

## Identidade Visual da Prancheta (`GuiClipboard`)
Alinhada à textura do item (`assets/tasknote/textures/items/clipboard.png`):
- **Moldura:** Prancheta cinza escura/metálica com clipe azul no topo central.
- **Folha interna:** Tema **Claro** (padrão, papel pautado) ou **Escuro** (configurável em `TaskNoteConfig.appearance.guiTheme`).
- **Abas no topo:** Alternar, criar (`+`), renomear e excluir páginas.
- **Barra de ações:** Pin no HUD, Ocultar/Mostrar Concluídas, Limpar Concluídas, Nova Tarefa.
- **Lista rolável:** Tarefa pai com checkbox, ícone, contador `atual/necessário`, multiplicador (`1x`, `-`/`+`) e subtarefas recuadas.

## HUD Fixado (`HudClipboardOverlay`)
- Renderizado via `RenderGameOverlayEvent.Post` quando o jogador possui um `ItemClipboard` no inventário/offhand/Baubles com `HudPinned == true`.
- Prioridade de exibição: `MAIN_HAND` > `OFF_HAND` > `BAUBLES_SLOT` > menor `INVENTORY_SLOT`.
- **Modo Interativo:** Não captura o mouse durante gameplay normal; permite clicar nas checkboxes ao abrir o chat ou segurar a tecla modificadora configurável, disparando `CPacketToggleTask` para [[Rede e Sincronização]].
- **Editor de Posição (`GuiHudEditor`):** Acessível pela GUI da prancheta para arrastar e ajustar escala/opacidade.

Voltar para [[00 - Home]].
