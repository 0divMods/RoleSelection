package com.dividedby0.roleselection;

import com.dividedby0.roleselection.config.RoleSelectionConfigData;
import net.minecraftforge.fml.loading.FMLPaths;

public final class RoleSelectionConfig {
    private static RoleSelectionConfigData current;

    private RoleSelectionConfig() {
    }

    public static void load() {
        current = RoleSelectionConfigData.load(FMLPaths.CONFIGDIR.get());
    }

    public static RoleSelectionConfigData get() {
        if (current == null) {
            load();
        }
        return current;
    }
}
