# AGENTS.md — TaskNote (Minecraft 1.12.2)

Guia operacional para agentes e desenvolvedores trabalhando neste repositório.

## 1. Idioma e Comunicação
- Responda, documente e interaja sempre em **Português do Brasil (PT-BR)**, salvo solicitação explícita em contrário.

## 2. Stack e Restrições Críticas (Minecraft 1.12.2)
- **Plataforma:** Minecraft `1.12.2` | Forge `14.23.5.2860` | Java `8` (`1.8`) | MCP `stable_39` | Gradle `7.6.4` + ForgeGradle `5.1.+`.
- **Proibido usar padrões 1.13+:**
  - Sem `DeferredRegister` ou `RegistryObject`: use `@Mod.EventBusSubscriber` com `RegistryEvent.Register<Item>`, `RegistryEvent.Register<Block>` e `ModelRegistryEvent` (`@SideOnly(Side.CLIENT)`).
  - Sem pasta `data/<modid>/`: receitas e loot tables ficam em `src/main/resources/assets/tasknote/`.
  - Sem `en_us.json`: arquivos de idioma usam formato `.lang` (`en_us.lang`, `pt_br.lang`).
  - Sem `mods.toml`: metadados do mod ficam em `src/main/resources/mcmod.info`.
  - Sem sintaxe Java 9+: nada de `var`, `List.of()`, `Set.of()`, `switch` expressions ou `record`.
- **Isolamento Cliente/Servidor:** Nunca importe `net.minecraft.client.*` em classes comuns sem `@SideOnly(Side.CLIENT)` ou delegação via `@SidedProxy`.
- **Dependências Opcionais (`jei`, `baubles`):** Isolar em `integration/` atrás de `Loader.isModLoaded(...)` e `@Optional`.

## 3. Diretrizes de Código (`karpathy-guidelines`)
1. **Pensar antes de codar:** Explicite suposições e *tradeoffs* antes de implementar; se houver ambiguidade, pergunte em vez de adivinhar.
2. **Simplicidade primeiro:** Escreva o mínimo de código necessário para resolver o problema. Sem abstrações especulativas ou configurabilidade não pedida.
3. **Mudanças cirúrgicas:** Altere apenas o que é necessário para a tarefa atual. Não refatore código não relacionado nem remova código morto preexistente sem solicitação.
4. **Execução orientada a objetivos:** Transforme tarefas em critérios verificáveis (ex: escrever teste que falha -> implementar -> rodar testes e validar).

## 4. Regras de Testes (`docs/test-matrix.md`)
- **Uma linha por feature, uma classe de teste por feature** em `src/test/java/com/leal/tasknote/`.
- **Mantenha lógica testável fora de classes do Minecraft:** Regras de negócio (como `ClipboardData`) ficam em Java puro para rodar via JUnit sem bootstrap do jogo.
- **Nunca afirme que um teste passou sem tê-lo executado** após a última edição.
- Sempre atualize `docs/test-matrix.md` ao adicionar, alterar ou testar uma feature.

## 5. Comandos de Build e Teste
> Nota: Caso o `gradle.properties` global do usuário aponte para outro JDK, defina `JAVA_HOME` para o JDK 8 antes de rodar o wrapper.
```bash
# Rodar testes unitários e de assets
./gradlew test

# Compilar o mod (.jar em build/libs/)
./gradlew build

# Rodar cliente de teste (dev)
./gradlew runClient

# Rodar servidor dedicado de teste (smoke test)
./gradlew runServer
```

## 6. Documentação do Projeto
- Especificação técnica: `SPEC.md`
- Matriz de testes e checklist manual: `docs/test-matrix.md`
- Vault do Obsidian: `docs/obsidian-vault/` (ponto de entrada: `00 - Home.md`)
