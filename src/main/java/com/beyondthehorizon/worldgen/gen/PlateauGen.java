package com.beyondthehorizon.worldgen.gen;

import com.beyondthehorizon.worldgen.HorizonPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import static com.beyondthehorizon.worldgen.gen.GenUtil.*;

/** Gran meseta rodeada de acantilados verticales, con lago en la cima y una cascada que cae por la pared. */
public final class PlateauGen {
    private PlateauGen() {}

    private static final class Ctx { int lx, lz, wl, wx, wz; double lr; }

    public static double rEff(HorizonPiece p, double ang) {
        return p.radius * (0.82 + 0.36 * NoiseUtil.fbm2(p.seed, Math.cos(ang) * 2.0 + 40, Math.sin(ang) * 2.0 + 40, 3));
    }

    public static int[] chestSpot(HorizonPiece p) {
        double a = NoiseUtil.hash01(p.seed, 81, 0, 0) * Math.PI * 2 + Math.PI;
        return new int[]{p.cx + (int) Math.round(Math.cos(a) * 0.5 * p.radius), p.cz + (int) Math.round(Math.sin(a) * 0.5 * p.radius)};
    }

    private static Ctx ctx(HorizonPiece p) {
        Ctx c = new Ctx();
        double la = NoiseUtil.hash01(p.seed, 81, 0, 0) * Math.PI * 2;
        c.lx = p.cx + (int) Math.round(Math.cos(la) * 0.30 * p.radius);
        c.lz = p.cz + (int) Math.round(Math.sin(la) * 0.30 * p.radius);
        c.lr = 0.17 * p.radius;
        c.wl = p.baseY + p.height - 3;
        double wa = NoiseUtil.hash01(p.seed, 82, 0, 0) * Math.PI * 2;
        double rw = rEff(p, wa) * 0.955;
        c.wx = p.cx + (int) Math.round(Math.cos(wa) * rw);
        c.wz = p.cz + (int) Math.round(Math.sin(wa) * rw);
        return c;
    }

    public static void generate(WorldGenLevel level, HorizonPiece p, BoundingBox box, RandomSource rand) {
        int[] r = range(p.getBoundingBox(), box);
        Ctx c = ctx(p);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean withChest = p.hasChest();
        for (int x = r[0]; x <= r[1]; x++) {
            for (int z = r[2]; z <= r[3]; z++) {
                int stand = column(level, p, c, box, m, rand, x, z);
                if (withChest && stand != NONE && x == p.chestX && z == p.chestZ) chest(level, m, rand, x, stand, z);
            }
        }
    }

    private static BlockState topBlock(HorizonPiece p, int x, int z) {
        if (p.variant == 2) return Blocks.RED_SAND.defaultBlockState();
        if (p.variant == 1 && NoiseUtil.hash01(p.seed + 12, x >> 1, 0, z >> 1) < 0.4f) return PODZOL;
        return GRASS_BLOCK;
    }

    private static int column(WorldGenLevel level, HorizonPiece p, Ctx c, BoundingBox box, BlockPos.MutableBlockPos m, RandomSource rand, int x, int z) {
        final long s = p.seed;
        double dx = x - p.cx, dz = z - p.cz;
        double d = Math.sqrt(dx * dx + dz * dz), ang = Math.atan2(dz, dx);
        double t = d / rEff(p, ang) + 0.024 * (NoiseUtil.fbm2(s + 7, x * 0.15, z * 0.15, 2) - 0.5);
        if (t >= 1.28) return NONE;
        int surf = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        int ground = surf - 1;
        int maxY = Math.min(level.getMaxBuildHeight() - 2, p.getBoundingBox().maxY());
        int minY = Math.max(level.getMinBuildHeight() + 1, p.getBoundingBox().minY());
        int pal = p.variant == 2 ? 2 : 0;

        double x01 = Mth.clamp((1.0 - t) / 0.03, 0.0, 1.0);
        double cliff = p.height * (x01 * x01 * (3.0 - 2.0 * x01));
        double skirt = 0.22 * p.height * Math.pow(Mth.clamp(1.0 - Math.max(0.0, t - 1.0) / 0.28, 0.0, 1.0), 1.6);
        int top = p.baseY + (int) Math.round(Math.max(cliff, skirt));
        boolean onTop = x01 >= 1.0;
        if (onTop) top += (int) Math.round(5.0 * (NoiseUtil.fbm2(s + 8, x * 0.04, z * 0.04, 3) - 0.5));

        boolean lake = false, rim = false;
        double ld = Math.hypot(x - c.lx, z - c.lz);
        if (onTop) {
            if (ld < c.lr) lake = true;
            else if (ld < c.lr + 2.0) {
                rim = true;
                top = Math.max(top, c.wl + 1);
            }
        }
        top = Math.min(top, maxY);
        int solidTop = lake ? c.wl - 3 : top;
        int from = Math.max(ground, minY);
        for (int y = from; y <= solidTop; y++) {
            BlockState st;
            if (onTop) {
                if (y == solidTop) st = lake ? GRAVEL : topBlock(p, x, z);
                else if (y >= solidTop - 3) st = p.variant == 2 ? Blocks.RED_SAND.defaultBlockState() : DIRT;
                else st = strata(s, x, y, z, pal);
            } else if (t >= 1.0 && y >= solidTop - 1) {
                float n = NoiseUtil.hash01(s + 13, x >> 1, y, z >> 1);
                st = n < 0.4f ? GRAVEL : (n < 0.7f ? Blocks.COARSE_DIRT.defaultBlockState() : rock(s, x, y, z));
            } else {
                st = strata(s, x, y, z, pal);
            }
            set(level, m, x, y, z, st);
        }
        if (lake) {
            for (int y = solidTop + 1; y <= c.wl; y++) set(level, m, x, y, z, WATER);
        }
        if (x == c.wx && z == c.wz && onTop) water(level, m, x, top, z, true);

        if (onTop && !lake && !rim && t < 0.90 && !(x == c.wx && z == c.wz)) {
            if (!near(x, z, p.chestX, p.chestZ, 4)) vegetate(level, box, m, rand, p, x, top, z);
            return top + 1;
        }
        return NONE;
    }

    private static void vegetate(WorldGenLevel level, BoundingBox box, BlockPos.MutableBlockPos m, RandomSource rand,
                                 HorizonPiece p, int x, int y, int z) {
        float dens = density();
        if (dens <= 0.0f) return;
        if (p.variant == 2) {
            if (rand.nextFloat() / dens < 0.02f && isAir(level, m, x, y + 1, z)) set(level, m, x, y + 1, z, Blocks.DEAD_BUSH.defaultBlockState());
            return;
        }
        if (rand.nextInt(Math.max(6, (int) (34 / dens))) == 0 && inInner(box, x, z, 5)) {
            tree(level, m, rand, x, y, z, treeStyle(p.variant == 1 ? 2 : 0, rand));
            return;
        }
        float r = rand.nextFloat() / dens;
        BlockState plant = null;
        if (r < 0.15f) plant = GRASS;
        else if (r < 0.19f) plant = flower(rand, 0);
        if (plant != null && isAir(level, m, x, y + 1, z)) set(level, m, x, y + 1, z, plant);
    }
}
