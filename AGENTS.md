# AGENTS.md

Zombie Golems is a Fabric mod for Minecraft 1.21.1 (Java 21) that answers
https://peon.gg/requests/27: zombie villagers sometimes raise zombie golems, more often in groups, and
an Infected Core cuts hostile spawns nearby.

## Commands

```sh
./gradlew spotlessApply        # format (google-java-format)
./gradlew spotlessCheck build  # the gate: format, compile with -Xlint:all -Werror, unit tests, jar in build/libs
./gradlew runGametest          # headless server game tests
./gradlew runClient            # the game with the mod loaded
```

## Conventions

- Common code (`src/main`) never imports client classes; client-only code lives in `src/client`.
- Every tunable value lives in the config with a default; the mod works with no config file present.
- Keep chance and area logic free of Minecraft types where it can be, so JUnit covers it without a game.
- Every user-facing change adds a bullet under `## [Unreleased]` in CHANGELOG.md.

## Standards

- `repo-standards`: the RS-* requirements every cjber repo meets; its `audit.py` checks this repo.
