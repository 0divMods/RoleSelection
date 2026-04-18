package com.dividedby0.roleselection.network;

import com.dividedby0.roleselection.client.RoleSelectionClient;
import com.dividedby0.roleselection.config.RoleSelectionConfigData.RoleSelectionOption;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record OpenRoleSelectionPacket(String title, String subtitle, List<RoleSelectionOption> options) {
    public static OpenRoleSelectionPacket decode(FriendlyByteBuf buffer) {
        String title = buffer.readUtf(32767);
        String subtitle = buffer.readUtf(32767);
        int size = buffer.readVarInt();
        List<RoleSelectionOption> options = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            options.add(new RoleSelectionOption(
                buffer.readUtf(128),
                buffer.readUtf(256),
                buffer.readUtf(512),
                buffer.readUtf(2048),
                buffer.readUtf(2048)
            ));
        }
        return new OpenRoleSelectionPacket(title, subtitle, options);
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUtf(title, 32767);
        buffer.writeUtf(subtitle, 32767);
        buffer.writeVarInt(options.size());
        for (RoleSelectionOption option : options) {
            buffer.writeUtf(option.id(), 128);
            buffer.writeUtf(option.name(), 256);
            buffer.writeUtf(option.description(), 512);
            buffer.writeUtf(option.itemSummary(), 2048);
            buffer.writeUtf(option.effectSummary(), 2048);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> RoleSelectionClient.openSelection(this))
        );
        context.setPacketHandled(true);
    }
}
