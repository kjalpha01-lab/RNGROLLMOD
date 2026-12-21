package com.exemplo.rngroll;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;

@Mod(RngRoll.ID)
public class RngRoll {
    public static final String ID = "rngroll";

    public RngRoll() {
        Network.register();
        MinecraftForge.EVENT_BUS.register(ServerEvents.class);
    }
}
