package com.beyondthehorizon.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Configuracion de cliente (efectos visuales). Archivo: config/beyond_the_horizon-client.toml */
public final class HorizonClientConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLE_EFFECTS, ENABLE_FOG;
    public static final ForgeConfigSpec.DoubleValue PARTICLE_DENSITY, FOG_STRENGTH;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("effects");
        ENABLE_EFFECTS = b.comment("Efectos ambientales (niebla, particulas) dentro de las localizaciones.").define("enabled", true);
        ENABLE_FOG = b.comment("Cambios de niebla y color de ambiente.").define("fog", true);
        FOG_STRENGTH = b.defineInRange("fogStrength", 1.0, 0.0, 1.0);
        PARTICLE_DENSITY = b.comment("Densidad de particulas ambientales (0 = ninguna).").defineInRange("particleDensity", 0.5, 0.0, 1.0);
        b.pop();
        SPEC = b.build();
    }

    private HorizonClientConfig() {}
}
