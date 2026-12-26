# Infinity Mining Dimension — setup multi-versão (NeoForge, 26+)

Um único projeto Gradle com **uma subpasta por versão do Minecraft**, migrado das pastas
`../Infinity Mining Dimension - 1.21.1` e `../Neoforge-Infinity-Nexus-Mining-Dimension-26.1.2`
**sem alterar as origens**.

Cada versão tem seu próprio `build/`, `run/`, `src/generated/resources/`, `META-INF/neoforge.mods.toml`,
dependências e NeoForge — não há interferência entre elas. `gradlew`, `gradle/`,
`gradle.properties` e o `build.gradle` central existem uma única vez.

## Versões

| Pasta | Minecraft | NeoForge | Java | Versão do mod | Conteúdo |
|---|---|---|---|---|---|
| `versions/1.21.1` | 1.21.1 | 21.1.235 (+ Parchment) | 21 | 4.0.1-1.21.1 | código completo (+ `src/test`, `src/generated/resources`) |
| `versions/26.1.2` | 26.1.2 | 26.1.2.120 | 25 | 5.0.1-26.1.2 | código completo (+ `src/test`, `src/generated/resources`) |
| `versions/26.2` | 26.2 | 26.2.0.93 | 25 | 5.0.1-26.2 | base, sem `src/` |
| `versions/26.3` | 26.3 | 26.3.0.103 | 25 | 5.0.1-26.3 | base, sem `src/` |
| `versions/26.4` | 26.4 | 26.4.0.9-beta | 25 | 5.0.1-26.4 | base, sem `src/` |
| `versions/26.4.1` | 26.4.1 | 26.4.1.5-beta | 25 | 5.0.1-26.4.1 | base, sem `src/` |

Há também um diretório `common/src/main/` reservado para código idêntico entre futuras
versões com `src/`; ele só é injetado em subprojetos que possuam `src/main/`, então as bases
`26.2`, `26.3`, `26.4` e `26.4.1` não compilam nenhum código do mod.

Nota: em `1.21.1` o run de data generation usa `data()`, enquanto nas versões `26.x` usa
`clientData()`; o JDK é provisionado automaticamente (21 para `1.21.1`, 25 para `26.x`).

## Estrutura

```text
├─ gradlew / gradlew.bat / gradle/wrapper/
├─ settings.gradle              # lista de versões
├─ build.gradle                 # ModDevGradle, toolchains, repos, runs, processResources
├─ gradle.properties            # mod_id, mod_name, mod_license, loader_version_range
├─ common/src/main/             # reservado para codigo compartilhado
└─ versions/<mc>/
   ├─ gradle.properties         # minecraft_version, neoforge_version, java_version, mod_version, ranges
   ├─ build.gradle              # dependências próprias
   └─ src/
      ├─ main/
      │  ├─ java/               # código específico desta versão
      │  └─ resources/
      │     └─ META-INF/neoforge.mods.toml   # template original (placeholders expandidos)
      ├─ test/                  # testes (quando houver)
      └─ generated/resources/   # saída de data generation preservada
```

`processResources` expande `META-INF/neoforge.mods.toml` com as propriedades compartilhadas
+ as de cada versão (`minecraft_version_range`, `neo_version`, `neo_version_range`,
`loader_version_range`, `mod_version`, etc.), preservando o conteúdo original do `mods.toml`.

## Comandos

```powershell
.\gradlew.bat :versions:26.1.2:runClient
.\gradlew.bat :versions:26.1.2:build
.\gradlew.bat build                 # gera os JARs de todas as versões
.\gradlew.bat jar_26.1.2            # gera apenas o JAR da 26.1.2
.\gradlew.bat runClient_26.1.2      # inicia apenas o cliente da 26.1.2
.\gradlew.bat runServer_26.1.2      # inicia apenas o servidor da 26.1.2
.\gradlew.bat runData_26.1.2        # roda apenas o data gen da 26.1.2
```

No painel Gradle do IntelliJ, as tasks por versão aparecem em
**InfinityNexusMiningDimension > Tasks > jars** (`jar_<versao>`) e
**InfinityNexusMiningDimension > Tasks > runs** (`runClient_<versao>`, `runServer_<versao>`,
`runData_<versao>`) — clique em uma para agir só naquela versão,
sem disparar as tasks agregadas de todas.

No IntelliJ: **File > Open** na pasta raiz e importe como projeto Gradle.

## Adicionar ou atualizar uma versão

- Atualize `neo_version` / `mod_version` no `versions/<mc>/gradle.properties` (ou ajuste
  `minecraft_version_range` / `neo_version_range` se necessário).
- Para portar uma base: crie `src/main/` nela, adicione `META-INF/neoforge.mods.toml` e
  declare as dependências no `build.gradle` dela.
- O JDK 25 é provisionado automaticamente; não é preciso trocar `JAVA_HOME`.
- `.gradle/`, `build/` e `run/` estão no `.gitignore`.
