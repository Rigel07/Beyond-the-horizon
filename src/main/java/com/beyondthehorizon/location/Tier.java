package com.beyondthehorizon.location;

import net.minecraft.ChatFormatting;

/** Niveles de rareza de cada localizacion concreta. */
public enum Tier {
    COMMON("common", 1.0, ChatFormatting.GRAY),
    RARE("rare", 1.15, ChatFormatting.AQUA),
    LEGENDARY("legendary", 1.3, ChatFormatting.GOLD);

    public final String id;
    public final double scale;
    public final ChatFormatting color;

    Tier(String id, double scale, ChatFormatting color) {
        this.id = id;
        this.scale = scale;
        this.color = color;
    }

    public String translationKey() { return "bth.tier." + id; }

    public static Tier byOrdinal(int i) {
        Tier[] v = values();
        return v[Math.floorMod(i, v.length)];
    }
}
