---
tags:
  - regras
  - karpathy-guidelines
---
# Karpathy Guidelines

Diretrizes comportamentais aplicadas ao desenvolvimento do **TaskNote**:

## 1. Pensar Antes de Codar
- Explicite suposições e *tradeoffs* antes de escrever código.
- Se houver ambiguidade na especificação, pergunte ou documente antes de assumir.

## 2. Simplicidade Primeiro
- Escreva o código mínimo que resolve o problema.
- Sem abstrações para código de uso único, sem flexibilidade especulativa.

## 3. Mudanças Cirúrgicas
- Altere apenas o necessário para a tarefa atual.
- Não refatore código adjacente que já funciona; limpe apenas órfãos criados pela própria mudança.

## 4. Execução Orientada a Objetivos
- Transforme cada tarefa em critério verificável:
  - Bug -> teste que reproduz -> correção -> teste passa.
  - Feature -> linhas na [[Matriz de Testes]] -> implementação -> `./gradlew test` verde.

Voltar para [[00 - Home]].
