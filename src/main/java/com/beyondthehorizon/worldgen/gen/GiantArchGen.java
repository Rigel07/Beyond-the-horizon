package com.beyondthehorizon.worldgen.gen;

import com.beyondthehorizon.worldgen.HorizonPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import static com.beyondthehorizon.worldgen.gen.GenUtil.*;

/** Arco natural colosal (medio toro erosionado) rodeado de agujas de roca. */
public final class GiantArchGen {
    private GiantArchGen() {}

    private static double angle(HorizonPiece p) {
        return NoiseUtil.hash01(p.seed, 51, 0, 0) * Math.PI;
    }

    private static double rm(HorizonPiece p) { return 0.55 * p.radius; }
    private static double rt(HorizonPiece p) { return Math.max(7.0, 0.17 * p.radius); }
    private static double rw(HorizonPiece p) { return Math.max(9.0, 0.20 * p.radius); }

    public static int[] chestSpot(HorizonPiece p) {
        double a = angle(p);
        double dist = rm(p) + rt(p) + 4.0;
        return new int[]{p.cx + (int) Math.round(Math.cos(a) * dist), p.cz + (int) Math.round(Math.sin(a) * dist)};
    }

    public static void generate(WorldGenLevel level, HorizonPiece p, BoundingBox box, RandomSource rand) {
        int[] r = range(p.getBoundingBox(), box);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean withChest = p.hasChest();
        double a = angle(p);
        double ca = Math.cos(a), sa = Math.sin(a);
        for (int x = r[0]; x <= r[1]; x++) {
            for (int z = r[2]; z <= r[3]; z++) {
                int stand = column(level, p, m, rand, ca, sa, x, z);
                if (withChest && stand != NONE && x == p.chestX && z == p.chestZ) chest(level, m, rand, x, stand, z);
            }
        }
    }

    private static int column(WorldGenLevel level, HorizonPiece p, BlockPos.MutableBlockPos m, RandomSource rand,
                              double ca, double sa, int x, int z) {
        final long s = p.seed;
        double dx = x - p.cx, dz = z - p.cz;
        if (dx * dx + dz * dz > (double) p.radius * p.radius) return NONE;
        double u = dx * ca + dz * sa, v = -dx * sa + dz * ca;
        int surf = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        int ground = surf - 1, base = p.baseY;
        int maxY = Math.min(level.getMaxBuildHeight() - 2, p.getBoundingBox().maxY());
        int pal = p.variant == 2 ? 2 : 0;
        double rm = rm(p), rt = rt(p), rw = rw(p);
        double yc = base - 4;
        boolean inFoot = Math.abs(v) < rw * 1.35 && Math.abs(u) < rm + rt * 1.35;

        int first = NONE, last = NONE;
        if (inFoot) {
            int yEnd = Math.min(maxY, base + (int) (rm + rt) + 3);
            for (int y = (int) Math.floor(yc); y <= yEnd; y++) {
                double dy = y - yc;
                double q = (Math.sqrt(u * u + dy * dy) - rm) / rt;
                double vv = v / rw;
                double nz = 0.35 * (NoiseUtil.value3(s + 3, x * 0.05, y * 0.06, z * 0.05) - 0.5);
                if (q * q + vv * vv < 1.0 + nz) {
                    if (first == NONE) first = y;
                    last = y;
                }
            }
        }

        if (first != NONE) {
            int from = Math.max(first, ground);
            if (first <= base + 2) {
                for (int y = ground + 1; y < first; y++) set(level, m, x, y, z, strata(s, x, y, z, pal));
            }
            for (int y = from; y <= last; y++) {
                BlockState st;
                if (y == last) st = pal == 2 ? Blocks.RED_SAND.defaultBlockState() : GRASS_BLOCK;
                else if (y >= last - 2 && pal != 2) st = DIRT;
                else st = strata(s, x, y, z, pal);
                set(level, m, x, y, z, st);
            }
            float dens = density();
            if (dens > 0.0f) {
                if (first > base + 4 && rand.nextFloat() / dens < 0.05f) {
                    hangVines(level, m, rand, x, first - 1, z, 2 + rand.nextInt(6));
                }
                if (pal != 2 && last + 1 <= maxY && isAir(level, m, x, last + 1, z)) {
                    float r = rand.nextFloat() / dens;
                    if (r < 0.15f) set(level, m, x, last + 1, z, GRASS);
                    else if (r < 0.19f) set(level, m, x, last + 1, z, flower(rand, 0));
                    else if (r < 0.23f) set(level, m, x, last + 1, z, Blocks.MOSS_CARPET.defaultBlockState());
                }
            }
            return NONE;
        }

        if (!inFoot && !near(x, z, p.chestX, p.chestZ, 6)) {
            int sh = spireHeight(s + 40, x, z, 22, 0.45f, 2.0, 4.5, 10, 34);
            if (sh > 0) {
                for (int y = ground + 1; y <= ground + sh && y <= maxY; y++) set(level, m, x, y, z, strata(s, x, y, z, pal));
                if (pal != 2) set(level, m, x, Math.min(ground + sh, maxY), z, MOSS);
                return NONE;
            }
        }
        BlockState gs = get(level, m, x, ground, z);
        return gs.getFluidState().isEmpty() ? ground + 1 : NONE;
    }
}
