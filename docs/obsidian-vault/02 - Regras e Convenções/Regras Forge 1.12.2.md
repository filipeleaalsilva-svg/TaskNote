---
tags:
  - regras
  - forge-1-12-2
---
# Regras Forge 1.12.2

Restrições obrigatórias para qualquer código ou recurso neste repositório:

1. **Java 8 estrito (`1.8`):** Proibido `var`, `List.of()`, `Set.of()`, `switch` expressions e `record`.
2. **Registros via Eventos:** Use `@Mod.EventBusSubscriber` + `RegistryEvent.Register<Item>` / `Block` e `ModelRegistryEvent`. Nunca use `DeferredRegister` ou `RegistryObject`.
3. **Caminhos de Assets Legados:**
   - Texturas em **plural**: `textures/items/` e `textures/blocks/`.
   - Receitas e loot tables ficam em `assets/tasknote/recipes/` (nunca `data/`).
   - Idiomas em `.lang` (`en_us.lang`, `pt_br.lang`), nunca `.json`.
   - Metadados em `src/main/resources/mcmod.info`, nunca `mods.toml`.
4. **Separação Cliente/Servidor:**
   - Classes `net.minecraft.client.*` só podem aparecer em `client/`, `ClientProxy`, ou métodos com `@SideOnly(Side.CLIENT)`.
   - Pacotes de rede devem executar lógica de mundo/inventário via `addScheduledTask(...)` na thread principal.
5. **Dependências Opcionais:**
   - Todo acesso a JEI e Baubles deve ser isolado em `integration/` e protegido por `Loader.isModLoaded(...)` / `@Optional`.

Voltar para [[00 - Home]].
