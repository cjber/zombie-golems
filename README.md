<p align="center"><img src="media/icon-400.png" width="128" height="128" alt=""></p>

# Zombie Golems

Zombie villagers sometimes raise a hostile Zombie Golem, more often when they gather in a group. Defeat it for an Infected Core: keep the core in your inventory and fewer hostile mobs spawn around you.

[![CI](https://github.com/cjber/zombie-golems/actions/workflows/ci.yml/badge.svg)](https://github.com/cjber/zombie-golems/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/cjber/zombie-golems)](https://github.com/cjber/zombie-golems/releases)

![A Zombie Golem with four zombie villagers in a plains village at dusk](docs/screenshots/zombie-golem.png)

*A Zombie Golem with four zombie villagers in a plains village at dusk, with houses and torches around them.*

## Install

Needs Minecraft 1.21.1, [Fabric Loader](https://fabricmc.net/use/) 0.20.1 or newer and [Fabric API](https://modrinth.com/mod/fabric-api). Put the jar in your `mods` folder. Install it on both the server and the client; the mod works in singleplayer and on multiplayer servers.

## Quick start

Find a group of zombie villagers, for example in a zombie village, and wait. After a few cycles a Zombie Golem rises beside them with a puff of smoke. Kill it, pick up the Infected Core and keep it in your inventory. The Zombie Golem spawn egg is in the Spawn Eggs creative tab.

## The Zombie Golem

A Zombie Golem is a mossy, hostile Iron Golem with 100 health and 15 attack damage that shrugs off knockback. It attacks players and villagers, and village Iron Golems fight back. It drops an Infected Core, 2 to 4 iron ingots (Looting adds more) and up to 2 poppies.

![Smoke rising where a Zombie Golem appears between four zombie villagers](docs/screenshots/golem-rising.png)

*A Zombie Golem rising between four zombie villagers, with the smoke that marks it.*

Every 5 seconds each adult zombie villager has a chance to raise a golem beside it. A lone villager has 1%, each other zombie villager within 16 blocks adds 1%, up to 10%. At most 2 Zombie Golems stay within 32 blocks of a group. Peaceful difficulty stops golems rising.

Zombie Golems also spread:

- An Iron Golem killed by a zombie, husk, drowned, zombie villager or Zombie Golem has a 50% chance to rise again as a Zombie Golem.
- A villager killed by a Zombie Golem becomes a zombie villager on the same terms as a zombie kill: never on Easy, half the time on Normal, always on Hard.

## Curing a Zombie Golem

Cure a golem the way you cure a zombie villager. Splash it with a Potion of Weakness, then use a golden apple or an iron block on it. It stops attacking, glows with the Strength swirl, and after 3 minutes turns back into an ordinary Iron Golem.

![A Zombie Golem surrounded by the swirl of a cure in progress](docs/screenshots/golem-curing.png)

*A Zombie Golem part way through a cure, with the Strength swirl around it.*

## The Infected Core

Carry an Infected Core anywhere in your inventory and hostile natural spawns within 32 blocks of you are cancelled 75% of the time. Mobs from spawners, eggs and commands are not affected. The tooltip shows the current radius and reduction. Two advancements track defeating a Zombie Golem and picking up its core.

![An Infected Core and iron ingots on the ground where a Zombie Golem fell](docs/screenshots/infected-core-drop.png)

*The drops of a defeated Zombie Golem: an Infected Core, iron ingots and poppies.*

![The Infected Core tooltip in the inventory over a plains village in daylight](docs/screenshots/infected-core-tooltip.png)

*The Infected Core tooltip shows that carrying it cuts hostile spawns within 32 blocks by 75%.*

![An Iron Golem and a Zombie Golem facing each other on a path in a plains village in daylight](docs/screenshots/iron-golem-vs-zombie-golem.png)

*An Iron Golem and a Zombie Golem facing each other on a path in a plains village in daylight.*

![The advancements screen over a plains village with both Zombie Golems advancements completed](docs/screenshots/advancements.png)

*The advancements screen with Rust and Moss and Core Collection completed and the Core Collection description open.*

## Config

Edit `config/zombiegolems.json` in your Minecraft folder. Defaults work with no config file present; out of range values are clamped on load.

| Key | Default | What it changes |
|---|---|---|
| `spawnIntervalTicks` | `100` | Ticks between golem rising cycles (5 seconds at 20 ticks per second) |
| `villagerScanRadius` | `16.0` | Blocks around each zombie villager that count towards the group size |
| `baseSpawnChance` | `0.01` | Chance for a lone zombie villager to raise a golem |
| `perExtraVillagerChance` | `0.01` | Extra chance per nearby zombie villager |
| `maxSpawnChance` | `0.10` | Upper limit on the rising chance |
| `maxGolemsNearby` | `2` | Golems allowed near a group; 0 stops new golems rising |
| `golemCheckRadius` | `32.0` | Blocks checked when counting nearby Zombie Golems |
| `golemMaxHealth` | `100.0` | Zombie Golem maximum health |
| `golemAttackDamage` | `15.0` | Zombie Golem melee damage |
| `golemMovementSpeed` | `0.25` | Zombie Golem movement speed |
| `cureTicks` | `3600` | Ticks a cure takes (3 minutes) |
| `ironGolemInfectionChance` | `0.5` | Chance an Iron Golem killed by an infector rises as a Zombie Golem; 0 turns it off |
| `golemsInfectVillagers` | `true` | Whether villagers killed by a Zombie Golem become zombie villagers |
| `coreRadius` | `32.0` | Blocks around a player carrying an Infected Core |
| `coreSpawnReduction` | `0.75` | Fraction of hostile natural spawns cancelled in that radius |

## Compatibility

Minecraft 1.21.1 with Fabric Loader and Fabric API. The mod runs on the server and needs the same jar on the client for the entity model, texture and item sprites. Other mods that replace vanilla mob spawning may bypass the Infected Core spawn reduction.

Other mods can opt in or out with data pack tags under `data/zombiegolems/tags/`. Add or remove entries in:

- `entity_type/golem_raisers`: mobs that can raise a Zombie Golem when grouped (zombie villagers).
- `entity_type/golem_infectors`: mobs whose kills turn an infectable golem into a Zombie Golem (zombie, husk, drowned, zombie villager, Zombie Golem).
- `entity_type/infectable_golems`: golems that can be turned (Iron Golem).
- `item/golem_cures`: items that start a cure on a weakened Zombie Golem (golden apple, iron block).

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
