package com.beyondthehorizon.location;

import com.beyondthehorizon.BeyondTheHorizon;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Categorias de localizaciones extraordinarias. */
public enum LocationType {
    HOLLOW_MOUNTAIN("hollow_mountain", 0xFF5FBF7F, 1.0, 60),
    HIDDEN_VALLEY("hidden_valley", 0xFF4FA8E0, 1.12, 30),
    FLOATING_ISLANDS("floating_islands", 0xFFE8E8FF, 1.0, 0),
    GREAT_CAVERN("great_cavern", 0xFF9A6FD6, 1.0, 0),
    PLATEAU("plateau", 0xFFD9A441, 1.3, 45),
    GIANT_ARCH("giant_arch", 0xFFE07A5F, 1.0, 18);

    private final String id;
    private final int color;
    private final double extent;
    private final int maxSpread;

    LocationType(String id, int color, double extent, int maxSpread) {
        this.id = id;
        this.color = color;
        this.extent = extent;
        this.maxSpread = maxSpread;
    }

    public String id() { return id; }
    public int color() { return color; }
    /** Factor entre el radio nominal y la extension horizontal real. */
    public double extent() { return extent; }
    /** Desnivel maximo permitido del terreno para generar (0 = sin comprobacion). */
    public int maxSpread() { return maxSpread; }
    public String translationKey() { return "bth.type." + id; }
    public String descKey() { return "bth.type." + id + ".desc"; }

    public ResourceKey<Structure> structureKey() {
        return ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(BeyondTheHorizon.MOD_ID, id));
    }

    public static LocationType byId(String id) {
        for (LocationType t : values()) if (t.id.equals(id)) return t;
        return HOLLOW_MOUNTAIN;
    }

    public static LocationType byOrdinal(int i) {
        LocationType[] v = values();
        return v[Math.floorMod(i, v.length)];
    }
}
