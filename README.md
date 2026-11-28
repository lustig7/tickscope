# Tickscope

In-game server lag profiler for NeoForge 1.21.1. Shows which block entities, mods and chunks
eat your tick time. See [publish/description.md](publish/description.md) for the user-facing text.

## Build and test

```
./gradlew build                # jar in build/libs/
./gradlew runGameTestServer    # 2 GameTests
./gradlew runServer            # dev server (needs run/eula.txt with eula=true)
```

## Release

```
./gradlew publishMods -PdryRun   # checks everything, uploads nothing
CURSEFORGE_TOKEN=... MODRINTH_TOKEN=... ./gradlew publishMods
```

Fill `curseforge_project_id` and `modrinth_project_id` in `gradle.properties` first. Without both
tokens the task always runs as a dry run. If `publishMods` complains about the configuration
cache, add `--no-configuration-cache`.
