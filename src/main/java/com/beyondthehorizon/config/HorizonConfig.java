package com.beyondthehorizon.config;

import com.beyondthehorizon.location.LocationType;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.EnumMap;
import java.util.Map;

/** Configuracion comun (mundo). Archivo: config/beyond_the_horizon-common.toml */
public final class HorizonConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue GLOBAL_CHANCE, LEGENDARY_CHANCE, RARE_CHANCE, DECOR_DENSITY, UPDRAFT_STRENGTH;
    public static final ForgeConfigSpec.BooleanValue CHESTS, GIVE_ATLAS;
    public static final ForgeConfigSpec.IntValue DETECTION_INTERVAL, COMPASS_CELLS, COMPASS_COOLDOWN;
    public static final Map<LocationType, Category> CATEGORIES = new EnumMap<>(LocationType.class);

    public static final class Category {
        public final ForgeConfigSpec.BooleanValue enabled;
        public final ForgeConfigSpec.DoubleValue chance;
        public final ForgeConfigSpec.IntValue minRadius, maxRadius;

        Category(ForgeConfigSpec.Builder b, LocationType t, double chance, int min, int max) {
            b.push(t.id());
            enabled = b.comment("Activa o desactiva esta categoria.").define("enabled", true);
            this.chance = b.comment("Probabilidad relativa (0-1) de que esta categoria se acepte cuando le toca.")
                    .defineInRange("relativeChance", chance, 0.0, 1.0);
            minRadius = b.comment("Radio minimo en bloques (antes del multiplicador de rareza).")
                    .defineInRange("minRadius", min, 32, 112);
            maxRadius = b.comment("Radio maximo en bloques (antes del multiplicador de rareza).")
                    .defineInRange("maxRadius", max, 32, 112);
            b.pop();
        }
    }

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Generacion de localizaciones extraordinarias").push("generation");
        GLOBAL_CHANCE = b.comment("Probabilidad (0-1) de que una celda de la rejilla de estructuras (44 chunks) contenga una localizacion.",
                "La rejilla y la separacion minima (16 chunks) se definen en el datapack structure_set/horizon_locations.json.")
                .defineInRange("globalChance", 0.65, 0.0, 1.0);
        RARE_CHANCE = b.comment("Probabilidad de que una localizacion sea Rara.").defineInRange("rareChance", 0.24, 0.0, 1.0);
        LEGENDARY_CHANCE = b.comment("Probabilidad de que una localizacion sea Legendaria.").defineInRange("legendaryChance", 0.06, 0.0, 1.0);
        CHESTS = b.comment("Colocar cofres de recompensa en localizaciones Raras y Legendarias.").define("treasureChests", true);
        DECOR_DENSITY = b.comment("Multiplicador de vegetacion/decoracion (0 = ninguna). Bajalo si notas lag al generar.")
                .defineInRange("decorationDensity", 1.0, 0.0, 2.0);
        b.pop();
        b.push("categories");
        CATEGORIES.put(LocationType.HOLLOW_MOUNTAIN, new Category(b, LocationType.HOLLOW_MOUNTAIN, 1.0, 56, 82));
        CATEGORIES.put(LocationType.HIDDEN_VALLEY, new Category(b, LocationType.HIDDEN_VALLEY, 1.0, 64, 92));
        CATEGORIES.put(LocationType.FLOATING_ISLANDS, new Category(b, LocationType.FLOATING_ISLANDS, 0.55, 70, 100));
        CATEGORIES.put(LocationType.GREAT_CAVERN, new Category(b, LocationType.GREAT_CAVERN, 1.0, 70, 100));
        CATEGORIES.put(LocationType.PLATEAU, new Category(b, LocationType.PLATEAU, 1.0, 60, 86));
        CATEGORIES.put(LocationType.GIANT_ARCH, new Category(b, LocationType.GIANT_ARCH, 0.7, 56, 90));
        b.pop();
        b.push("exploration");
        UPDRAFT_STRENGTH = b.comment("Fuerza de las corrientes ascendentes (0 = desactivadas).").defineInRange("updraftStrength", 1.0, 0.0, 3.0);
        DETECTION_INTERVAL = b.comment("Cada cuantos ticks se comprueba si el jugador esta en una localizacion.").defineInRange("detectionIntervalTicks", 40, 10, 200);
        GIVE_ATLAS = b.comment("Entregar un Atlas al hacer el primer descubrimiento.").define("giveAtlasOnFirstDiscovery", true);
        COMPASS_CELLS = b.comment("Radio de busqueda de la Brujula del Horizonte, en celdas de la rejilla (~700 bloques cada una).")
                .defineInRange("compassSearchCells", 3, 1, 6);
        COMPASS_COOLDOWN = b.comment("Enfriamiento de la brujula en segundos.").defineInRange("compassCooldownSeconds", 20, 1, 600);
        b.pop();
        SPEC = b.build();
    }

    private HorizonConfig() {}
}
