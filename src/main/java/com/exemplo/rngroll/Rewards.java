package com.exemplo.rngroll;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

public class Rewards {
    public enum Rarity {
        LIXO("LIXO", 0x8A8A8A, 28),
        COMUM("COMUM", 0xFFFFFF, 37),
        RARO("RARO", 0x3D9BFF, 22),
        EPICO("ÉPICO", 0xC04DFF, 10),
        LENDARIO("LENDÁRIO", 0xFFB300, 3);

        public final String label;
        public final int color;
        public final int weight; // chance em %

        Rarity(String label, int color, int weight) {
            this.label = label;
            this.color = color;
            this.weight = weight;
        }
    }

    public record Reward(Rarity rarity, String name, Supplier<ItemStack> factory) {}

    public static final List<Reward> ALL = new ArrayList<>();

    static {
        add(Rarity.LIXO, "Carne podre", Items.ROTTEN_FLESH, 1);
        add(Rarity.LIXO, "Um bloco de terra", Items.DIRT, 1);
        add(Rarity.LIXO, "Um graveto", Items.STICK, 1);
        add(Rarity.LIXO, "Arbusto morto", Items.DEAD_BUSH, 1);
        add(Rarity.LIXO, "Batata venenosa", Items.POISONOUS_POTATO, 1);
        special(Rarity.LIXO, "Abóbora amaldiçoada", () -> enchanted(Items.CARVED_PUMPKIN,
                "Abóbora amaldiçoada", Enchantments.BINDING_CURSE, 1));

        add(Rarity.COMUM, "Pães x8", Items.BREAD, 8);
        add(Rarity.COMUM, "Tochas x16", Items.TORCH, 16);
        add(Rarity.COMUM, "Troncos x16", Items.OAK_LOG, 16);
        add(Rarity.COMUM, "Carvão x8", Items.COAL, 8);
        add(Rarity.COMUM, "Flechas x16", Items.ARROW, 16);
        add(Rarity.COMUM, "Bifes x5", Items.COOKED_BEEF, 5);

        add(Rarity.RARO, "Ferro x16", Items.IRON_INGOT, 16);
        add(Rarity.RARO, "Maçãs douradas x2", Items.GOLDEN_APPLE, 2);
        add(Rarity.RARO, "Diamantes x3", Items.DIAMOND, 3);
        add(Rarity.RARO, "Pérolas do Ender x6", Items.ENDER_PEARL, 6);
        special(Rarity.RARO, "Picareta veloz", () -> enchanted(Items.IRON_PICKAXE,
                "Picareta veloz", Enchantments.BLOCK_EFFICIENCY, 4));

        add(Rarity.EPICO, "Diamantes x10", Items.DIAMOND, 10);
        special(Rarity.EPICO, "Picareta da fortuna", () -> enchanted(Items.DIAMOND_PICKAXE,
                "Picareta da fortuna", Enchantments.BLOCK_FORTUNE, 3));
        special(Rarity.EPICO, "Peitoral blindado", () -> enchanted(Items.DIAMOND_CHESTPLATE,
                "Peitoral blindado", Enchantments.ALL_DAMAGE_PROTECTION, 3));

        add(Rarity.LENDARIO, "Maçã dourada encantada", Items.ENCHANTED_GOLDEN_APPLE, 1);
        add(Rarity.LENDARIO, "Totem da imortalidade", Items.TOTEM_OF_UNDYING, 1);
        add(Rarity.LENDARIO, "Elytra", Items.ELYTRA, 1);
        add(Rarity.LENDARIO, "Netherite x2", Items.NETHERITE_INGOT, 2);
        special(Rarity.LENDARIO, "Espada do RNG", () -> enchanted(Items.NETHERITE_SWORD,
                "Espada do RNG", Enchantments.SHARPNESS, 5));
    }

    private static void add(Rarity r, String name, Item item, int count) {
        special(r, name, () -> new ItemStack(item, count));
    }

    private static void special(Rarity r, String name, Supplier<ItemStack> factory) {
        ALL.add(new Reward(r, name, factory));
    }

    private static ItemStack enchanted(Item item, String name, Enchantment ench, int level) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(ench, level);
        stack.setHoverName(Component.literal(name));
        return stack;
    }

    /** Sorteia primeiro a raridade, depois um item dela. */
    public static int roll(RandomSource random) {
        int total = 0;
        for (Rarity r : Rarity.values()) total += r.weight;
        int n = random.nextInt(total);
        Rarity chosen = Rarity.COMUM;
        for (Rarity r : Rarity.values()) {
            if (n < r.weight) { chosen = r; break; }
            n -= r.weight;
        }
        List<Integer> options = new ArrayList<>();
        for (int i = 0; i < ALL.size(); i++) {
            if (ALL.get(i).rarity() == chosen) options.add(i);
        }
        return options.get(random.nextInt(options.size()));
    }
}
