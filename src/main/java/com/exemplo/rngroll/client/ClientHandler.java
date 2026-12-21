package com.exemplo.rngroll.client;

import com.exemplo.rngroll.Network;
import net.minecraft.client.Minecraft;

public class ClientHandler {
    public static int objective, progress, rolls;

    public static void sync(Network.Sync m) {
        objective = m.objective();
        progress = m.progress();
        rolls = m.rolls();
    }

    public static void spin(Network.Spin m) {
        Minecraft.getInstance().setScreen(new RollScreen(m.reward()));
    }
}
