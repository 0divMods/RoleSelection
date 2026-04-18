package com.dividedby0.roleselection.client;

import com.dividedby0.roleselection.network.OpenRoleSelectionPacket;
import net.minecraft.client.Minecraft;

public final class RoleSelectionClient {
    private RoleSelectionClient() {
    }

    public static void openSelection(OpenRoleSelectionPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        minecraft.setScreen(new RoleSelectionScreen(packet));
    }
}
