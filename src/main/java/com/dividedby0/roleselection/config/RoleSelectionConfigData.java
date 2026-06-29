package com.dividedby0.roleselection.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public record RoleSelectionConfigData(
    boolean enabled,
    boolean allowSelection,
    boolean clearInventoryBeforeApply,
    boolean replaceArmorSlots,
    String defaultRoleId,
    String selectionTitle,
    String selectionSubtitle,
    List<String> roleFiles,
    List<RoleDefinition> roles
) {
    private static final Gson GSON = new GsonBuilder().create();
    private static final String MAIN_CONFIG_FILENAME = "roleselection.json5";
    private static final String ROLE_DIRECTORY_NAME = "roleselection/roles";

    public static RoleSelectionConfigData load(Path configDir) {
        Path mainConfigPath = configDir.resolve(MAIN_CONFIG_FILENAME);
        Path roleDirectory = configDir.resolve(ROLE_DIRECTORY_NAME);
        writeDefaultsIfNeeded(mainConfigPath, roleDirectory);

        try {
            MainConfigFile main = GSON.fromJson(cleanJson5(Files.readString(mainConfigPath)), MainConfigFile.class);
            return normalize(configDir, roleDirectory, main);
        } catch (IOException | JsonParseException exception) {
            exception.printStackTrace();
            return defaultData(configDir, roleDirectory);
        }
    }

    public boolean shouldAllowSelection() {
        return allowSelection && roles.size() > 1;
    }

    public RoleDefinition resolveAutomaticRole() {
        RoleDefinition configured = findRole(defaultRoleId);
        if (configured != null) {
            return configured;
        }
        return roles.isEmpty() ? null : roles.get(0);
    }

    public RoleDefinition findRole(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        for (RoleDefinition role : roles) {
            if (role.id.equalsIgnoreCase(id)) {
                return role;
            }
        }
        return null;
    }

    private static RoleSelectionConfigData normalize(Path configDir, Path roleDirectory, MainConfigFile raw) {
        MainConfigFile main = raw == null ? new MainConfigFile() : raw;
        List<String> configuredFiles = collectRoleFiles(configDir, roleDirectory, main.roleFiles);
        List<RoleDefinition> roles = new ArrayList<>();

        for (String relativePath : configuredFiles) {
            RoleDefinition role = loadRoleFile(configDir.resolve(relativePath));
            if (role != null) {
                roles.add(role);
            }
        }

        return new RoleSelectionConfigData(
            main.enabled == null || main.enabled,
            main.allowSelection == null || main.allowSelection,
            main.clearInventoryBeforeApply != null && main.clearInventoryBeforeApply,
            main.replaceArmorSlots == null || main.replaceArmorSlots,
            isBlank(main.defaultRoleId) ? "basic" : main.defaultRoleId.trim(),
            isBlank(main.selectionTitle) ? "Choose Your Starting Role" : main.selectionTitle.trim(),
            isBlank(main.selectionSubtitle)
                ? "Select one starting role for your first login."
                : main.selectionSubtitle.trim(),
            Collections.unmodifiableList(configuredFiles),
            Collections.unmodifiableList(roles)
        );
    }

    private static RoleSelectionConfigData defaultData(Path configDir, Path roleDirectory) {
        return normalize(configDir, roleDirectory, new MainConfigFile());
    }

    private static RoleDefinition loadRoleFile(Path roleFilePath) {
        try {
            RoleFile raw = GSON.fromJson(cleanJson5(Files.readString(roleFilePath)), RoleFile.class);
            return RoleDefinition.normalize(raw);
        } catch (IOException | JsonParseException exception) {
            exception.printStackTrace();
            return null;
        }
    }

    private static List<String> collectRoleFiles(Path configDir, Path roleDirectory, List<String> configuredFiles) {
        List<String> result = new ArrayList<>();
        if (configuredFiles != null) {
            for (String configuredFile : configuredFiles) {
                if (configuredFile == null || configuredFile.isBlank()) {
                    continue;
                }
                result.add(configuredFile.trim());
            }
        }

        if (!result.isEmpty()) {
            return result;
        }

        try {
            if (Files.exists(roleDirectory)) {
                try (var paths = Files.list(roleDirectory)) {
                    paths.filter(path -> path.getFileName().toString().endsWith(".json5"))
                        .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                        .forEach(path -> result.add(configDir.relativize(path).toString().replace('\\', '/')));
                }
            }
        } catch (IOException exception) {
            exception.printStackTrace();
        }
        return result;
    }

    private static void writeDefaultsIfNeeded(Path mainConfigPath, Path roleDirectory) {
        try {
            Files.createDirectories(roleDirectory);
            if (!Files.exists(mainConfigPath)) {
                Files.writeString(mainConfigPath, DEFAULT_MAIN_CONFIG);
            }
            writeRoleIfMissing(roleDirectory.resolve("basic.json5"), DEFAULT_BASIC_ROLE);
            writeRoleIfMissing(roleDirectory.resolve("tank.json5"), DEFAULT_TANK_ROLE);
            writeRoleIfMissing(roleDirectory.resolve("healer.json5"), DEFAULT_HEALER_ROLE);
            writeRoleIfMissing(roleDirectory.resolve("farmer.json5"), DEFAULT_FARMER_ROLE);
            writeRoleIfMissing(roleDirectory.resolve("scout.json5"), DEFAULT_SCOUT_ROLE);
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    private static void writeRoleIfMissing(Path rolePath, String contents) throws IOException {
        if (!Files.exists(rolePath)) {
            Files.writeString(rolePath, contents);
        }
    }

    private static String cleanJson5(String raw) {
        String withoutBlockComments = raw.replaceAll("(?s)/\\*.*?\\*/", "");
        String withoutLineComments = withoutBlockComments.replaceAll("(?m)//.*$", "");
        return withoutLineComments.replaceAll(",\\s*([}\\]])", "$1");
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public record RoleSelectionOption(
        String id,
        String name,
        String description,
        String itemSummary,
        String effectSummary
    ) {
    }

    public static final class MainConfigFile {
        public Boolean enabled = true;
        public Boolean allowSelection = true;
        public Boolean clearInventoryBeforeApply = false;
        public Boolean replaceArmorSlots = true;
        public String defaultRoleId = "basic";
        public String selectionTitle = "Choose Your Starting Role";
        public String selectionSubtitle = "Select one starting role for your first login.";
        public List<String> roleFiles = List.of(
            "roleselection/roles/basic.json5",
            "roleselection/roles/tank.json5",
            "roleselection/roles/healer.json5",
            "roleselection/roles/farmer.json5",
            "roleselection/roles/scout.json5"
        );
    }

    public static final class RoleFile {
        public String id;
        public String name;
        public String description;
        public ArmorDefinition armor = new ArmorDefinition();
        public RoleItemDefinition offhand;
        public List<RoleItemDefinition> items = new ArrayList<>();
        public List<RoleEffectDefinition> effects = new ArrayList<>();
    }

    public static final class RoleDefinition {
        public String id;
        public String name;
        public String description;
        public ArmorDefinition armor = new ArmorDefinition();
        public RoleItemDefinition offhand;
        public List<RoleItemDefinition> items = new ArrayList<>();
        public List<RoleEffectDefinition> effects = new ArrayList<>();

        public String id() { return id; }
        public String name() { return name; }
        public String description() { return description; }
        public ArmorDefinition armor() { return armor; }
        public RoleItemDefinition offhand() { return offhand; }
        public List<RoleItemDefinition> items() { return items; }
        public List<RoleEffectDefinition> effects() { return effects; }

        private static RoleDefinition normalize(RoleFile raw) {
            if (raw == null || isBlank(raw.id)) {
                return null;
            }

            RoleDefinition normalized = new RoleDefinition();
            normalized.id = raw.id.trim();
            normalized.name = isBlank(raw.name) ? raw.id.trim() : raw.name.trim();
            normalized.description = isBlank(raw.description) ? "Custom starting role" : raw.description.trim();
            normalized.armor = raw.armor == null ? new ArmorDefinition() : raw.armor;
            normalized.offhand = RoleItemDefinition.normalize(raw.offhand);
            normalized.items = normalizeItems(raw.items);
            normalized.effects = normalizeEffects(raw.effects);
            return normalized;
        }

        private static List<RoleItemDefinition> normalizeItems(List<RoleItemDefinition> rawItems) {
            List<RoleItemDefinition> normalized = new ArrayList<>();
            if (rawItems == null) {
                return normalized;
            }
            for (RoleItemDefinition rawItem : rawItems) {
                RoleItemDefinition item = RoleItemDefinition.normalize(rawItem);
                if (item != null) {
                    normalized.add(item);
                }
            }
            return normalized;
        }

        private static List<RoleEffectDefinition> normalizeEffects(List<RoleEffectDefinition> rawEffects) {
            List<RoleEffectDefinition> normalized = new ArrayList<>();
            if (rawEffects == null) {
                return normalized;
            }
            for (RoleEffectDefinition rawEffect : rawEffects) {
                RoleEffectDefinition effect = RoleEffectDefinition.normalize(rawEffect);
                if (effect != null) {
                    normalized.add(effect);
                }
            }
            return normalized;
        }
    }

    public static final class ArmorDefinition {
        public RoleItemDefinition head;
        public RoleItemDefinition chest;
        public RoleItemDefinition legs;
        public RoleItemDefinition feet;

        public RoleItemDefinition head() { return RoleItemDefinition.normalize(head); }
        public RoleItemDefinition chest() { return RoleItemDefinition.normalize(chest); }
        public RoleItemDefinition legs() { return RoleItemDefinition.normalize(legs); }
        public RoleItemDefinition feet() { return RoleItemDefinition.normalize(feet); }
    }

    public static final class RoleItemDefinition {
        public String item;
        public Integer count = 1;
        public Integer slot;
        public String nbt;

        public String item() { return item; }
        public int count() { return count == null ? 1 : count; }
        public Integer slot() { return slot; }
        public String nbt() { return nbt; }

        private static RoleItemDefinition normalize(RoleItemDefinition raw) {
            if (raw == null || isBlank(raw.item)) {
                return null;
            }
            RoleItemDefinition normalized = new RoleItemDefinition();
            normalized.item = raw.item.trim();
            normalized.count = raw.count == null ? 1 : Math.max(1, raw.count);
            normalized.slot = raw.slot;
            normalized.nbt = raw.nbt;
            return normalized;
        }
    }

    public static final class RoleEffectDefinition {
        public String effect;
        public Integer duration = 2400;
        public Integer amplifier = 0;
        public Boolean ambient = false;
        public Boolean visible = true;
        public Boolean showIcon = true;

        public String effect() { return effect; }
        public int duration() { return duration == null ? 2400 : duration; }
        public int amplifier() { return amplifier == null ? 0 : amplifier; }
        public boolean ambient() { return ambient != null && ambient; }
        public boolean visible() { return visible == null || visible; }
        public boolean showIcon() { return showIcon == null || showIcon; }

        private static RoleEffectDefinition normalize(RoleEffectDefinition raw) {
            if (raw == null || isBlank(raw.effect)) {
                return null;
            }
            RoleEffectDefinition normalized = new RoleEffectDefinition();
            normalized.effect = raw.effect.trim();
            normalized.duration = raw.duration == null ? 2400 : Math.max(1, raw.duration);
            normalized.amplifier = raw.amplifier == null ? 0 : Math.max(0, raw.amplifier);
            normalized.ambient = raw.ambient != null && raw.ambient;
            normalized.visible = raw.visible == null || raw.visible;
            normalized.showIcon = raw.showIcon == null || raw.showIcon;
            return normalized;
        }
    }

    private static final String DEFAULT_MAIN_CONFIG = """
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
        """;

    private static final String DEFAULT_BASIC_ROLE = """
        {
          "id": "basic",
          "name": "Basic Adventurer",
          "description": "Balanced food, tools, and early combat gear.",
          "armor": {
            "head": { "item": "minecraft:leather_helmet" },
            "chest": { "item": "minecraft:leather_chestplate" },
            "legs": { "item": "minecraft:leather_leggings" },
            "feet": { "item": "minecraft:leather_boots" }
          },
          "items": [
            { "item": "minecraft:stone_sword", "count": 1, "slot": 0 },
            { "item": "minecraft:stone_pickaxe", "count": 1, "slot": 1 },
            { "item": "minecraft:stone_axe", "count": 1, "slot": 2 },
            { "item": "minecraft:stone_shovel", "count": 1, "slot": 3 },
            { "item": "minecraft:bread", "count": 16, "slot": 4 },
            { "item": "minecraft:torch", "count": 32, "slot": 5 },
            { "item": "minecraft:oak_planks", "count": 48, "slot": 6 },
            { "item": "minecraft:oak_sapling", "count": 4, "slot": 7 },
            { "item": "minecraft:wheat_seeds", "count": 16, "slot": 8 }
          ],
          "effects": []
        }
        """;

    private static final String DEFAULT_TANK_ROLE = """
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
            { "item": "minecraft:cooked_beef", "count": 8, "slot": 5 },
            { "item": "minecraft:cobblestone", "count": 48, "slot": 6 },
            { "item": "minecraft:torch", "count": 16, "slot": 7 },
            { "item": "minecraft:oak_sapling", "count": 4, "slot": 8 },
            { "item": "minecraft:wheat_seeds", "count": 16, "slot": 9 }
          ],
          "effects": [
            { "effect": "minecraft:absorption", "duration": 3600, "amplifier": 1 }
          ]
        }
        """;

    private static final String DEFAULT_HEALER_ROLE = """
        {
          "id": "healer",
          "name": "Healer",
          "description": "Support-focused supplies with sustain and short buffs.",
          "armor": {
            "head": { "item": "minecraft:chainmail_helmet" },
            "chest": { "item": "minecraft:chainmail_chestplate" },
            "legs": { "item": "minecraft:chainmail_leggings" },
            "feet": { "item": "minecraft:chainmail_boots" }
          },
          "items": [
            { "item": "minecraft:stone_sword", "count": 1, "slot": 0 },
            { "item": "minecraft:stone_pickaxe", "count": 1, "slot": 1 },
            { "item": "minecraft:stone_axe", "count": 1, "slot": 2 },
            { "item": "minecraft:stone_shovel", "count": 1, "slot": 3 },
            { "item": "minecraft:bread", "count": 20, "slot": 4 },
            { "item": "minecraft:golden_apple", "count": 2, "slot": 5 },
            { "item": "minecraft:splash_potion", "count": 2, "slot": 6, "nbt": "{Potion:\\"minecraft:strong_healing\\"}" },
            { "item": "minecraft:glowstone_dust", "count": 16, "slot": 7 },
            { "item": "minecraft:oak_planks", "count": 32, "slot": 8 },
            { "item": "minecraft:oak_sapling", "count": 4, "slot": 9 },
            { "item": "minecraft:wheat_seeds", "count": 16, "slot": 10 }
          ],
          "effects": [
            { "effect": "minecraft:regeneration", "duration": 1200, "amplifier": 0 },
            { "effect": "minecraft:resistance", "duration": 2400, "amplifier": 0 }
          ]
        }
        """;

    private static final String DEFAULT_FARMER_ROLE = """
        {
          "id": "farmer",
          "name": "Farmer",
          "description": "Seeds, tools, and utility supplies for a quick settlement start.",
          "armor": {
            "head": { "item": "minecraft:leather_helmet" },
            "chest": { "item": "minecraft:leather_chestplate" },
            "legs": { "item": "minecraft:leather_leggings" },
            "feet": { "item": "minecraft:leather_boots" }
          },
          "items": [
            { "item": "minecraft:stone_hoe", "count": 1, "slot": 0 },
            { "item": "minecraft:stone_pickaxe", "count": 1, "slot": 1 },
            { "item": "minecraft:stone_axe", "count": 1, "slot": 2 },
            { "item": "minecraft:stone_shovel", "count": 1, "slot": 3 },
            { "item": "minecraft:bread", "count": 12, "slot": 4 },
            { "item": "minecraft:wheat_seeds", "count": 32, "slot": 5 },
            { "item": "minecraft:carrot", "count": 24, "slot": 6 },
            { "item": "minecraft:potato", "count": 24, "slot": 7 },
            { "item": "minecraft:bone_meal", "count": 16, "slot": 8 },
            { "item": "minecraft:water_bucket", "count": 1, "slot": 9 },
            { "item": "minecraft:oak_planks", "count": 32, "slot": 10 },
            { "item": "minecraft:oak_sapling", "count": 4, "slot": 11 }
          ],
          "effects": [
            { "effect": "minecraft:haste", "duration": 2400, "amplifier": 0 }
          ]
        }
        """;

    private static final String DEFAULT_SCOUT_ROLE = """
        {
          "id": "scout",
          "name": "Scout",
          "description": "Fast exploration with ranged utility and mobility.",
          "armor": {
            "head": { "item": "minecraft:leather_helmet" },
            "chest": { "item": "minecraft:leather_chestplate" },
            "legs": { "item": "minecraft:leather_leggings" },
            "feet": { "item": "minecraft:leather_boots" }
          },
          "items": [
            { "item": "minecraft:stone_sword", "count": 1, "slot": 0 },
            { "item": "minecraft:stone_pickaxe", "count": 1, "slot": 1 },
            { "item": "minecraft:stone_axe", "count": 1, "slot": 2 },
            { "item": "minecraft:stone_shovel", "count": 1, "slot": 3 },
            { "item": "minecraft:bow", "count": 1, "slot": 4 },
            { "item": "minecraft:arrow", "count": 32, "slot": 5 },
            { "item": "minecraft:bread", "count": 16, "slot": 6 },
            { "item": "minecraft:torch", "count": 32, "slot": 7 },
            { "item": "minecraft:oak_boat", "count": 1, "slot": 8 },
            { "item": "minecraft:oak_planks", "count": 32, "slot": 9 },
            { "item": "minecraft:oak_sapling", "count": 4, "slot": 10 },
            { "item": "minecraft:wheat_seeds", "count": 16, "slot": 11 }
          ],
          "effects": [
            { "effect": "minecraft:speed", "duration": 3600, "amplifier": 0 }
          ]
        }
        """;
}
