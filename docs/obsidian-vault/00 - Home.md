---
tags:
  - tasknote
  - moc
  - minecraft-1-12-2
---
# TaskNote — Central do Projeto (Vault Obsidian)

Bem-vindo ao vault de documentação do **TaskNote**, um mod para **Minecraft 1.12.2 (Forge)** que adiciona uma prancheta (**Clipboard**) com múltiplas páginas, checklists com subtarefas, HUD fixável na tela, contagem de inventário/mochilas e integração com o **JEI**.

## Mapa de Conteúdo

### 01 - Arquitetura
- [[Visão Geral]] — Conceito, dependências e estrutura de pacotes
- [[Modelo de Dados e NBT]] — `ClipboardData`, `TaskPage`, `TaskEntry` e schema `TaskNoteData`
- [[Rede e Sincronização]] — `SimpleNetworkWrapper`, `ClipboardLocation` e pacotes C2S
- [[GUI e HUD]] — Estética da prancheta, abas, filtros e `HudClipboardOverlay`
- [[Integração JEI e Baubles]] — Soft dependencies, botão/atalho no JEI e multiplicador
- [[Contagem de Inventário e Mochilas]] — Leitura em tempo real, Shulker Boxes e `IItemHandler`

### 02 - Regras e Convenções
- [[Regras Forge 1.12.2]] — Restrições obrigatórias (Java 8, RegistryEvent, assets legados)
- [[Karpathy Guidelines]] — Diretrizes de simplicidade, mudanças cirúrgicas e verificação
- [[Checklist de Qualidade]] — Critérios de revisão antes de concluir qualquer feature

### 03 - Testes
- [[Matriz de Testes]] — Mapeamento 1:1 de features para classes de teste e status
- [[Checklist Manual In-Game]] — Verificações visuais e de gameplay no `runClient` / `runServer`
- [[Como Rodar Testes e Build]] — Comandos Gradle, JDK 8 e troubleshooting

### 04 - Roadmap
- [[Próximas Etapas]] — Ordem incremental de implementação e validação
