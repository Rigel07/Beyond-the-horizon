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

/** Montana gigante con una catedral interior: terrazas, lago, ventanas, oculo en el techo y cascada. */
public final class HollowMountainGen {
    private HollowMountainGen() {}

    private static final class Win { double dx, dz, yc, rw, rh; }
    private static final class Ctx { Win[] wins; double ox, oz, orad; int wfX, wfZ; }

    public static double rEff(HorizonPiece p, double ang) {
        return p.radius * (0.80 + 0.40 * NoiseUtil.fbm2(p.seed, Math.cos(ang) * 2.2 + 50, Math.sin(ang) * 2.2 + 50, 3));
    }

    public static int[] chestSpot(HorizonPiece p) {
        double a = NoiseUtil.hash01(p.seed, 91, 0, 0) * Math.PI * 2;
        double rc = rEff(p, a) * 0.60;
        return new int[]{p.cx + (int) Math.round(Math.cos(a) * rc * 0.35), p.cz + (int) Math.round(Math.sin(a) * rc * 0.35)};
    }

    private static Ctx ctx(HorizonPiece p) {
        Ctx c = new Ctx();
        int n = 2 + p.tier.ordinal() + (p.variant == 1 ? 1 : 0);
        c.wins = new Win[n];
        for (int i = 0; i < n; i++) {
            Win w = new Win();
            double a = (i + 0.15 + 0.7 * NoiseUtil.hash01(p.seed, 100 + i, 0, 0)) * (Math.PI * 2 / n);
            w.dx = Math.cos(a);
            w.dz = Math.sin(a);
            w.yc = p.baseY + 12 + p.height * 0.25 * NoiseUtil.hash01(p.seed, 120 + i, 0, 0);
            w.rw = 4.5 + 4.0 * NoiseUtil.hash01(p.seed, 140 + i, 0, 0);
            w.rh = w.rw * 0.85;
            c.wins[i] = w;
        }
        double oa = NoiseUtil.hash01(p.seed, 160, 0, 0) * Math.PI * 2;
        double rc = rEff(p, oa) * 0.60;
        c.ox = p.cx + Math.cos(oa) * rc * 0.18;
        c.oz = p.cz + Math.sin(oa) * rc * 0.18;
        c.orad = (p.variant == 1 ? 11 : 6) + p.tier.ordinal() * 1.5;
        double wa = NoiseUtil.hash01(p.seed, 170, 0, 0) * Math.PI * 2;
        double rcw = rEff(p, wa) * 0.60;
        c.wfX = p.cx + (int) Math.round(Math.cos(wa) * rcw * 0.84);
        c.wfZ = p.cz + (int) Math.round(Math.sin(wa) * rcw * 0.84);
        return c;
    }

    public static void generate(WorldGenLevel level, HorizonPiece p, BoundingBox box, RandomSource rand) {
        int[] r = range(p.getBoundingBox(), box);
        Ctx c = ctx(p);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean withChest = p.hasChest();
        for (int x = r[0]; x <= r[1]; x++) {
            for (int z = r[2]; z <= r[3]; z++) {
                int stand = column(level, p, c, m, rand, x, z);
                if (withChest && stand != NONE && x == p.chestX && z == p.chestZ) chest(level, m, rand, x, stand, z);
            }
        }
    }

    private static int column(WorldGenLevel level, HorizonPiece p, Ctx c, BlockPos.MutableBlockPos m, RandomSource rand, int x, int z) {
        final long s = p.seed;
        double dx = x - p.cx, dz = z - p.cz;
        double d = Math.sqrt(dx * dx + dz * dz);
        double ang = Math.atan2(dz, dx);
        double re = rEff(p, ang);
        double t = d / re;
        if (t >= 1.0) return NONE;
        int surf = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        int maxY = Math.min(level.getMaxBuildHeight() - 2, p.getBoundingBox().maxY());
        int minY = Math.max(level.getMinBuildHeight() + 1, p.getBoundingBox().minY());
        double prof = Math.pow(1.0 - t * t, 1.15);
        double rough = 0.82 + 0.36 * NoiseUtil.fbm2(s + 1, x * 0.025, z * 0.025, 3);
        int top = p.baseY + (int) Math.round(p.height * prof * rough + 5.0 * (NoiseUtil.fbm2(s + 2, x * 0.1, z * 0.1, 2) - 0.5));
        top = Math.min(top, maxY);

        double rc = re * 0.60, u = d / rc;
        double wob = NoiseUtil.fbm2(s + 3, x * 0.05, z * 0.05, 2) - 0.5;
        int floor = NONE, ceil = NONE;
        boolean inLake = false;
        if (u < 1.0) {
            double lakeR = (p.variant == 2 ? 0.80 : 0.42)
                    * (0.85 + 0.30 * NoiseUtil.fbm2(s + 4, Math.cos(ang) * 1.5 + 9, Math.sin(ang) * 1.5 + 9, 2));
            int rim = (int) (Math.max(0.0, u - 0.5) / 0.5 * 16.0);
            rim = (rim / 4) * 4;
            floor = p.baseY - 6 + rim + (int) Math.round(wob * 3.0);
            ceil = p.baseY + (int) (p.height * 0.78 * Math.pow(1.0 - u * u, 0.55)) + (int) Math.round(wob * 6.0);
            ceil = Math.min(ceil, top - 6);
            inLake = u < lakeR;
            if (inLake) floor = p.baseY - 13 + (int) Math.round(wob * 2.0);
            if (ceil - floor < 4) {
                floor = NONE;
                inLake = false;
            }
        }
        boolean cavity = floor != NONE;
        boolean pillar = cavity && !inLake && u > 0.25 && u < 0.85 && isPillar(s, x, z) && !near(x, z, p.chestX, p.chestZ, 3);
        double ox = x - c.ox, oz = z - c.oz;
        boolean oculus = cavity && ox * ox + oz * oz < c.orad * c.orad;
        Win w1 = null, w2 = null;
        for (Win w : c.wins) {
            double along = dx * w.dx + dz * w.dz;
            double perp = -dx * w.dz + dz * w.dx;
            if (along > rc * 0.55 && Math.abs(perp) < w.rw) {
                if (w1 == null) w1 = w;
                else w2 = w;
            }
        }

        int wl = p.baseY - 5;
        int lo = cavity ? Math.min(floor - 3, surf - 1) : surf - 1;
        lo = Math.max(lo, minY);
        for (int y = lo; y <= top; y++) {
            boolean carved = false;
            if (cavity && y > floor && y < ceil) {
                if (pillar) {
                    set(level, m, x, y, z, rock(s, x, y, z));
                    continue;
                }
                carved = true;
            }
            if (!carved && oculus && y >= ceil - 1) carved = true;
            if (!carved && w1 != null && inWindow(w1, dx, dz, y)) carved = true;
            if (!carved && w2 != null && inWindow(w2, dx, dz, y)) carved = true;
            if (carved) {
                set(level, m, x, y, z, (inLake && y <= wl && y > floor) ? WATER : AIR);
                continue;
            }
            if (cavity && y == floor) {
                set(level, m, x, y, z, floorBlock(s, x, z, inLake));
            } else if (cavity && y < floor && y >= floor - 2) {
                set(level, m, x, y, z, inLake ? Blocks.CLAY.defaultBlockState() : DIRT);
            } else if (y >= surf - 1) {
                set(level, m, x, y, z, outer(p, x, y, z, top));
            } else if (cavity && y < floor && get(level, m, x, y, z).isAir()) {
                set(level, m, x, y, z, rock(s, x, y, z));
            }
        }

        if (cavity && !inLake && !pillar) {
            float dens = density();
            if (dens > 0.0f) {
                int fy = floor + 1;
                if (fy < ceil - 2) {
                    float r = rand.nextFloat() / dens;
                    BlockState plant = null;
                    if (r < 0.04f) plant = Blocks.AZALEA.defaultBlockState();
                    else if (r < 0.06f) plant = Blocks.FLOWERING_AZALEA.defaultBlockState();
                    else if (r < 0.18f) plant = Blocks.MOSS_CARPET.defaultBlockState();
                    else if (r < 0.28f) plant = GRASS;
                    else if (r < 0.32f) plant = FERN;
                    if (plant != null) set(level, m, x, fy, z, plant);
                }
                if (!oculus && ceil - 1 > floor + 3) {
                    float r2 = rand.nextFloat() / dens;
                    if (r2 < 0.04f) hangVines(level, m, rand, x, ceil - 1, z, 2 + rand.nextInt(7));
                    else if (r2 < 0.047f) set(level, m, x, ceil - 1, z, Blocks.SPORE_BLOSSOM.defaultBlockState());
                    else if (r2 < 0.055f) set(level, m, x, ceil, z, Blocks.SHROOMLIGHT.defaultBlockState());
                }
            }
        }
        if (cavity && x == c.wfX && z == c.wfZ) water(level, m, x, ceil - 1, z, true);
        return cavity && !inLake && !pillar ? floor + 1 : NONE;
    }

    private static boolean inWindow(Win w, double dx, double dz, int y) {
        double perp = -dx * w.dz + dz * w.dx;
        double nx = perp / w.rw, ny = (y - w.yc) / w.rh;
        return nx * nx + ny * ny < 1.0;
    }

    private static boolean isPillar(long s, int x, int z) {
        int gx = Math.floorDiv(x, 20), gz = Math.floorDiv(z, 20);
        if (NoiseUtil.hash01(s + 9, gx, 7, gz) > 0.4f) return false;
        double px = gx * 20 + 4 + 12 * NoiseUtil.hash01(s + 10, gx, 8, gz);
        double pz = gz * 20 + 4 + 12 * NoiseUtil.hash01(s + 10, gx, 9, gz);
        double r = 2.0 + 2.5 * NoiseUtil.hash01(s + 11, gx, 10, gz);
        double ddx = x - px, ddz = z - pz;
        return ddx * ddx + ddz * ddz <= r * r;
    }

    private static BlockState floorBlock(long s, int x, int z, boolean lake) {
        if (lake) return GRAVEL;
        float n = NoiseUtil.hash01(s + 8, x >> 1, 0, z >> 1);
        if (n < 0.5f) return MOSS;
        return n < 0.9f ? GRASS_BLOCK : Blocks.ROOTED_DIRT.defaultBlockState();
    }

    private static BlockState outer(HorizonPiece p, int x, int y, int z, int top) {
        double rel = (double) (y - p.baseY) / p.height;
        if (y >= top - 2) {
            if (rel > 0.70) return y == top ? SNOW_BLOCK : rock(p.seed, x, y, z);
            if (rel > 0.42) return rock(p.seed, x, y, z);
            return y == top ? GRASS_BLOCK : DIRT;
        }
        return rock(p.seed, x, y, z);
    }
}
