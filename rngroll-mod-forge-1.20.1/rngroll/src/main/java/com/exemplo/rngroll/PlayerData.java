package com.exemplo.rngroll;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

public class PlayerData {
    // Chaves: objective, progress, rolls, pending (recompensa + 1), timer
    public static CompoundTag get(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!persisted.contains(RngRoll.ID)) persisted.put(RngRoll.ID, new CompoundTag());
        return persisted.getCompound(RngRoll.ID);
    }
}
