package com.exemplo.rngroll.client;

import com.exemplo.rngroll.Rewards;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.sounds.SoundEvents;

public class RollScreen extends Screen {
    private static final int CELL = 44;
    private static final int START = 5;
    private static final int WINNER = 45;
    private static final int DURATION = 100; // ticks (5 segundos)

    private final List<Rewards.Reward> strip = new ArrayList<>();
    private final List<ItemStack> stacks = new ArrayList<>();
    private final RandomSource random = RandomSource.create();
    private final float jitter;
    private int ticks;
    private int lastCell = START;
    private boolean revealed;

    public RollScreen(int winner) {
        super(Component.literal("Roleta"));
        for (int i = 0; i < WINNER + 8; i++) {
            Rewards.Reward r = Rewards.ALL.get(i == WINNER ? winner : Rewards.roll(random));
            strip.add(r);
            stacks.add(r.factory().get());
        }
        jitter = (random.nextFloat() - 0.5f) * (CELL - 10);
    }

    private float offset(float time) {
        float t = Mth.clamp(time / DURATION, 0f, 1f);
        float eased = 1f - (float) Math.pow(1f - t, 4); // começa rápido e vai freando
        return Mth.lerp(eased, START * CELL, WINNER * CELL + jitter);
    }

    @Override
    public void tick() {
        ticks++;
        int cell = Math.round(offset(ticks) / CELL);
        if (cell != lastCell && ticks <= DURATION) {
            lastCell = cell;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.6f));
        }
        if (!revealed && ticks >= DURATION) {
            revealed = true;
            Rewards.Rarity rarity = strip.get(WINNER).rarity();
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(switch (rarity) {
                case LIXO -> SoundEvents.VILLAGER_NO;
                case LENDARIO, EPICO -> SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;
                default -> SoundEvents.PLAYER_LEVELUP;
            }, 1f));
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        float time = ticks + partialTick;
        if (time < DURATION + 8) drawReel(g, time);
        else drawReveal(g, time - DURATION - 8);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawReel(GuiGraphics g, float time) {
        int cx = width / 2, cy = height / 2;
        int half = Math.min(180, width / 2 - 10);
        float offset = offset(time);

        g.drawCenteredString(font, "§e§lGIRANDO...", cx, cy - 50, 0xFFFFFF);
        g.fill(cx - half - 3, cy - 29, cx + half + 3, cy + 29, 0xFF111111);
        g.enableScissor(cx - half, cy - 26, cx + half, cy + 26);
        for (int i = 0; i < strip.size(); i++) {
            int x = Math.round(cx + i * CELL - offset) - CELL / 2;
            if (x + CELL < cx - half || x > cx + half) continue;
            int color = strip.get(i).rarity().color;
            g.fill(x + 2, cy - 24, x + CELL - 2, cy + 24, 0x50000000 | color);
            g.fill(x + 2, cy + 19, x + CELL - 2, cy + 24, 0xFF000000 | color);
            drawItem(g, stacks.get(i), x + CELL / 2f, cy - 3, 2f);
        }
        g.disableScissor();

        // marcador do meio, por cima dos itens
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        g.fill(cx - 1, cy - 33, cx + 1, cy + 33, 0xFFFFD700);
        g.pose().popPose();
    }

    private void drawReveal(GuiGraphics g, float time) {
        Rewards.Reward reward = strip.get(WINNER);
        Rewards.Rarity rarity = reward.rarity();
        boolean bad = rarity == Rewards.Rarity.LIXO;
        float cx = width / 2f, cy = height / 2f;

        if (bad && time < 12) cx += Mth.sin(time * 3f) * (12 - time); // tela tremendo

        if (!bad) { // raios girando atrás do item
            for (int i = 0; i < 12; i++) {
                g.pose().pushPose();
                g.pose().translate(cx, cy, 0);
                g.pose().mulPose(Axis.ZP.rotationDegrees(i * 30 + time * 2));
                g.fill(-3, 30, 3, 90, 0x40000000 | rarity.color);
                g.fill(-1, 30, 1, 110, 0x60000000 | rarity.color);
                g.pose().popPose();
            }
            confetti(g, time, rarity);
        }

        // item aparece crescendo e "quicando"
        float t = Math.min(1f, time / 10f);
        float pop = 1f + 2.7f * (float) Math.pow(t - 1, 3) + 1.7f * (float) Math.pow(t - 1, 2);
        drawItem(g, stacks.get(WINNER), cx, cy, Math.max(0.01f, 4f * pop));

        int x = Math.round(cx);
        g.drawCenteredString(font, "§l" + rarity.label, x, Math.round(cy) - 60, rarity.color);
        g.drawCenteredString(font, reward.name(), x, Math.round(cy) + 45, rarity.color);
        g.drawCenteredString(font, bad ? "§7Que azar..." : "§7Item enviado ao inventário", x, Math.round(cy) + 58, 0xFFFFFF);
        g.drawCenteredString(font, "§8Clique para fechar", x, height - 30, 0xFFFFFF);

        if (time < 6) { // flash
            int alpha = (int) (160 * (1 - time / 6f));
            g.fill(0, 0, width, height, (alpha << 24) | (bad ? 0xFF0000 : rarity.color));
        }
    }

    private void confetti(GuiGraphics g, float time, Rewards.Rarity rarity) {
        int amount = 20 + rarity.ordinal() * 25;
        RandomSource r = RandomSource.create(1234L); // mesma semente = trajetória estável
        for (int i = 0; i < amount; i++) {
            int startX = r.nextInt(Math.max(1, width));
            float speed = 1.5f + r.nextFloat() * 3f;
            float y = (r.nextFloat() * height + time * speed) % height;
            int x = startX + (int) (Mth.sin(time * 0.15f + i) * 8);
            int color = i % 3 == 0 ? 0xFFFFFF : rarity.color;
            g.fill(x, (int) y, x + 3, (int) y + 4, 0xFF000000 | color);
        }
    }

    private void drawItem(GuiGraphics g, ItemStack stack, float x, float y, float scale) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1f);
        g.renderItem(stack, -8, -8);
        g.renderItemDecorations(font, stack, -8, -8);
        g.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (ticks > DURATION + 15) onClose();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false; // o servidor precisa continuar rodando para entregar o item
    }
}
