package com.dividedby0.roleselection;

import com.dividedby0.roleselection.network.RoleSelectionNetwork;
import net.minecraftforge.fml.common.Mod;

@Mod(RoleSelectionMod.MODID)
public class RoleSelectionMod {
    public static final String MODID = "roleselection";

    public RoleSelectionMod() {
        RoleSelectionConfig.load();
        RoleSelectionNetwork.init();
        RoleSelectionHandler.init();
    }
}
