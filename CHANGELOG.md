# Changelog

All notable changes to this project will be documented in this file.

The format is based on Keep a Changelog,
and this project adheres to Semantic Versioning.

## [1.0.1] - 2026-08-23

### Added
- Protected first-time players from attacks while role selection is pending.
- Prevented hostile mobs from targeting players who are still choosing a role.
- Added a 10-second protection window after selection completes.

### Fixed
- Prevented players from being killed by nearby mobs while the first-login role screen is open or immediately after it closes.

## [1.0.0] - 2026-06-29

### Added
- Initial release of Role Selection for Forge 1.20.1.
- Gives each player a configurable starting role on their first login.
- Supports automatic default-role assignment or a first-login role selection UI.
- Loads shared settings from `roleselection.json5` and individual role definitions from separate JSON5 files.
- Supports configurable inventory items, armor, offhand items, potion effects, and optional item NBT.
- Adds fuller starter role defaults with basic survival tools, food, building materials, saplings, and seeds.
- Added a polished mod logo and Forge `logoFile` metadata for mod lists and publish pages.
- Added project links to publish metadata and README.
