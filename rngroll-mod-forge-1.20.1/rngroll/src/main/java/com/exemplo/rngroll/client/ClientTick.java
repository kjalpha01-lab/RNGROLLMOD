package com.exemplo.rngroll.client;

import com.exemplo.rngroll.Network;
import com.exemplo.rngroll.RngRoll;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RngRoll.ID, value = Dist.CLIENT)
public class ClientTick {
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        while (ClientSetup.ROLL_KEY.consumeClick()) {
            Network.CHANNEL.sendToServer(new Network.Request());
        }
    }
}
