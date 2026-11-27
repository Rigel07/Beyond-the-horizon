package com.beyondthehorizon.worldgen.gen;

import com.beyondthehorizon.registry.ModBlocks;
import com.beyondthehorizon.worldgen.HorizonPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.List;

import static com.beyondthehorizon.worldgen.gen.GenUtil.*;

/** Archipielago: una isla principal explorable (lago, cueva, cascada) y varias menores, con corriente ascendente. */
public final class FloatingIslandsGen {
    private FloatingIslandsGen() {}

    private static final class Isl {
        final int x, y, z, r, thick;
        final long seed;
        final boolean main;
        Isl(int x, int y, int z, int r, int thick, long seed, boolean main) {
            this.x = x; this.y = y; this.z = z; this.r = r; this.thick = thick; this.seed = seed; this.main = main;
        }
    }

    private static final class Ctx {
        Isl[] isl;
        Isl main;
        int lx, lz, wl, wx, wz, vx, vz, ventTop;
        double lr, cvx, cvy, cvz, crh, crv;
    }

    private static double reff(Isl is, double ang) {
        return is.r * (0.82 + 0.36 * NoiseUtil.fbm2(is.seed, Math.cos(ang) * 2.0 + 20, Math.sin(ang) * 2.0 + 20, 3));
    }

    private static int mainR(HorizonPiece p) {
        return Mth.clamp((int) (p.radius * 0.42), 24, 48);
    }

    public static int[] chestSpot(HorizonPiece p) {
        double la = NoiseUtil.hash01(p.seed, 71, 0, 0) * Math.PI * 2 + Math.PI;
        int mr = mainR(p);
        return new int[]{p.cx + (int) Math.round(Math.cos(la) * 0.45 * mr), p.cz + (int) Math.round(Math.sin(la) * 0.45 * mr)};
    }

    private static Ctx build(HorizonPiece p) {
        Ctx c = new Ctx();
        RandomSource r = RandomSource.create(p.seed ^ 0x5DEECE66DL);
        int mr = mainR(p);
        List<Isl> list = new ArrayList<>();
        c.main = new Isl(p.cx, p.extra, p.cz, mr, (int) (mr * 0.85) + 10, p.seed * 31L + 1L, true);
        list.add(c.main);
        int n = 3 + r.nextInt(3) + p.tier.ordinal();
        for (int i = 0; i < n; i++) {
            for (int attempt = 0; attempt < 8; attempt++) {
                double a = r.nextDouble() * Math.PI * 2;
                int ir = 9 + r.nextInt(12);
                double maxDist = p.radius - ir - 3, minDist = mr + ir + 8;
                if (maxDist <= minDist) break;
                double dist = minDist + r.nextDouble() * (maxDist - minDist);
                int ix = p.cx + (int) Math.round(Math.cos(a) * dist), iz = p.cz + (int) Math.round(Math.sin(a) * dist);
                int iy = Mth.clamp(p.extra + (int) Math.round(r.nextGaussian() * 12), p.extra - 24, p.extra + 24);
                boolean ok = true;
                for (Isl o : list) {
                    if (Math.hypot(o.x - ix, o.z - iz) < o.r + ir + 6 && Math.abs(o.y - iy) < 40) { ok = false; break; }
                }
                if (ok) {
                    list.add(new Isl(ix, iy, iz, ir, ir + 6 + r.nextInt(8), r.nextLong(), false));
                    break;
                }
            }
        }
        c.isl = list.toArray(new Isl[0]);
        double la = NoiseUtil.hash01(p.seed, 71, 0, 0) * Math.PI * 2;
        c.lx = p.cx + (int) Math.round(Math.cos(la) * 0.30 * mr);
        c.lz = p.cz + (int) Math.round(Math.sin(la) * 0.30 * mr);
        c.lr = 0.20 * mr;
        c.wl = c.main.y + 1;
        double wa = NoiseUtil.hash01(p.seed, 72, 0, 0) * Math.PI * 2;
        double rw = reff(c.main, wa) * 0.94;
        c.wx = p.cx + (int) Math.round(Math.cos(wa) * rw);
        c.wz = p.cz + (int) Math.round(Math.sin(wa) * rw);
        double va = NoiseUtil.hash01(p.seed, 73, 0, 0) * Math.PI * 2;
        double rv = reff(c.main, va) + 5;
        c.vx = p.cx + (int) Math.round(Math.cos(va) * rv);
        c.vz = p.cz + (int) Math.round(Math.sin(va) * rv);
        c.ventTop = c.main.y + 3;
        double ca = NoiseUtil.hash01(p.seed, 74, 0, 0) * Math.PI * 2;
        c.cvx = p.cx + Math.cos(ca) * 0.5 * mr;
        c.cvz = p.cz + Math.sin(ca) * 0.5 * mr;
        c.cvy = c.main.y - 0.30 * c.main.thick;
        c.crh = Math.max(7.0, 0.22 * mr);
        c.crv = 0.17 * c.main.thick + 3;
        return c;
    }

    public static void generate(WorldGenLevel level, HorizonPiece p, BoundingBox box, RandomSource rand) {
        int[] r = range(p.getBoundingBox(), box);
        Ctx c = build(p);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean withChest = p.hasChest();
        for (int x = r[0]; x <= r[1]; x++) {
            for (int z = r[2]; z <= r[3]; z++) {
                int stand = column(level, p, c, box, m, rand, x, z);
                if (withChest && stand != NONE && x == p.chestX && z == p.chestZ) chest(level, m, rand, x, stand, z);
            }
        }
    }

    private static boolean inCave(Ctx c, int x, int y, int z) {
        double dx = (x - c.cvx) / c.crh, dy = (y - c.cvy) / c.crv, dz = (z - c.cvz) / c.crh;
        double f = dx * dx + dy * dy + dz * dz;
        if (f >= 1.2) return false;
        return f < 0.85 + 0.25 * (NoiseUtil.hash01(7, x >> 1, y >> 1, z >> 1) - 0.5);
    }

    private static int column(WorldGenLevel level, HorizonPiece p, Ctx c, BoundingBox box, BlockPos.MutableBlockPos m, RandomSource rand, int x, int z) {
        int stand = NONE;
        int minY = level.getMinBuildHeight() + 1, maxY = level.getMaxBuildHeight() - 2;

        // corriente ascendente desde el suelo hasta el borde de la isla principal
        double vdx = x - c.vx, vdz = z - c.vz;
        if (vdx * vdx + vdz * vdz <= 6.0) {
            int g = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            for (int y = Math.max(g, minY); y <= Math.min(c.ventTop, maxY); y++) {
                if (isAir(level, m, x, y, z)) set(level, m, x, y, z, ModBlocks.UPDRAFT.get().defaultBlockState());
            }
        }

        for (Isl is : c.isl) {
            double dx = x - is.x, dz = z - is.z;
            double d2 = dx * dx + dz * dz;
            if (d2 >= (is.r * 1.3) * (is.r * 1.3)) continue;
            double d = Math.sqrt(d2), ang = Math.atan2(dz, dx);
            double re = reff(is, ang);
            if (d >= re) continue;
            double t = d / re;
            int topY = is.y + (int) Math.round(4.0 * Math.pow(1.0 - t * t, 0.7) + 5.0 * (NoiseUtil.fbm2(is.seed + 1, x * 0.05, z * 0.05, 2) - 0.5));
            int botY = is.y - (int) Math.round(is.thick * Math.pow(1.0 - t, 1.35) * (0.85 + 0.3 * NoiseUtil.fbm2(is.seed + 2, x * 0.07, z * 0.07, 2))) - 2;
            boolean lake = false, rim = false;
            if (is.main) {
                double ld = Math.hypot(x - c.lx, z - c.lz);
                if (ld < c.lr) lake = true;
                else if (ld < c.lr + 2.5) {
                    rim = true;
                    topY = Math.max(topY, c.wl + 1);
                }
            }
            topY = Math.min(topY, maxY);
            botY = Math.max(botY, minY);
            int solidTop = lake ? c.wl - 3 : topY;
            boolean caveCol = is.main && Math.abs(x - c.cvx) < c.crh * 1.2 && Math.abs(z - c.cvz) < c.crh * 1.2;
            for (int y = botY; y <= solidTop; y++) {
                if (caveCol && y <= topY - 3 && inCave(c, x, y, z)) {
                    set(level, m, x, y, z, AIR);
                    continue;
                }
                int depth = solidTop - y;
                BlockState st;
                if (depth == 0) st = lake ? GRAVEL : GRASS_BLOCK;
                else if (depth <= 3) st = lake ? Blocks.CLAY.defaultBlockState() : DIRT;
                else if (y < botY + 5) st = NoiseUtil.hash01(is.seed, x, y, z) < 0.06f ? Blocks.AMETHYST_BLOCK.defaultBlockState() : TUFF;
                else st = rock(is.seed, x, y, z);
                set(level, m, x, y, z, st);
            }
            if (lake) {
                for (int y = solidTop + 1; y <= c.wl; y++) set(level, m, x, y, z, WATER);
            }
            if (!caveCol || !inCave(c, x, botY, z)) {
                if (rand.nextInt(10) == 0) set(level, m, x, botY - 1, z, Blocks.HANGING_ROOTS.defaultBlockState());
            }
            if (caveCol) decorateCave(level, c, m, rand, x, z, botY, topY);

            if (!lake) {
                if (is.main && x == c.wx && z == c.wz) {
                    water(level, m, x, topY, z, true);
                } else if (!rim && t < 0.88) {
                    stand = topY + 1;
                    boolean skip = near(x, z, p.chestX, p.chestZ, 4) || (is.main && near(x, z, c.wx, c.wz, 3));
                    if (!skip) vegetate(level, box, m, rand, p, x, topY, z);
                }
            }
        }
        return stand;
    }

    private static void decorateCave(WorldGenLevel level, Ctx c, BlockPos.MutableBlockPos m, RandomSource rand, int x, int z, int botY, int topY) {
        float dens = density();
        if (dens <= 0.0f) return;
        for (int y = botY; y <= topY - 3; y++) {
            if (!inCave(c, x, y, z)) continue;
            if (!inCave(c, x, y - 1, z) && isSolid(level, m, x, y - 1, z)) {
                set(level, m, x, y - 1, z, MOSS);
                float r = rand.nextFloat() / dens;
                if (r < 0.10f) set(level, m, x, y, z, Blocks.MOSS_CARPET.defaultBlockState());
                else if (r < 0.14f) set(level, m, x, y, z, Blocks.AZALEA.defaultBlockState());
                else if (r < 0.17f) set(level, m, x, y, z, Blocks.AMETHYST_CLUSTER.defaultBlockState());
            }
            if (!inCave(c, x, y + 1, z) && isSolid(level, m, x, y + 1, z) && rand.nextFloat() / dens < 0.06f) {
                hangVines(level, m, rand, x, y, z, 2 + rand.nextInt(6));
            }
        }
    }

    private static void vegetate(WorldGenLevel level, BoundingBox box, BlockPos.MutableBlockPos m, RandomSource rand,
                                 HorizonPiece p, int x, int y, int z) {
        float dens = density();
        if (dens <= 0.0f) return;
        if (rand.nextInt(Math.max(6, (int) (60 / dens))) == 0 && inInner(box, x, z, 5)) {
            tree(level, m, rand, x, y, z, treeStyle(p.variant == 2 ? 0 : p.variant, rand));
            return;
        }
        float r = rand.nextFloat() / dens;
        BlockState plant = null;
        if (r < 0.14f) plant = GRASS;
        else if (r < 0.18f) plant = flower(rand, p.variant);
        if (plant != null && isAir(level, m, x, y + 1, z)) set(level, m, x, y + 1, z, plant);
    }
}
