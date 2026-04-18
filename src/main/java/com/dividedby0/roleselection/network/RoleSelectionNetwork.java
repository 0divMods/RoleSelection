package com.dividedby0.roleselection.network;

import com.dividedby0.roleselection.RoleSelectionMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class RoleSelectionNetwork {
    private static final String PROTOCOL_VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        ResourceLocation.tryParse(RoleSelectionMod.MODID + ":main"),
        () -> PROTOCOL_VERSION,
        PROTOCOL_VERSION::equals,
        PROTOCOL_VERSION::equals
    );

    private static int nextId;

    private RoleSelectionNetwork() {
    }

    public static void init() {
        CHANNEL.messageBuilder(OpenRoleSelectionPacket.class, nextId++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(OpenRoleSelectionPacket::encode)
            .decoder(OpenRoleSelectionPacket::decode)
            .consumerMainThread(OpenRoleSelectionPacket::handle)
            .add();

        CHANNEL.messageBuilder(SubmitRoleSelectionPacket.class, nextId++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(SubmitRoleSelectionPacket::encode)
            .decoder(SubmitRoleSelectionPacket::decode)
            .consumerMainThread(SubmitRoleSelectionPacket::handle)
            .add();
    }

    public static void sendToPlayer(ServerPlayer player, OpenRoleSelectionPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendToServer(SubmitRoleSelectionPacket packet) {
        CHANNEL.sendToServer(packet);
    }
}
