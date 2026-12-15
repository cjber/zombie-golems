# Changelog

All notable changes to this project are documented here, in [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) form.

## [Unreleased]

## [0.1.0] - 2026-12-15

### Added

- Zombie Golem, a hostile mossy iron golem that attacks players and villagers.
- Zombie villagers near each other sometimes raise a Zombie Golem, more often with more of them around and capped near each group.
- Infected Core item dropped by Zombie Golems; carrying one in your inventory cuts hostile natural spawns within 32 blocks by 75%.
- Zombie Golem spawn egg, item and entity textures, lang strings and mod icon.
- `config/zombiegolems.json` for spawn chances, radii, interval, golem cap and core reduction.
- Server game tests for golem spawning from a group, the Infected Core drop and core spawn suppression.
