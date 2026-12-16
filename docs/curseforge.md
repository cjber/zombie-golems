# Zombie Golems

Zombie villagers sometimes raise a hostile Zombie Golem. The bigger the group of zombie villagers, the more likely a golem rises.

## What it adds

- **Zombie Golem**: a mossy, hostile iron golem with 100 health and heavy melee attacks. It attacks players and villagers.
- **Group rising**: every 5 seconds loaded zombie villagers can raise a golem beside them. One zombie villager has a 1% chance, each extra zombie villager within 16 blocks adds 1%, and the chance caps at 10%. Up to 2 zombie golems stay near a group within 32 blocks.
- **Infected Core**: zombie golems drop an Infected Core. Carrying one in your inventory cuts hostile natural spawns within 32 blocks by 75%.
- **Spawn egg**: Zombie Golem spawn egg in the Spawn Eggs creative tab.

## Config

Edit `config/zombiegolems.json` in your Minecraft folder to change the spawn interval, chances, radii, nearby golem cap and core reduction. Defaults work out of the box.

## Requirements

- Minecraft 1.21.1
- Fabric Loader
- Fabric API

Server and client both need the mod.

## Screenshots

![A zombie golem beside a group of zombie villagers with an Infected Core in the hotbar](screenshots/zombie-golem.png)
