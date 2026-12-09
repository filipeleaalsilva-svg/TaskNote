<p align="center">
  <img src="src/main/resources/assets/tasknote/logo.png" alt="TaskNote Logo" width="240" />
</p>

<h1 align="center">TaskNote</h1>

<p align="center">
  Prancheta de checklists, tarefas com subtarefas, HUD fixável na tela e importação de receitas do JEI para <strong>Minecraft 1.12.2 (Forge)</strong>.
</p>

---

## Recursos Principais

- **Item Independente com Persistência em NBT:** Cada **Prancheta de Tarefas** (`tasknote:clipboard`) armazena suas próprias páginas, tarefas e configurações no NBT do `ItemStack` — guarde em baús, organize por tema ou entregue a outros jogadores em multiplayer.
- **Múltiplas Páginas e Subtarefas:** Crie, renomeie e exclua abas dentro da mesma prancheta, organize objetivos com subtarefas recolhíveis e filtre/limpe itens já concluídos.
- **Contagem de Itens em Tempo Real:** Tarefas vinculadas a itens mostram o progresso `atual/necessário` lendo o inventário principal, *offhand*, **Shulker Boxes** e **mochilas de mods** (`IItemHandler`), com modo `AutoCheck` opcional (`[A]`).
- **HUD Minimalista e Interativo:** Fixe qualquer página na tela enquanto a prancheta estiver no inventário (ou slot do *Baubles*). Arraste e redimensione pelo editor visual (`HUD`) e marque checkboxes diretamente com o chat aberto ou segurando `Left Alt`.
- **Integração Opcional com JEI:**
  - Botão **`+T`** direto nas receitas do JEI e atalho **`C`** sobre itens/receitas para importar ingredientes agrupados.
  - Multiplicador de receita (`1x`, `2x`, `4x`...) e botão **`E`** para expandir sub-receitas sob demanda somando matérias-primas repetidas.
- **Integração Opcional com Baubles:** Equipe a prancheta como *Trinket*, mantenha o HUD visível e abra via atalho de teclado.

---

## Crafting (Survival)

Receita acessível desde os primeiros minutos de jogo (`iron_nugget`, `paper` e qualquer `plankWood`):

```text
[ ] [N] [ ]   N = Pepita de Ferro (minecraft:iron_nugget)
[P] [W] [P]   P = Papel (minecraft:paper)
[ ] [W] [ ]   W = Tábuas de Madeira (OreDict: plankWood)
```

---

## Atalhos Padrão (Configuráveis)

| Ação | Tecla Padrão |
|---|---|
| Abrir Prancheta do Inventário / Baubles | `N` |
| Alternar HUD Fixado | `H` |
| Modificador de Clique Direto no HUD | `Left Alt` |
| Importar Receita do JEI para Prancheta | `C` |

---

## Requisitos e Build

- **Minecraft:** `1.12.2`
- **Minecraft Forge:** `14.23.5.2859+` (`14.23.5.2860`)
- **Java:** JDK `8` (`1.8`)
- **Dependências Opcionais:** `JEI` (`4.16.1+`) e `Baubles`

```bash
# Executar testes unitários e validação de assets (JUnit 5)
./gradlew test

# Gerar o JAR reobfuscado em build/libs/
./gradlew build

# Iniciar cliente ou servidor dedicado de desenvolvimento
./gradlew runClient
./gradlew runServer
```

---

## Documentação

- [SPEC.md](SPEC.md) — Especificação técnica (schema NBT, pacotes de rede, GUI/HUD e integrações)
- [AGENTS.md](AGENTS.md) — Regras de arquitetura 1.12.2, diretrizes de código e testes
- [docs/test-matrix.md](docs/test-matrix.md) — Matriz de testes 1:1 por feature
- [docs/checklist-ingame.md](docs/checklist-ingame.md) — Roteiro rápido de validação in-game
- [docs/obsidian-vault/00 - Home.md](docs/obsidian-vault/00%20-%20Home.md) — Vault completo para Obsidian
- [CHANGELOG.md](CHANGELOG.md) — Histórico de versões
