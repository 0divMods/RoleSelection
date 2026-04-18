package com.dividedby0.roleselection.network;

import com.dividedby0.roleselection.RoleSelectionHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record SubmitRoleSelectionPacket(String roleId) {
    public static SubmitRoleSelectionPacket decode(FriendlyByteBuf buffer) {
        return new SubmitRoleSelectionPacket(buffer.readUtf(128));
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUtf(roleId, 128);
    }

    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (context.getSender() != null) {
                RoleSelectionHandler.handleSelection(context.getSender(), roleId);
            }
        });
        context.setPacketHandled(true);
    }
}
