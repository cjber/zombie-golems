# Changelog

All notable changes to this project are documented here, in [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) form.

## [Unreleased]

### Added

- Zombie Golems now drop 2 to 4 iron ingots and 0 to 2 poppies as well as an Infected Core, with Looting adding extra iron ingots.
- Zombie Golems attack village iron golems, which fight back.
- Two advancements for defeating a Zombie Golem and collecting an Infected Core.
- Config options for Zombie Golem health, attack damage and movement speed; `maxGolemsNearby` can be set to 0 to stop new golems rising.
- Smoke particles when a Zombie Golem rises.
- The Infected Core tooltip now shows the configured radius and spawn reduction.
- Unit tests for config clamping and edge cases, and game tests for the golem cap, peaceful difficulty, baby villagers, loot, targeting, spawn egg and advancements.
- Store description and metadata under `docs/`, third party notices and standards documentation.
- Real in-game screenshots in the README and store description covering a Zombie Golem with zombie villagers, an Iron Golem facing a Zombie Golem, the Infected Core tooltip and the advancements screen.

### Changed

- The Zombie Golem texture is redrawn pixel by pixel from the Iron Golem UV layout and shading with a sick grey-green iron palette, moss, rot, exposed cracks, vines and a zombie face, and the mod icon and README and store screenshots are rebuilt from it.
- The README and store screenshots are recaptured in a natural plains village at dusk and in daylight.
- The mod icon is rebuilt from the Zombie Golem entity texture and Infected Core sprite.
- The README and store description explain config keys, compatibility and multiplayer behaviour.
- Release workflow checks the version field and runs tests; store upload only runs when the token is configured.

## [0.1.0] - 2026-12-15

### Added

- Zombie Golem, a hostile mossy iron golem that attacks players and villagers.
- Zombie villagers near each other sometimes raise a Zombie Golem, more often with more of them around and capped near each group.
- Infected Core item dropped by Zombie Golems; carrying one in your inventory cuts hostile natural spawns within 32 blocks by 75%.
- Zombie Golem spawn egg, item and entity textures, lang strings and mod icon.
- `config/zombiegolems.json` for spawn chances, radii, interval, golem cap and core reduction.
- Server game tests for golem spawning from a group, the Infected Core drop and core spawn suppression.
