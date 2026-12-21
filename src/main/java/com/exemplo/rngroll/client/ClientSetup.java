package com.exemplo.rngroll.client;

import com.exemplo.rngroll.Objectives;
import com.exemplo.rngroll.RngRoll;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RngRoll.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientSetup {
    public static final KeyMapping ROLL_KEY = new KeyMapping(
            "key.rngroll.roll", InputConstants.KEY_R, "key.categories.rngroll");

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(ROLL_KEY);
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("objetivo", (gui, g, partialTick, width, height) -> drawHud(g));
    }

    private static void drawHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.options.renderDebug) return;
        Font font = mc.font;
        Objectives.Objective obj = Objectives.get(ClientHandler.objective);
        int w = Math.max(150, font.width(obj.text()) + 16);

        g.fill(5, 5, 5 + w, 56, 0x90000000);
        g.fill(5, 5, 7, 56, 0xFFFFB300);
        g.drawString(font, "§6§lOBJETIVO", 12, 9, 0xFFFFFF);
        g.drawString(font, obj.text(), 12, 20, 0xFFFFFF);

        int barWidth = w - 50;
        g.fill(12, 33, 12 + barWidth, 39, 0xFF333333);
        g.fill(12, 33, 12 + barWidth * ClientHandler.progress / obj.goal(), 39, 0xFF4CD964);
        g.drawString(font, ClientHandler.progress + "/" + obj.goal(), 17 + barWidth, 32, 0xFFFFFF);

        String rolls = ClientHandler.rolls > 0
                ? "§eRolls: " + ClientHandler.rolls + " §7[" + ROLL_KEY.getTranslatedKeyMessage().getString() + "]"
                : "§7Rolls: 0";
        g.drawString(font, rolls, 12, 44, 0xFFFFFF);
    }
}
