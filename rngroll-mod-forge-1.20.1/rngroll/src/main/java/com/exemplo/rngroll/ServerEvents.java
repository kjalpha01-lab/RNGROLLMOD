package com.exemplo.rngroll;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ServerEvents {
    private static void progress(ServerPlayer player, Objectives.Type type) {
        CompoundTag data = PlayerData.get(player);
        Objectives.Objective obj = Objectives.get(data.getInt("objective"));
        if (obj.type() != type) return;

        int done = data.getInt("progress") + 1;
        if (done >= obj.goal()) {
            data.putInt("rolls", data.getInt("rolls") + 1);
            nextObjective(player, data);
            player.sendSystemMessage(Component.literal("§a✔ Objetivo completo! §e+1 roll §7(aperte a tecla R)"));
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1.2f);
        } else {
            data.putInt("progress", done);
        }
        sync(player);
    }

    private static void nextObjective(ServerPlayer player, CompoundTag data) {
        int size = Objectives.ALL.size();
        // soma de 1 a size-1: nunca repete o objetivo anterior
        int next = (data.getInt("objective") + 1 + player.getRandom().nextInt(size - 1)) % size;
        data.putInt("objective", next);
        data.putInt("progress", 0);
    }

    public static void sync(ServerPlayer player) {
        CompoundTag data = PlayerData.get(player);
        Network.sendTo(player, new Network.Sync(data.getInt("objective"), data.getInt("progress"), data.getInt("rolls")));
    }

    public static void startRoll(ServerPlayer player) {
        CompoundTag data = PlayerData.get(player);
        if (data.getInt("pending") > 0) return;
        if (data.getInt("rolls") <= 0) {
            player.displayClientMessage(Component.literal("§cVocê não tem rolls. Complete o objetivo!"), true);
            return;
        }
        int reward = Rewards.roll(player.getRandom());
        data.putInt("rolls", data.getInt("rolls") - 1);
        data.putInt("pending", reward + 1);
        data.putInt("timer", 105); // entrega depois da animação
        sync(player);
        Network.sendTo(player, new Network.Spin(reward));
    }

    private static void deliver(ServerPlayer player, int index) {
        Rewards.Reward reward = Rewards.ALL.get(index);
        ItemStack stack = reward.factory().get();
        player.getInventory().add(stack);
        if (!stack.isEmpty()) player.drop(stack, false);

        Rewards.Rarity rarity = reward.rarity();
        if (rarity == Rewards.Rarity.LIXO) {
            player.serverLevel().sendParticles(ParticleTypes.LARGE_SMOKE,
                    player.getX(), player.getY() + 1, player.getZ(), 30, 0.4, 0.6, 0.4, 0.02);
        } else if (rarity == Rewards.Rarity.EPICO || rarity == Rewards.Rarity.LENDARIO) {
            player.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                    player.getX(), player.getY() + 1, player.getZ(), 80, 0.5, 0.8, 0.5, 0.4);
        }
        if (rarity == Rewards.Rarity.LENDARIO) {
            player.server.getPlayerList().broadcastSystemMessage(Component.literal(
                    "§6★ " + player.getGameProfile().getName() + " tirou um LENDÁRIO: " + reward.name() + "!"), false);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        CompoundTag data = PlayerData.get(player);
        int pending = data.getInt("pending");
        if (pending <= 0) return;
        int timer = data.getInt("timer") - 1;
        data.putInt("timer", timer);
        if (timer <= 0) {
            data.putInt("pending", 0);
            if (pending <= Rewards.ALL.size()) deliver(player, pending - 1);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        BlockState state = event.getState();
        if (state.is(BlockTags.LOGS)) progress(player, Objectives.Type.LOG);
        if (state.is(BlockTags.BASE_STONE_OVERWORLD)) progress(player, Objectives.Type.STONE);
        else if (state.is(BlockTags.DIRT)) progress(player, Objectives.Type.DIRT);
        else if (state.is(BlockTags.COAL_ORES)) progress(player, Objectives.Type.COAL);
        else if (state.is(BlockTags.IRON_ORES)) progress(player, Objectives.Type.IRON);
        else if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) progress(player, Objectives.Type.CROP);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        EntityType<?> type = event.getEntity().getType();
        if (type == EntityType.ZOMBIE) progress(player, Objectives.Type.ZOMBIE);
        else if (type == EntityType.SKELETON) progress(player, Objectives.Type.SKELETON);
        else if (type == EntityType.SPIDER) progress(player, Objectives.Type.SPIDER);
        else if (type == EntityType.CREEPER) progress(player, Objectives.Type.CREEPER);
    }

    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItem().isEdible()) {
            progress(player, Objectives.Type.EAT);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFish(ItemFishedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) progress(player, Objectives.Type.FISH);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("rng")
            .then(Commands.literal("roll").executes(ctx -> {
                startRoll(ctx.getSource().getPlayerOrException());
                return 1;
            }))
            .then(Commands.literal("pular").executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                nextObjective(player, PlayerData.get(player));
                sync(player);
                return 1;
            }))
            .then(Commands.literal("dar").requires(s -> s.hasPermission(2))
                .then(Commands.argument("quantidade", IntegerArgumentType.integer(1, 1000)).executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    CompoundTag data = PlayerData.get(player);
                    data.putInt("rolls", data.getInt("rolls") + IntegerArgumentType.getInteger(ctx, "quantidade"));
                    sync(player);
                    return 1;
                }))));
    }
}
