---
tags:
  - testes
  - build
  - gradle
---
# Como Rodar Testes e Build

## Pré-requisitos
- **JDK 8** (`1.8`) — o projeto utiliza ForgeGradle `5.1.+` com Gradle `7.6.4`.
- Se o `gradle.properties` global da máquina (`~/.gradle/gradle.properties`) apontar `org.gradle.java.home` para outra versão de Java, defina `JAVA_HOME` e `GRADLE_OPTS` antes de rodar:

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-8.0.512.9-hotspot"
$env:GRADLE_OPTS = "-Dorg.gradle.java.home=C:/PROGRA~1/ECLIPS~1/JDK-80~1.9-H"
.\gradlew.bat test
```

## Comandos Principais
- `.\gradlew.bat test` — Compila o mod e executa todos os testes JUnit 5 (`ClipboardDataTest`, `AssetJsonTest`, etc.).
- `.\gradlew.bat build` — Gera o `.jar` reobfuscado em `build/libs/`.
- `.\gradlew.bat runClient` — Inicia o cliente Minecraft 1.12.2 em modo dev.
- `.\gradlew.bat runServer` — Inicia o servidor dedicado 1.12.2 em modo dev.

Voltar para [[00 - Home]].
