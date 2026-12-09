---
tags:
  - arquitetura
  - tasknote
---
# Visão Geral

O **TaskNote** (`modid: tasknote`) é focado em ser um item de prancheta leve e prático para o dia a dia no Survival (especialmente em modpacks 1.12.2).

## Decisões Fundamentais
- **Apenas Item (sem bloco no mundo):** O `ItemClipboard` guarda os próprios dados no `NBTTagCompound` do `ItemStack`, permitindo ter várias pranchetas temáticas, guardar em baús e trocar com outros jogadores.
- **Acesso Rápido:** Clique direito (mão principal ou *offhand*), *keybind* global quando no inventário e suporte opcional a slot de **Baubles**.
- **Dependências:**
  - Obrigatória: Minecraft Forge `14.23.5.2860` (MC `1.12.2`, Java `8`).
  - Opcionais: `jei` (Just Enough Items) e `baubles`.

## Estrutura de Pacotes
```text
com.leal.tasknote
├── TaskNoteMod.java
├── config/TaskNoteConfig.java
├── init/ModItems.java
├── proxy/{CommonProxy, ClientProxy}.java
├── common/
│   ├── item/ItemClipboard.java
│   ├── data/{ClipboardData, ClipboardNbt}.java
│   ├── network/{PacketHandler, CPacketSyncClipboard, ...}.java
│   └── util/{ClipboardLocation, ClipboardLocator, InventoryCounter}.java
├── client/
│   ├── gui/{GuiClipboard, GuiHudEditor}.java
│   └── hud/HudClipboardOverlay.java
└── integration/
    ├── jei/{TaskNoteJeiPlugin, JeiRecipeExtractor}.java
    └── baubles/BaublesCompat.java
```

Voltar para [[00 - Home]].
