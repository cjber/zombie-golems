<p align="center"><img src="media/icon-400.png" width="128" height="128" alt=""></p>

# Zombie Golems

A Fabric mod for Minecraft 1.21.1 where zombie villagers sometimes raise a hostile **Zombie Golem**, more often when they gather in a group. Zombie golems drop an **Infected Core** that cuts hostile spawns around you while carried.

[![CI](https://github.com/cjber/zombie-golems/actions/workflows/ci.yml/badge.svg)](https://github.com/cjber/zombie-golems/actions/workflows/ci.yml)

![A zombie golem beside a group of zombie villagers, with an Infected Core in the hotbar](docs/screenshots/zombie-golem.png)

## How it works

| | |
|---|---|
| **Zombie Golem** | A mossy hostile golem that attacks players and villagers. It has 100 health, heavy melee hits and iron golem resilience. |
| **Rising from infected villagers** | Every 5 seconds loaded zombie villagers have a chance to raise a golem beside them. One villager has a 1% chance; each additional zombie villager within 16 blocks adds 1%, up to 10%. At most 2 zombie golems stay near a group within 32 blocks. |
| **Infected Core** | Zombie golems drop an Infected Core. Carrying one in your inventory reduces hostile natural spawns within 32 blocks by 75%. |

Tune chances, radii, the spawn interval and the core reduction in `config/zombiegolems.json`. The mod works with the defaults if no config file exists.

## Install

Needs Minecraft 1.21.1 with [Fabric Loader](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api). Put the jar in your `mods` folder.

## Build from source

```sh
./gradlew build        # jar in build/libs
./gradlew runGametest  # headless server game tests
./gradlew runClient    # the game with the mod loaded
```

[Contributing](https://github.com/cjber/.github/blob/main/CONTRIBUTING.md) ·
[Security](https://github.com/cjber/.github/blob/main/SECURITY.md) · [MIT licence](LICENSE)
