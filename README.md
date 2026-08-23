# Role Selection

Forge mod for Minecraft 1.20.1 that gives each player a configurable starting role on their first login.

Current release: **1.0.1**.

Players can either:

- receive one default role automatically
- choose from multiple configured roles in a first-login selection UI

Each role can define:

- inventory items
- fixed hotbar or inventory slots
- armor
- offhand items
- potion or status effects
- optional item NBT for custom items like configured potions

## Features

- One-time role grant per player using persistent player data
- Optional first-login role selection screen
- Per-role JSON5 config files for easier editing
- Shared JSON5 settings file for global behavior
- Supports effects like `minecraft:speed`, `minecraft:strength`, `minecraft:absorption`, `minecraft:regeneration`, and more
- Supports fixed slot placement with fallback to inventory or dropping if full
- Supports optional inventory clearing before the role is applied
- Supports optional armor replacement behavior
- Protects first-time players from damage and hostile targeting while the role picker is open
- Keeps protection active for 10 seconds after a role is selected so the world can finish loading safely

## Compatibility

- Minecraft: `1.20.1`
- Forge: `47.4.10+`
- Java: `17`

## Build

Run:

```bash
./gradlew build
```

Built jar:

- `build/libs/roleselection-1.0.1.jar`

## How It Works

On the first world login for a player, the mod checks whether that player has already received a starting role.

- If the player already got a role, nothing happens
- If selection is enabled and more than one role exists, the player sees the role selection UI
- If selection is disabled, or only one role is available, the default role is applied automatically
- While selection is pending, incoming attacks are canceled and hostile mobs cannot acquire the player as a target
- After selection, the player remains protected for 10 seconds

The chosen role is only granted once per player.

## Config Layout

The mod creates these files on first run:

- `config/roleselection.json5`
- `config/roleselection/roles/basic.json5`
- `config/roleselection/roles/tank.json5`
- `config/roleselection/roles/healer.json5`
- `config/roleselection/roles/farmer.json5`
- `config/roleselection/roles/scout.json5`

Use `roleselection.json5` for global settings and the `roles/` folder for one file per role.

## Main Config

Path:

- `config/roleselection.json5`

Default structure:

```json5
{
  "enabled": true,
  "allowSelection": true,
  "clearInventoryBeforeApply": false,
  "replaceArmorSlots": true,
  "defaultRoleId": "basic",
  "selectionTitle": "Choose Your Starting Role",
  "selectionSubtitle": "Select one starting role for your first login.",
  "roleFiles": [
    "roleselection/roles/basic.json5",
    "roleselection/roles/tank.json5",
    "roleselection/roles/healer.json5",
    "roleselection/roles/farmer.json5",
    "roleselection/roles/scout.json5"
  ]
}
```

### Main Config Fields

- `enabled`: master on/off switch for the mod
- `allowSelection`: if `true`, players can choose a role when more than one role is configured
- `clearInventoryBeforeApply`: if `true`, clears inventory, armor, and offhand before applying the role
- `replaceArmorSlots`: if `true`, equipped armor from the role replaces existing armor; if `false`, conflicting armor is added to inventory instead
- `defaultRoleId`: role id used when selection is disabled or only one role is available
- `selectionTitle`: title shown in the first-login role picker
- `selectionSubtitle`: subtitle shown in the first-login role picker
- `roleFiles`: list of role files to load

## Role File Format

Each role lives in its own file inside `config/roleselection/roles/`.

Example:

```json5
{
  "id": "tank",
  "name": "Tank",
  "description": "Frontline protection with shield, food, and extra durability.",
  "armor": {
    "head": { "item": "minecraft:iron_helmet" },
    "chest": { "item": "minecraft:iron_chestplate" },
    "legs": { "item": "minecraft:iron_leggings" },
    "feet": { "item": "minecraft:iron_boots" }
  },
  "offhand": { "item": "minecraft:shield" },
  "items": [
    { "item": "minecraft:iron_sword", "count": 1, "slot": 0 },
    { "item": "minecraft:stone_pickaxe", "count": 1, "slot": 1 },
    { "item": "minecraft:stone_axe", "count": 1, "slot": 2 },
    { "item": "minecraft:stone_shovel", "count": 1, "slot": 3 },
    { "item": "minecraft:bread", "count": 16, "slot": 4 },
    { "item": "minecraft:cobblestone", "count": 48, "slot": 5 },
    { "item": "minecraft:oak_sapling", "count": 4, "slot": 6 },
    { "item": "minecraft:wheat_seeds", "count": 16, "slot": 7 }
  ],
  "effects": [
    { "effect": "minecraft:absorption", "duration": 3600, "amplifier": 1 }
  ]
}
```

### Role Fields

- `id`: internal id used by `defaultRoleId` and selection handling
- `name`: display name shown in the UI
- `description`: short explanation shown in the UI
- `armor`: optional armor entries for `head`, `chest`, `legs`, and `feet`
- `offhand`: optional offhand item
- `items`: list of regular inventory items
- `effects`: list of potion or status effects

## Item Format

An item entry can be used in `items`, `armor`, or `offhand`.

```json5
{
  "item": "minecraft:bread",
  "count": 16,
  "slot": 3,
  "nbt": "{CustomModelData:1}"
}
```

### Item Fields

- `item`: item id
- `count`: stack size, default `1`
- `slot`: optional inventory slot index
- `nbt`: optional SNBT string applied to the item stack

### Slot Notes

- `0` to `8` are the hotbar
- larger values target later inventory slots
- if the requested slot is occupied, the item is added normally to inventory
- if inventory is full, the item is dropped near the player

## Effect Format

```json5
{
  "effect": "minecraft:speed",
  "duration": 3600,
  "amplifier": 0,
  "ambient": false,
  "visible": true,
  "showIcon": true
}
```

### Effect Fields

- `effect`: effect id
- `duration`: duration in ticks
- `amplifier`: zero-based amplifier, so `0` means level I
- `ambient`: optional, default `false`
- `visible`: optional, default `true`
- `showIcon`: optional, default `true`

## Included Example Roles

The default generated configs include:

- `basic`
- `tank`
- `healer`
- `farmer`
- `scout`

Each included role starts with basic survival coverage: a shovel, axe, pickaxe, food, armor, building material, a sapling, and seeds.

These are intended as examples and can be edited, removed, or replaced.

## Adding A New Role

1. Create a new file in `config/roleselection/roles/`, for example `builder.json5`
2. Give it a unique `"id"`
3. Add that file path to the `roleFiles` list in `config/roleselection.json5`
4. Restart the game or server

## Removing A Role

1. Remove its path from `roleFiles`
2. Optionally delete the role file
3. Make sure `defaultRoleId` still points to a valid role if selection is disabled

## Example Custom Role

```json5
{
  "id": "miner",
  "name": "Miner",
  "description": "Mining-focused start with tools, torches, and cave support.",
  "armor": {
    "head": { "item": "minecraft:iron_helmet" },
    "feet": { "item": "minecraft:iron_boots" }
  },
  "items": [
    { "item": "minecraft:iron_pickaxe", "count": 1, "slot": 0 },
    { "item": "minecraft:stone_shovel", "count": 1, "slot": 1 },
    { "item": "minecraft:stone_axe", "count": 1, "slot": 2 },
    { "item": "minecraft:torch", "count": 64, "slot": 3 },
    { "item": "minecraft:bread", "count": 16, "slot": 4 },
    { "item": "minecraft:cobblestone", "count": 64, "slot": 5 },
    { "item": "minecraft:oak_sapling", "count": 4, "slot": 6 },
    { "item": "minecraft:wheat_seeds", "count": 16, "slot": 7 },
    { "item": "minecraft:water_bucket", "count": 1, "slot": 8 }
  ],
  "effects": [
    { "effect": "minecraft:night_vision", "duration": 2400, "amplifier": 0 },
    { "effect": "minecraft:haste", "duration": 2400, "amplifier": 0 }
  ]
}
```

## Notes

- Role data is stored in persistent player NBT so the role is not reapplied on every login
- If a configured item or effect id is invalid, that specific entry is skipped
- If a role file is malformed, it may fail to load and not appear in the selection UI
- The config parser accepts JSON5-style comments and trailing commas

## Development

Useful commands:

```bash
./gradlew build
./gradlew runClient
./gradlew runServer
```

Main code locations:

- `src/main/java/com/dividedby0/roleselection/RoleSelectionMod.java`
- `src/main/java/com/dividedby0/roleselection/RoleSelectionHandler.java`
- `src/main/java/com/dividedby0/roleselection/config/RoleSelectionConfigData.java`
- `src/main/java/com/dividedby0/roleselection/client/RoleSelectionScreen.java`
- `src/main/java/com/dividedby0/roleselection/network/RoleSelectionNetwork.java`

## Project Links

- Repository: https://github.com/0divMods/RoleSelection
- Issues: https://github.com/0divMods/RoleSelection/issues
