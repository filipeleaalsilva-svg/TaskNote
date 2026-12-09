# Checklist Rápido In-Game — TaskNote (1.12.2)

JAR de teste: `build/libs/tasknote-1.0.0.jar`

## 1. Item & Abertura
- [ ] Aba *Tools* no Criativo mostra a **Prancheta de Tarefas** com textura e tooltip (`Páginas: 1`).
- [ ] Crafting 3x3 funciona (`Pepita de Ferro` no topo, `Papel + Tábua + Papel` no meio, `Tábua` na base).
- [ ] Abre com **botão direito** na mão principal e na *offhand*.
- [ ] Abre apertando **`N`** com a prancheta apenas no inventário.

## 2. GUI, Páginas e Tarefas
- [ ] Criar página (`+`), renomear (`R` + `Enter`) e excluir (`x`).
- [ ] Adicionar tarefa (`Enter`), adicionar subtarefa (`+` na linha) e recolher/expandir (`v` / `>`).
- [ ] Botões **Ocultar Feitas / Mostrar Tudo** e **Limpar Feitas** funcionam.
- [ ] Guardar no baú / relogar mantém páginas e tarefas salvas (NBT).
- [ ] Trocar tema `LIGHT` / `DARK` em *Mod Options -> TaskNote -> Config*.

## 3. HUD Fixado
- [ ] Botão **Fixar** na GUI e tecla **`H`** fora da GUI mostram/ocultam o HUD.
- [ ] Guardar a prancheta no baú esconde o HUD; pegar de volta reexibe.
- [ ] Botão **`HUD`** na GUI permite arrastar posição, ajustar escala (roda do mouse / `-` `+`) e salvar.
- [ ] Clicar nas checkboxes do HUD funciona com **Chat aberto** (`T`) e segurando **`Left Alt`**.

## 4. JEI & Contagem (com JEI)
- [ ] Botão **`+T`** na receita do JEI importa tarefa + ingredientes agrupados.
- [ ] Tecla **`C`** sobre item no painel do JEI importa a receita.
- [ ] Multiplicador (`-` `1x` `+`) escala as quantidades das subtarefas.
- [ ] Botão **`E`** expande sub-receita somando matérias-primas repetidas.
- [ ] Progresso `atual/necessário` soma inventário + **Shulker Box** / mochila e auto-marca quando **`A`** está ativo.

## 5. Compatibilidade
- [ ] **Com Baubles:** Equipa como *Trinket*, exibe HUD e abre/salva via tecla **`N`**.
- [ ] **Sem JEI e sem Baubles:** Inicia e funciona sem erros.
