<p align="center"><img src="media/icon-400.png" width="128" height="128" alt=""></p>

# Zombie Golems

Zombie Golems is a Fabric mod for Minecraft 1.21.1. Zombie villagers sometimes raise a hostile Zombie Golem, more often when they gather in a group, and zombie golems drop an Infected Core that cuts hostile spawns around you while carried.

[![CI](https://github.com/cjber/zombie-golems/actions/workflows/ci.yml/badge.svg)](https://github.com/cjber/zombie-golems/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/cjber/zombie-golems)](https://github.com/cjber/zombie-golems/releases)

![A Zombie Golem with four zombie villagers in a plains village at dusk](docs/screenshots/zombie-golem.png)

*A Zombie Golem with four zombie villagers in a plains village at dusk, with houses and torches around them.*

## Install

Needs Minecraft 1.21.1, [Fabric Loader](https://fabricmc.net/use/) 0.20.1 or newer and [Fabric API](https://modrinth.com/mod/fabric-api). Put the jar in your `mods` folder. Install it on both the server and the client.

## Quick start

Find a group of zombie villagers and wait. After a few cycles a Zombie Golem rises beside them with a puff of smoke and a conversion sound. Kill it, pick up the Infected Core and keep it in your inventory: hostile natural spawns near you become much rarer, and the tooltip shows the current radius and reduction. The Zombie Golem spawn egg is in the Spawn Eggs creative tab.

## Features

| | |
|---|---|
| **Zombie Golem** | A mossy hostile golem with 100 health, 15 attack damage, heavy knockback resistance and iron golem toughness. It attacks players and villagers. Village iron golems fight back against it. |
| **Rising from infected villagers** | Every 5 seconds loaded adult zombie villagers have a chance to raise a golem beside them. One villager has a 1% chance; each additional zombie villager within 16 blocks adds 1%, up to 10%. At most 2 zombie golems stay near a group within 32 blocks. Peaceful difficulty stops golem rising. |
| **Infected Core** | Zombie golems always drop an Infected Core, along with 2 to 4 iron ingots and 0 to 2 poppies. Looting adds extra iron ingots. Carrying an Infected Core in your inventory reduces hostile natural monster spawns within 32 blocks by 75%. |
| **Advancements** | Two advancements track defeating a Zombie Golem and collecting an Infected Core. |

## Screenshots

![An Iron Golem and a Zombie Golem facing each other on a path in a plains village in daylight](docs/screenshots/iron-golem-vs-zombie-golem.png)

*An Iron Golem and a Zombie Golem facing each other on a path in a plains village in daylight.*

![The Infected Core tooltip in the inventory over a plains village in daylight](docs/screenshots/infected-core-tooltip.png)

*The Infected Core tooltip in the inventory over a plains village shows that carrying it cuts hostile spawns within 32 blocks by 75%.*

![The advancements screen over a plains village with both Zombie Golems advancements completed](docs/screenshots/advancements.png)

*The advancements screen over a plains village with Rust and Moss and Core Collection completed and the Core Collection description open.*

## Config

Edit `config/zombiegolems.json` in your Minecraft folder. Defaults work with no config file present; out of range values are clamped on load.

| Key | Default | What it changes |
|---|---|---|
| `spawnIntervalTicks` | `100` | Ticks between golem rising cycles (5 seconds at 20 ticks per second) |
| `villagerScanRadius` | `16.0` | Blocks around each zombie villager that count towards the group size |
| `baseSpawnChance` | `0.01` | Chance for a lone zombie villager to raise a golem |
| `perExtraVillagerChance` | `0.01` | Extra chance per nearby zombie villager |
| `maxSpawnChance` | `0.10` | Upper limit on the rising chance |
| `maxGolemsNearby` | `2` | Golems allowed near a group; set to 0 to stop new golems rising |
| `golemCheckRadius` | `32.0` | Blocks checked when counting nearby zombie golems |
| `golemMaxHealth` | `100.0` | Zombie Golem maximum health |
| `golemAttackDamage` | `15.0` | Zombie Golem melee damage |
| `golemMovementSpeed` | `0.25` | Zombie Golem movement speed |
| `coreRadius` | `32.0` | Blocks around a player carrying an Infected Core |
| `coreSpawnReduction` | `0.75` | Fraction of hostile natural spawns cancelled in that radius |

## Compatibility

Minecraft 1.21.1 with Fabric Loader and Fabric API. The mod runs on the server and needs the same jar on the client for the entity model, texture and item sprites. It works in singleplayer and on multiplayer servers. Other mods that replace vanilla mob spawning may bypass the Infected Core spawn reduction.

## Development

```sh
./gradlew spotlessApply        # format (google-java-format)
./gradlew spotlessCheck build  # format check, compile with warnings as errors, unit tests, jar in build/libs
./gradlew runGametest          # headless server game tests
./gradlew runClient            # the game with the mod loaded
scripts/capture.sh             # rebuild docs/screenshots on Xvfb
```

Pure spawning, suppression and config rules live under `src/main/java/dev/cjber/zombiegolems/logic` and `config` with JUnit coverage. Game behaviour is covered by Fabric gametests in `src/gametest`.

[Contributing](https://github.com/cjber/.github/blob/main/CONTRIBUTING.md) ·
[Security](https://github.com/cjber/.github/blob/main/SECURITY.md) ·
[Third party notices](THIRD_PARTY.md) ·
[MIT licence](LICENSE)
