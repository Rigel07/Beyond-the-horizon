package com.beyondthehorizon.client;

import com.beyondthehorizon.BeyondTheHorizon;
import com.beyondthehorizon.config.HorizonClientConfig;
import com.beyondthehorizon.location.LocationType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Efectos ambientales: niebla, color de ambiente y particulas segun el tipo de lugar. */
@Mod.EventBusSubscriber(modid = BeyondTheHorizon.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {}

    private static boolean active() {
        return ZoneClientState.type >= 0 && HorizonClientConfig.ENABLE_EFFECTS.get();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        float target = active() ? 1.0F : 0.0F;
        ZoneClientState.intensity += Mth.clamp(target - ZoneClientState.intensity, -0.02F, 0.02F);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        if (!active() || ZoneClientState.intensity < 0.3F) return;
        double density = HorizonClientConfig.PARTICLE_DENSITY.get();
        if (density <= 0.0) return;
        RandomSource r = mc.level.random;
        LocalPlayer p = mc.player;
        int attempts = Math.max(1, (int) Math.round(density * 4.0));
        LocationType type = LocationType.byOrdinal(ZoneClientState.type);
        for (int i = 0; i < attempts; i++) {
            if (r.nextFloat() > 0.45F) continue;
            double x = p.getX() + (r.nextDouble() - 0.5) * 28.0;
            double y = p.getY() + (r.nextDouble() - 0.3) * 10.0;
            double z = p.getZ() + (r.nextDouble() - 0.5) * 28.0;
            if (!mc.level.getBlockState(BlockPos.containing(x, y, z)).isAir()) continue;
            ParticleOptions pt;
            double vx = 0.0, vy = 0.0, vz = 0.0;
            switch (type) {
                case HOLLOW_MOUNTAIN -> {
                    pt = r.nextBoolean() ? ParticleTypes.SPORE_BLOSSOM_AIR : ParticleTypes.GLOW;
                    vy = -0.01;
                }
                case HIDDEN_VALLEY -> {
                    pt = ParticleTypes.CLOUD;
                    y = p.getY() + (r.nextDouble() - 0.5) * 3.0;
                    vx = 0.01;
                }
                case FLOATING_ISLANDS -> {
                    pt = r.nextInt(3) == 0 ? ParticleTypes.WHITE_ASH : ParticleTypes.CLOUD;
                    vx = 0.12;
                    vz = 0.04;
                }
                case GREAT_CAVERN -> {
                    pt = ZoneClientState.variant == 1 ? ParticleTypes.END_ROD
                            : (ZoneClientState.variant == 2 ? ParticleTypes.ASH : ParticleTypes.GLOW);
                    vy = 0.005;
                }
                case PLATEAU -> {
                    pt = ParticleTypes.CLOUD;
                    vx = 0.10;
                }
                default -> pt = ParticleTypes.WHITE_ASH;
            }
            mc.level.addParticle(pt, x, y, z, vx, vy, vz);
        }
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (!active() || !HorizonClientConfig.ENABLE_FOG.get()) return;
        if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;
        if (event.getCamera().getFluidInCamera() != FogType.NONE) return;
        float i = ZoneClientState.intensity * HorizonClientConfig.FOG_STRENGTH.get().floatValue();
        if (i <= 0.01F) return;
        float far = event.getFarPlaneDistance(), near = event.getNearPlaneDistance();
        switch (LocationType.byOrdinal(ZoneClientState.type)) {
            case HIDDEN_VALLEY -> {
                far = Mth.lerp(i, far, Math.min(far, 56.0F));
                near = Mth.lerp(i, near, 4.0F);
            }
            case HOLLOW_MOUNTAIN -> far = Mth.lerp(i, far, Math.min(far, 90.0F));
            case GREAT_CAVERN -> far = Mth.lerp(i, far, Math.min(far, 70.0F));
            default -> {
                return;
            }
        }
        event.setNearPlaneDistance(near);
        event.setFarPlaneDistance(far);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!active() || !HorizonClientConfig.ENABLE_FOG.get()) return;
        float i = ZoneClientState.intensity * HorizonClientConfig.FOG_STRENGTH.get().floatValue() * 0.5F;
        if (i <= 0.01F) return;
        float tr, tg, tb;
        switch (LocationType.byOrdinal(ZoneClientState.type)) {
            case HIDDEN_VALLEY -> { tr = 0.78F; tg = 0.85F; tb = 0.90F; }
            case HOLLOW_MOUNTAIN -> { tr = 0.20F; tg = 0.30F; tb = 0.30F; }
            case GREAT_CAVERN -> { tr = 0.05F; tg = 0.07F; tb = 0.14F; }
            default -> { return; }
        }
        event.setRed(Mth.lerp(i, event.getRed(), tr));
        event.setGreen(Mth.lerp(i, event.getGreen(), tg));
        event.setBlue(Mth.lerp(i, event.getBlue(), tb));
    }
}
