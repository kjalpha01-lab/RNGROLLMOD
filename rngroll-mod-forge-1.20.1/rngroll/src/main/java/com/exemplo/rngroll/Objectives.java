package com.exemplo.rngroll;

import java.util.List;

public class Objectives {
    public enum Type { LOG, STONE, DIRT, COAL, IRON, CROP, ZOMBIE, SKELETON, SPIDER, CREEPER, EAT, FISH }

    public record Objective(Type type, int goal, String text) {}

    // Para criar ou mudar objetivos, edite esta lista
    public static final List<Objective> ALL = List.of(
        new Objective(Type.LOG, 5, "Quebre uma árvore (5 troncos)"),
        new Objective(Type.STONE, 20, "Quebre 20 pedras"),
        new Objective(Type.DIRT, 20, "Cave 20 blocos de terra"),
        new Objective(Type.COAL, 5, "Minere 5 minérios de carvão"),
        new Objective(Type.IRON, 3, "Minere 3 minérios de ferro"),
        new Objective(Type.CROP, 8, "Colha 8 plantações maduras"),
        new Objective(Type.ZOMBIE, 3, "Mate 3 zumbis"),
        new Objective(Type.SKELETON, 2, "Mate 2 esqueletos"),
        new Objective(Type.SPIDER, 2, "Mate 2 aranhas"),
        new Objective(Type.CREEPER, 1, "Mate 1 creeper"),
        new Objective(Type.EAT, 3, "Coma 3 vezes"),
        new Objective(Type.FISH, 2, "Pesque 2 vezes")
    );

    public static Objective get(int i) {
        return ALL.get(Math.floorMod(i, ALL.size()));
    }
}
