# AGENTS.md

Zombie Golems is a Fabric mod for Minecraft 1.21.1 (Java 21). It answers
https://peon.gg/requests/27: zombie villagers sometimes raise a hostile Zombie Golem, more often in groups,
and an Infected Core cuts hostile spawns nearby while carried.

## Commands

```sh
./gradlew spotlessApply        # format (google-java-format)
./gradlew spotlessCheck build  # gate: format check, compile with -Xlint:all -Werror, unit tests, jar in build/libs
./gradlew runGametest          # headless server game tests
./gradlew runClient            # client check; use xvfb-run on a headless machine
scripts/capture.sh             # rebuild docs/screenshots on Xvfb in a fresh natural village world
```

Release: bump `version` in `gradle.properties` and add its `CHANGELOG.md` section, commit on `main`, then
push a signed `vX.Y.Z` tag. `.github/workflows/release.yml` checks the tag against the version, builds the
jar and publishes the GitHub release, plus CurseForge when `CURSEFORGE_TOKEN` is set.

## Conventions

- Common code (`src/main`) never imports client classes; client-only code lives in `src/client`.
- Every tunable value lives in `ZombieGolemsConfig` with a default; the mod works with no config file present
  and clamps out-of-range values on load.
- Keep chance, area and config clamping logic free of Minecraft types where possible so JUnit covers it.
- Every user-facing change adds a bullet under `## [Unreleased]` in CHANGELOG.md.
- A mixin states why the loader API cannot do the job.
- `src/capture` is a test-only Fabric mod for `scripts/capture.sh`; it stays out of the release jar.
- Behaviour other mods may want to change is a data pack tag (`data/zombiegolems/tags`), not a hard-coded type check.

## Standards

- `repo-standards`: the RS-* requirements every cjber repo meets; its `audit.py` checks this repo.
- `game-mod`: the MOD-* requirements for cjber game mods.
- `minecraft-mod`: the Fabric commands, test and release details for Minecraft mods.

## Waivers

None.
