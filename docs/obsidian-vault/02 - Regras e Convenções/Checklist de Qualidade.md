---
tags:
  - regras
  - qualidade
---
# Checklist de Qualidade

Antes de considerar qualquer tarefa concluída:

- [ ] Segue todas as [[Regras Forge 1.12.2]] (sem imports de `client` no servidor, Java 8 válido).
- [ ] Lógica de negócio separada em classes Java puras sempre que possível (testável via JUnit).
- [ ] [[Matriz de Testes]] (`docs/test-matrix.md`) atualizada com a feature, classe de teste e status real.
- [ ] `./gradlew test` executado após a última edição, com 100% dos testes unitários e de assets passando.
- [ ] Sem duplicação de lógica, funções curtas e tratamento de limites (máx. páginas, tarefas, subtarefas e títulos).
- [ ] Documentação neste Vault e em `SPEC.md` sincronizada caso o comportamento tenha mudado.

Voltar para [[00 - Home]].
