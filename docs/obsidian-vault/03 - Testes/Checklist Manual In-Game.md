---
tags:
  - testes
  - qa
---
# Checklist Manual In-Game

Executar no cliente (`./gradlew runClient`) e servidor (`./gradlew runServer`) conforme cada módulo for implementado:

## Item & Crafting
- [ ] Craftar `tasknote:clipboard` com pepita de ferro, `plankWood` e papel.
- [ ] Conferir textura na mão, inventário e item dropado.
- [ ] Abrir GUI com clique direito (mão principal e offhand) e via *keybind*.

## GUI & Persistência
- [ ] Criar, renomear e excluir abas de páginas.
- [ ] Alternar tema Claro e Escuro.
- [ ] Guardar no baú, relogar e validar preservação do NBT.

## HUD Fixado
- [ ] Fixar página no HUD e validar que some ao guardar o Clipboard no baú.
- [ ] Arrastar/redimensionar no editor de HUD.
- [ ] Marcar checkbox no HUD com chat aberto ou tecla modificadora.

## JEI & Mochilas
- [ ] Importar receita pelo botão do JEI e pelo atalho de teclado.
- [ ] Testar multiplicador (`1x` -> `4x`) e expansão de sub-receita.
- [ ] Conferir soma de itens no inventário + Shulker Box + mochila (`IItemHandler`).
- [ ] Validar inicialização **sem** JEI e **sem** Baubles instalados.

Voltar para [[00 - Home]].
