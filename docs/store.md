# Zombie Golems

Zombie villagers sometimes raise a hostile Zombie Golem, more often when they gather in a group. Defeat it for an Infected Core: keep the core in your inventory and fewer hostile mobs spawn around you.

## The Zombie Golem

A Zombie Golem is a mossy, hostile Iron Golem with 100 health and 15 attack damage that shrugs off knockback. It attacks players and villagers, and village Iron Golems fight back. It drops an Infected Core, 2 to 4 iron ingots (Looting adds more) and up to 2 poppies.

Every 5 seconds each adult zombie villager has a chance to raise a golem beside it. A lone villager has 1%, each other zombie villager within 16 blocks adds 1%, up to 10%. At most 2 Zombie Golems stay within 32 blocks of a group. Peaceful difficulty stops golems rising.

Zombie Golems also spread. An Iron Golem killed by a zombie, husk, drowned, zombie villager or Zombie Golem has a 50% chance to rise again as a Zombie Golem. A villager killed by a Zombie Golem becomes a zombie villager on the same terms as a zombie kill: never on Easy, half the time on Normal, always on Hard.

## Curing a Zombie Golem

Splash a Zombie Golem with a Potion of Weakness, then use a golden apple or an iron block on it. It stops attacking and after 3 minutes turns back into an ordinary Iron Golem.

## The Infected Core

Carry an Infected Core anywhere in your inventory and hostile natural spawns within 32 blocks of you are cancelled 75% of the time. Mobs from spawners, eggs and commands are not affected. The tooltip shows the current radius and reduction. Two advancements track defeating a Zombie Golem and picking up its core.

## Config

Edit `config/zombiegolems.json` in your Minecraft folder to change the rising chance, interval and group radius, the nearby golem cap, golem health, damage and speed, the cure time, the infection of Iron Golems and villagers, or the Infected Core radius and reduction. The defaults work without a config file.

Data pack tags under `data/zombiegolems/tags/` let other mods opt in or out: `entity_type/golem_raisers`, `entity_type/golem_infectors`, `entity_type/infectable_golems` and `item/golem_cures`.

## Requirements

- Minecraft 1.21.1
- Fabric Loader 0.20.1 or newer
- Fabric API

Install on both server and client. The mod works in singleplayer and on multiplayer servers.

## Gallery

| File | Title | Caption |
|---|---|---|
| screenshots/zombie-golem.png | Zombie Golem | A Zombie Golem with four zombie villagers in a plains village at dusk, with houses and torches around them. |
| screenshots/golem-rising.png | Rising | A Zombie Golem rising between four zombie villagers, with the smoke that marks it. |
| screenshots/golem-curing.png | Curing | A Zombie Golem part way through a cure, with the Strength swirl around it. |
| screenshots/infected-core-drop.png | Drops | The drops of a defeated Zombie Golem: an Infected Core, iron ingots and poppies. |
| screenshots/iron-golem-vs-zombie-golem.png | Iron Golem and Zombie Golem | An Iron Golem and a Zombie Golem facing each other on a path in a plains village in daylight. |
| screenshots/infected-core-tooltip.png | Infected Core | The Infected Core tooltip shows that carrying it cuts hostile spawns within 32 blocks by 75%. |
| screenshots/advancements.png | Advancements | The advancements screen with Rust and Moss and Core Collection completed and the Core Collection description open. |
