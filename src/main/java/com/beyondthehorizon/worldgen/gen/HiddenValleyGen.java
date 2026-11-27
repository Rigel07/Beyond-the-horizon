package com.beyondthehorizon.worldgen.gen;

import com.beyondthehorizon.worldgen.HorizonPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import static com.beyondthehorizon.worldgen.gen.GenUtil.*;

/** Valle aislado por un anillo de acantilados, con rio, lago, rocas y vegetacion propia. */
public final class HiddenValleyGen {
    private HiddenValleyGen() {}

    private static final class Ctx {
        double cosR, sinR, cosG, sinG, amp, phase, lakeA, lakeB, lakeR;
    }

    public static double rEff(HorizonPiece p, double ang) {
        return p.radius * (0.84 + 0.32 * NoiseUtil.fbm2(p.seed, Math.cos(ang) * 2.0 + 30, Math.sin(ang) * 2.0 + 30, 3));
    }

    public static int[] chestSpot(HorizonPiece p) {
        double ra = NoiseUtil.hash01(p.seed, 61, 0, 0) * Math.PI * 2 + Math.PI / 2;
        return new int[]{p.cx + (int) Math.round(Math.cos(ra) * 0.40 * p.radius), p.cz + (int) Math.round(Math.sin(ra) * 0.40 * p.radius)};
    }

    private static Ctx ctx(HorizonPiece p) {
        Ctx c = new Ctx();
        double ra = NoiseUtil.hash01(p.seed, 61, 0, 0) * Math.PI * 2;
        c.cosR = Math.cos(ra);
        c.sinR = Math.sin(ra);
        double ga = NoiseUtil.hash01(p.seed, 62, 0, 0) * Math.PI * 2;
        c.cosG = Math.cos(ga);
        c.sinG = Math.sin(ga);
        c.amp = 0.07 * p.radius;
        c.phase = NoiseUtil.hash01(p.seed, 63, 0, 0) * 6.28;
        c.lakeA = 0.28 * p.radius;
        c.lakeB = c.amp * Math.sin(c.lakeA * 0.06 + c.phase);
        c.lakeR = (0.14 + 0.02 * p.tier.ordinal()) * p.radius;
        return c;
    }

    public static void generate(WorldGenLevel level, HorizonPiece p, BoundingBox box, RandomSource rand) {
        int[] r = range(p.getBoundingBox(), box);
        Ctx c = ctx(p);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean withChest = p.hasChest();
        for (int x = r[0]; x <= r[1]; x++) {
            for (int z = r[2]; z <= r[3]; z++) {
                int stand = column(level, p, box, c, m, rand, x, z);
                if (withChest && stand != NONE && x == p.chestX && z == p.chestZ) chest(level, m, rand, x, stand, z);
            }
        }
    }

    private static BlockState topBlock(HorizonPiece p, int x, int z) {
        if (p.variant == 2 && NoiseUtil.hash01(p.seed + 12, x >> 1, 0, z >> 1) < 0.35f) return PODZOL;
        return GRASS_BLOCK;
    }

    private static int column(WorldGenLevel level, HorizonPiece p, BoundingBox box, Ctx c, BlockPos.MutableBlockPos m, RandomSource rand, int x, int z) {
        final long s = p.seed;
        double dx = x - p.cx, dz = z - p.cz;
        double d = Math.sqrt(dx * dx + dz * dz), ang = Math.atan2(dz, dx);
        double re = rEff(p, ang);
        double t = d / re;
        if (t >= 1.12) return NONE;
        int surf = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        int ground = surf - 1, base = p.baseY;
        int maxY = Math.min(level.getMaxBuildHeight() - 2, p.getBoundingBox().maxY());

        double a = dx * c.cosR + dz * c.sinR, b = -dx * c.sinR + dz * c.cosR;
        double b0 = c.amp * Math.sin(a * 0.06 + c.phase);
        double hw = 2.6 + 1.2 * Math.sin(a * 0.11 + 1.3) + 0.6 * p.tier.ordinal();
        double bd = Math.abs(b - b0);
        double ld = Math.hypot(a - c.lakeA, b - c.lakeB);
        double lr = c.lakeR * (0.9 + 0.2 * NoiseUtil.fbm2(s + 9, x * 0.06, z * 0.06, 2));
        boolean inLake = t < 0.60 && ld < lr;
        boolean inRiver = !inLake && t < 0.60 && a > -0.55 * p.radius && a < c.lakeA && bd < hw;
        boolean nearWater = t < 0.66 && (ld < lr + 4 || (a > -0.57 * p.radius - 4 && a < c.lakeA + 4 && bd < hw + 4));

        // suelo del valle: plano (para que el agua no se escape) mezclado con el terreno en el borde
        double w = 1.0 - NoiseUtil.smoothstep(0.62, 0.84, t);
        int cur = ground;
        if (w > 0.02) {
            int mound = nearWater ? 0 : Math.max(0, (int) Math.round(10.0 * (NoiseUtil.fbm2(s + 4, x * 0.035, z * 0.035, 3) - 0.5)));
            int target = base + mound;
            int fy = (int) Math.round(ground + (target - ground) * w);
            if (fy < ground) {
                for (int y = Math.min(ground, maxY); y > fy; y--) set(level, m, x, y, z, AIR);
            } else if (fy > ground) {
                for (int y = ground + 1; y <= fy; y++) set(level, m, x, y, z, DIRT);
            }
            set(level, m, x, fy, z, topBlock(p, x, z));
            set(level, m, x, fy - 1, z, DIRT);
            set(level, m, x, fy - 2, z, DIRT);
            cur = fy;
        }

        if ((inLake || inRiver) && w > 0.98) {
            int dd = inLake ? Math.max(1, (int) Math.round(4.0 * (1.0 - (ld / lr) * (ld / lr))))
                    : (int) Math.round(3.0 * (1.0 - (bd / hw) * (bd / hw)));
            if (dd >= 1) {
                for (int y = cur; y > cur - dd; y--) set(level, m, x, y, z, WATER);
                set(level, m, x, cur - dd, z, GRAVEL);
            }
        }

        // anillo de acantilados
        double ramp = NoiseUtil.smoothstep(0.78, 0.90, t) * (1.0 - NoiseUtil.smoothstep(0.96, 1.12, t));
        if (ramp > 0.02) {
            double n = NoiseUtil.fbm2(s + 5, x * 0.03, z * 0.03, 3);
            int wallTop = base + (int) Math.round(p.height * ramp * (0.7 + 0.6 * n) + 7.0 * (NoiseUtil.fbm2(s + 6, x * 0.09, z * 0.09, 2) - 0.5));
            wallTop = Math.min(wallTop, maxY);
            for (int y = cur + 1; y <= wallTop; y++) {
                double rel = (double) (y - base) / p.height;
                set(level, m, x, y, z, (y == wallTop && rel < 0.5) ? GRASS_BLOCK : strata(s, x, y, z, 0));
            }
            if (p.variant != 2) {
                double along = dx * c.cosG + dz * c.sinG, perp = -dx * c.sinG + dz * c.cosG;
                double gw = p.variant == 1 ? 3.5 : 2.3;
                if (along > 0.74 * re && Math.abs(perp) < gw) {
                    for (int y = base + 1; y <= base + 4; y++) set(level, m, x, y, z, AIR);
                    set(level, m, x, base, z, STONE);
                }
            }
        }

        int stand = NONE;
        if (!inLake && !inRiver && w > 0.98 && t < 0.80) {
            boolean nearChest = near(x, z, p.chestX, p.chestZ, 5);
            int sh = (nearWater || t > 0.74 || nearChest) ? 0
                    : spireHeight(s + 40, x, z, 26, 0.30f, 2.5, 5.5, 8, 24 + 4 * p.tier.ordinal());
            if (sh > 0) {
                for (int y = cur + 1; y <= cur + sh; y++) set(level, m, x, y, z, rock(s, x, y, z));
                set(level, m, x, cur + sh, z, MOSS);
            } else {
                stand = cur + 1;
                vegetate(level, box, m, rand, p, x, cur, z, !nearWater && !nearChest);
            }
        }
        return stand;
    }

    private static void vegetate(WorldGenLevel level, BoundingBox box, BlockPos.MutableBlockPos m, RandomSource rand,
                                 HorizonPiece p, int x, int y, int z, boolean trees) {
        float dens = density();
        if (dens <= 0.0f) return;
        int treeChance = Math.max(6, (int) (46 / dens));
        if (trees && rand.nextInt(treeChance) == 0 && inInner(box, x, z, 5)) {
            tree(level, m, rand, x, y, z, treeStyle(p.variant, rand));
            return;
        }
        float r = rand.nextFloat() / dens;
        BlockState plant = null;
        if (r < 0.16f) plant = (p.variant == 2 && rand.nextBoolean()) ? FERN : GRASS;
        else if (r < 0.20f) plant = flower(rand, p.variant);
        if (plant != null && isAir(level, m, x, y + 1, z)) set(level, m, x, y + 1, z, plant);
    }
}
