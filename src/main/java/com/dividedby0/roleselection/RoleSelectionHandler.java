package com.dividedby0.roleselection;

import com.dividedby0.roleselection.config.RoleSelectionConfigData;
import com.dividedby0.roleselection.config.RoleSelectionConfigData.RoleDefinition;
import com.dividedby0.roleselection.config.RoleSelectionConfigData.RoleEffectDefinition;
import com.dividedby0.roleselection.config.RoleSelectionConfigData.RoleItemDefinition;
import com.dividedby0.roleselection.config.RoleSelectionConfigData.RoleSelectionOption;
import com.dividedby0.roleselection.network.OpenRoleSelectionPacket;
import com.dividedby0.roleselection.network.RoleSelectionNetwork;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class RoleSelectionHandler {
    private static final String ROLE_GRANTED_KEY = "RoleSelection_Granted";
    private static final String SELECTION_PENDING_KEY = "RoleSelection_Pending";
    private static final String CHOSEN_ROLE_KEY = "RoleSelection_SelectedRole";
    private static final String PROTECTED_UNTIL_KEY = "RoleSelection_ProtectedUntil";
    private static final long POST_SELECTION_PROTECTION_TICKS = 20L * 10L;

    private RoleSelectionHandler() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(RoleSelectionHandler.class);
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        RoleSelectionConfig.load();
        RoleSelectionConfigData config = RoleSelectionConfig.get();
        if (!config.enabled()) {
            return;
        }

        CompoundTag modData = getModData(player);
        if (modData.getBoolean(ROLE_GRANTED_KEY)) {
            return;
        }

        if (modData.getBoolean(SELECTION_PENDING_KEY)) {
            openSelection(player, config);
            return;
        }

        if (config.shouldAllowSelection()) {
            modData.putBoolean(SELECTION_PENDING_KEY, true);
            openSelection(player, config);
            return;
        }

        RoleDefinition role = config.resolveAutomaticRole();
        if (role == null) {
            player.displayClientMessage(Component.translatable("message.roleselection.no_roles"), false);
            return;
        }

        applyChosenRole(player, config, role);
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        CompoundTag originalData = event.getOriginal().getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!originalData.isEmpty()) {
            event.getEntity().getPersistentData().put(Player.PERSISTED_NBT_TAG, originalData.copy());
        }
    }

    @SubscribeEvent
    public static void onPlayerAttacked(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isProtected(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isProtected(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() instanceof ServerPlayer player && isProtected(player)) {
            event.setCanceled(true);
        }
    }

    private static boolean isSelectionPending(ServerPlayer player) {
        return getModData(player).getBoolean(SELECTION_PENDING_KEY)
            && !getModData(player).getBoolean(ROLE_GRANTED_KEY);
    }

    private static boolean isProtected(ServerPlayer player) {
        return isSelectionPending(player)
            || getModData(player).getLong(PROTECTED_UNTIL_KEY) > player.serverLevel().getGameTime();
    }

    public static void handleSelection(ServerPlayer player, String roleId) {
        RoleSelectionConfig.load();
        RoleSelectionConfigData config = RoleSelectionConfig.get();
        CompoundTag modData = getModData(player);
        if (modData.getBoolean(ROLE_GRANTED_KEY)) {
            return;
        }

        RoleDefinition role = config.findRole(roleId);
        if (role == null) {
            player.displayClientMessage(Component.translatable("message.roleselection.invalid_selection"), false);
            if (config.shouldAllowSelection()) {
                modData.putBoolean(SELECTION_PENDING_KEY, true);
                openSelection(player, config);
            }
            return;
        }

        applyChosenRole(player, config, role);
    }

    private static void openSelection(ServerPlayer player, RoleSelectionConfigData config) {
        List<RoleSelectionOption> options = new ArrayList<>();
        for (RoleDefinition role : config.roles()) {
            options.add(new RoleSelectionOption(
                role.id(),
                role.name(),
                role.description(),
                summarizeItems(role),
                summarizeEffects(role)
            ));
        }

        if (options.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.roleselection.no_roles"), false);
            return;
        }

        RoleSelectionNetwork.sendToPlayer(
            player,
            new OpenRoleSelectionPacket(config.selectionTitle(), config.selectionSubtitle(), options)
        );
    }

    private static void applyChosenRole(ServerPlayer player, RoleSelectionConfigData config, RoleDefinition role) {
        if (config.clearInventoryBeforeApply()) {
            clearInventory(player);
        }

        grantItems(player, role.items());
        equipPiece(player, EquipmentSlot.HEAD, role.armor().head(), config.replaceArmorSlots());
        equipPiece(player, EquipmentSlot.CHEST, role.armor().chest(), config.replaceArmorSlots());
        equipPiece(player, EquipmentSlot.LEGS, role.armor().legs(), config.replaceArmorSlots());
        equipPiece(player, EquipmentSlot.FEET, role.armor().feet(), config.replaceArmorSlots());
        equipPiece(player, EquipmentSlot.OFFHAND, role.offhand(), true);
        applyEffects(player, role.effects());

        CompoundTag modData = getModData(player);
        modData.putBoolean(ROLE_GRANTED_KEY, true);
        modData.putBoolean(SELECTION_PENDING_KEY, false);
        modData.putString(CHOSEN_ROLE_KEY, role.id());
        modData.putLong(PROTECTED_UNTIL_KEY, player.serverLevel().getGameTime() + POST_SELECTION_PROTECTION_TICKS);

        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        player.displayClientMessage(Component.translatable("message.roleselection.applied", role.name()), false);
    }

    private static void clearInventory(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            player.getInventory().items.set(i, ItemStack.EMPTY);
        }
        for (int i = 0; i < player.getInventory().armor.size(); i++) {
            player.getInventory().armor.set(i, ItemStack.EMPTY);
        }
        for (int i = 0; i < player.getInventory().offhand.size(); i++) {
            player.getInventory().offhand.set(i, ItemStack.EMPTY);
        }
    }

    private static void grantItems(ServerPlayer player, List<RoleItemDefinition> items) {
        for (RoleItemDefinition definition : items) {
            ItemStack stack = createStack(definition);
            if (stack.isEmpty()) {
                continue;
            }

            Integer slot = definition.slot();
            if (slot != null && slot >= 0 && slot < player.getInventory().items.size()) {
                ItemStack existing = player.getInventory().getItem(slot);
                if (existing.isEmpty()) {
                    player.getInventory().setItem(slot, stack);
                    continue;
                }
            }

            if (!player.getInventory().add(stack.copy())) {
                player.drop(stack.copy(), false);
            }
        }
    }

    private static void equipPiece(ServerPlayer player, EquipmentSlot slot, RoleItemDefinition definition, boolean replaceExisting) {
        if (definition == null) {
            return;
        }

        ItemStack stack = createStack(definition);
        if (stack.isEmpty()) {
            return;
        }

        ItemStack existing = player.getItemBySlot(slot);
        if (existing.isEmpty() || replaceExisting) {
            player.setItemSlot(slot, stack);
            return;
        }

        if (!player.getInventory().add(stack.copy())) {
            player.drop(stack.copy(), false);
        }
    }

    private static void applyEffects(ServerPlayer player, List<RoleEffectDefinition> effects) {
        for (RoleEffectDefinition definition : effects) {
            ResourceLocation effectId = ResourceLocation.tryParse(definition.effect());
            if (effectId == null) {
                continue;
            }

            MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(effectId);
            if (effect == null) {
                continue;
            }

            player.addEffect(new MobEffectInstance(
                effect,
                Math.max(1, definition.duration()),
                Math.max(0, definition.amplifier()),
                definition.ambient(),
                definition.visible(),
                definition.showIcon()
            ));
        }
    }

    private static ItemStack createStack(RoleItemDefinition definition) {
        if (definition == null) {
            return ItemStack.EMPTY;
        }

        ResourceLocation itemId = ResourceLocation.tryParse(definition.item());
        if (itemId == null) {
            return ItemStack.EMPTY;
        }

        Item item = ForgeRegistries.ITEMS.getValue(itemId);
        if (item == null) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = new ItemStack(item, Math.max(1, definition.count()));
        if (definition.nbt() != null && !definition.nbt().isBlank()) {
            try {
                stack.setTag(TagParser.parseTag(definition.nbt()));
            } catch (CommandSyntaxException exception) {
                return ItemStack.EMPTY;
            }
        }
        return stack;
    }

    private static String summarizeItems(RoleDefinition role) {
        List<String> parts = new ArrayList<>();
        for (RoleItemDefinition definition : role.items()) {
            String label = resolveItemLabel(definition);
            if (!label.isBlank()) {
                parts.add(label);
            }
        }
        addIfPresent(parts, "Helmet", resolveItemLabel(role.armor().head()));
        addIfPresent(parts, "Chest", resolveItemLabel(role.armor().chest()));
        addIfPresent(parts, "Legs", resolveItemLabel(role.armor().legs()));
        addIfPresent(parts, "Boots", resolveItemLabel(role.armor().feet()));
        addIfPresent(parts, "Offhand", resolveItemLabel(role.offhand()));
        return parts.isEmpty() ? "None" : String.join(", ", parts);
    }

    private static String summarizeEffects(RoleDefinition role) {
        List<String> parts = new ArrayList<>();
        for (RoleEffectDefinition definition : role.effects()) {
            ResourceLocation effectId = ResourceLocation.tryParse(definition.effect());
            if (effectId == null) {
                continue;
            }

            MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(effectId);
            if (effect == null) {
                continue;
            }

            parts.add(effect.getDisplayName().getString() + " " + roman(definition.amplifier() + 1) + " (" + formatDuration(definition.duration()) + ")");
        }
        return parts.isEmpty() ? "None" : String.join(", ", parts);
    }

    private static void addIfPresent(List<String> target, String prefix, String value) {
        if (!value.isBlank()) {
            target.add(prefix + ": " + value);
        }
    }

    private static String resolveItemLabel(RoleItemDefinition definition) {
        if (definition == null) {
            return "";
        }

        ItemStack stack = createStack(definition);
        if (!stack.isEmpty()) {
            return stack.getHoverName().getString() + " x" + stack.getCount();
        }

        return prettifyId(definition.item()) + " x" + Math.max(1, definition.count());
    }

    private static String prettifyId(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }

        String trimmed = value.contains(":") ? value.substring(value.indexOf(':') + 1) : value;
        String[] parts = trimmed.split("[_\\-]");
        List<String> words = new ArrayList<>();
        for (String part : parts) {
            if (!part.isBlank()) {
                words.add(part.substring(0, 1).toUpperCase(Locale.ROOT) + part.substring(1).toLowerCase(Locale.ROOT));
            }
        }
        return String.join(" ", words);
    }

    private static String formatDuration(int ticks) {
        int totalSeconds = Math.max(1, ticks) / 20;
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format(Locale.ROOT, "%d:%02d", minutes, seconds);
    }

    private static String roman(int value) {
        return switch (value) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> Integer.toString(value);
        };
    }

    private static CompoundTag getModData(Player player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        return persisted;
    }
}
