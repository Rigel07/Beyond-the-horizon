package com.beyondthehorizon.worldgen.gen;

import com.beyondthehorizon.worldgen.HorizonPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.beyondthehorizon.worldgen.gen.GenUtil.*;

/** Sistema de camaras gigantes unidas por tuneles, con lagos, pilares, un pozo vertical y una chimenea a la superficie. */
public final class GreatCavernGen {
    private GreatCavernGen() {}

    private static final byte SOLID = 0, OPEN = 1, WET = 2, PILLAR = 3;

    private static final class Chamber {
        final double x, y, z, rh, rv;
        final List<double[]> pillars = new ArrayList<>();
        Chamber(double x, double y, double z, double rh, double rv) { this.x = x; this.y = y; this.z = z; this.rh = rh; this.rv = rv; }
    }

    private static final class Tunnel {
        final double x1, y1, z1, x2, y2, z2, r;
        final int minX, maxX, minZ, maxZ;
        Tunnel(Chamber a, Chamber b, double r) {
            x1 = a.x; y1 = a.y; z1 = a.z; x2 = b.x; y2 = b.y; z2 = b.z; this.r = r;
            minX = (int) Math.floor(Math.min(x1, x2) - r - 3);
            maxX = (int) Math.ceil(Math.max(x1, x2) + r + 3);
            minZ = (int) Math.floor(Math.min(z1, z2) - r - 3);
            maxZ = (int) Math.ceil(Math.max(z1, z2) + r + 3);
        }
    }

    private static final class Model {
        Chamber[] ch;
        Tunnel[] tn;
        double sx, sz, sr, pitX, pitZ, pr;
        int pitTop, waterY, topY, shaftFrom;
    }

    private static Model build(HorizonPiece p) {
        RandomSource r = RandomSource.create(p.seed ^ 0xCA7E5L);
        Model md = new Model();
        int yMid = p.extra;
        int n = 5 + p.tier.ordinal() + r.nextInt(2);
        List<Chamber> list = new ArrayList<>();
        double big = Math.min(p.radius * 0.36, 38.0);
        Chamber c0 = new Chamber(p.cx, yMid + 6, p.cz, big * (0.85 + 0.15 * r.nextDouble()), 16 + r.nextInt(7) + 3 * p.tier.ordinal());
        for (int i = 0; i < 3; i++) {
            double a = r.nextDouble() * Math.PI * 2, dd = c0.rh * (0.45 + 0.3 * r.nextDouble());
            c0.pillars.add(new double[]{c0.x + Math.cos(a) * dd, c0.z + Math.sin(a) * dd, 2.5 + 2.0 * r.nextDouble()});
        }
        list.add(c0);
        double a1 = r.nextDouble() * Math.PI * 2;
        double d1 = Math.min(p.radius * 0.55, p.radius - 22.0);
        list.add(new Chamber(p.cx + Math.cos(a1) * d1, yMid + 10, p.cz + Math.sin(a1) * d1, 15 + r.nextInt(5), 10 + r.nextInt(3)));
        for (int i = 2; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            double rh = 12 + r.nextInt(18), rv = 9 + r.nextInt(12);
            double dd = Math.min(p.radius - rh - 4.0, p.radius * (0.35 + 0.43 * r.nextDouble()));
            double y = Math.max(yMid + r.nextInt(29) - 14, -50 + rv);
            Chamber c = new Chamber(p.cx + Math.cos(a) * dd, y, p.cz + Math.sin(a) * dd, rh, rv);
            int np = r.nextInt(3);
            for (int k = 0; k < np; k++) {
                double pa = r.nextDouble() * Math.PI * 2, pd = rh * (0.45 + 0.3 * r.nextDouble());
                c.pillars.add(new double[]{c.x + Math.cos(pa) * pd, c.z + Math.sin(pa) * pd, 2.5 + 2.0 * r.nextDouble()});
            }
            list.add(c);
        }
        md.ch = list.toArray(new Chamber[0]);
        List<Tunnel> tl = new ArrayList<>();
        for (int i = 1; i < md.ch.length; i++) {
            tl.add(new Tunnel(md.ch[i == 1 ? 0 : r.nextInt(i)], md.ch[i], 3.5 + 2.0 * r.nextDouble()));
        }
        int ea = 2 + r.nextInt(md.ch.length - 2), eb = r.nextInt(md.ch.length);
        if (ea != eb) tl.add(new Tunnel(md.ch[ea], md.ch[eb], 3.5 + 1.5 * r.nextDouble()));
        md.tn = tl.toArray(new Tunnel[0]);
        md.sx = c0.x + (r.nextDouble() - 0.5) * 0.5 * c0.rh;
        md.sz = c0.z + (r.nextDouble() - 0.5) * 0.5 * c0.rh;
        md.sr = 5 + r.nextInt(3) + p.tier.ordinal();
        md.shaftFrom = (int) c0.y;
        Chamber cp = md.ch[2];
        md.pitX = cp.x + (r.nextDouble() - 0.5) * cp.rh * 0.4;
        md.pitZ = cp.z + (r.nextDouble() - 0.5) * cp.rh * 0.4;
        md.pr = 6 + r.nextInt(3);
        md.pitTop = (int) cp.y;
        md.waterY = yMid - 4;
        double top = 0;
        for (Chamber c : md.ch) top = Math.max(top, c.y + c.rv);
        md.topY = (int) top + 2;
        return md;
    }

    public static int[] chestSpot(HorizonPiece p) {
        Chamber c = build(p).ch[1];
        return new int[]{(int) Math.round(c.x), (int) Math.round(c.z)};
    }

    public static void generate(WorldGenLevel level, HorizonPiece p, BoundingBox box, RandomSource rand) {
        int[] r = range(p.getBoundingBox(), box);
        Model md = build(p);
        byte[] col = new byte[level.getHeight() + 2];
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean withChest = p.hasChest();
        for (int x = r[0]; x <= r[1]; x++) {
            for (int z = r[2]; z <= r[3]; z++) {
                int stand = column(level, p, md, col, m, rand, x, z);
                if (withChest && stand != NONE && x == p.chestX && z == p.chestZ) chest(level, m, rand, x, stand, z);
            }
        }
    }

    private static int column(WorldGenLevel level, HorizonPiece p, Model md, byte[] col, BlockPos.MutableBlockPos m, RandomSource rand, int x, int z) {
        final long s = p.seed;
        int minB = level.getMinBuildHeight();
        int yLo = Math.max(-52, minB + 1);
        int surf = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        double sdx = x - md.sx, sdz = z - md.sz;
        boolean inShaft = sdx * sdx + sdz * sdz < Math.pow(md.sr * (0.9 + 0.2 * NoiseUtil.value2(s + 31, x * 0.2, z * 0.2)), 2);
        int yHi = inShaft ? Math.min(surf, level.getMaxBuildHeight() - 3) : md.topY;
        if (yHi <= yLo + 2) return NONE;
        Arrays.fill(col, 0, yHi - minB + 2, SOLID);

        boolean any = inShaft;
        // camaras
        for (Chamber c : md.ch) {
            double ddx = x - c.x, ddz = z - c.z;
            double hz = (ddx * ddx + ddz * ddz) / (c.rh * c.rh);
            if (hz > 1.7) continue;
            int ya = Math.max((int) Math.floor(c.y - c.rv * 1.3), yLo), yb = Math.min((int) Math.ceil(c.y + c.rv * 1.3), yHi);
            for (int y = ya; y <= yb; y++) {
                double dy = (y - c.y) / c.rv;
                double f = hz + dy * dy;
                if (f < 0.55) {
                    col[y - minB] = OPEN;
                    any = true;
                } else if (f < 1.25) {
                    float n = NoiseUtil.value3(s + 11, x * 0.08, y * 0.10, z * 0.08);
                    if (f < 0.85 + 0.6 * (n - 0.5)) {
                        col[y - minB] = OPEN;
                        any = true;
                    }
                }
            }
        }
        // tuneles
        for (Tunnel t : md.tn) {
            if (x < t.minX || x > t.maxX || z < t.minZ || z > t.maxZ) continue;
            double vx = t.x2 - t.x1, vy = t.y2 - t.y1, vz = t.z2 - t.z1;
            double len2 = vx * vx + vy * vy + vz * vz;
            int ya = Math.max((int) Math.floor(Math.min(t.y1, t.y2) - t.r - 2), yLo), yb = Math.min((int) Math.ceil(Math.max(t.y1, t.y2) + t.r + 2), yHi);
            for (int y = ya; y <= yb; y++) {
                double k = len2 == 0 ? 0 : ((x - t.x1) * vx + (y - t.y1) * vy + (z - t.z1) * vz) / len2;
                k = k < 0 ? 0 : Math.min(k, 1.0);
                double px = t.x1 + vx * k - x, py = t.y1 + vy * k - y, pz = t.z1 + vz * k - z;
                double rr = t.r * (0.9 + 0.25 * NoiseUtil.value2(s + 21, x * 0.12 + y * 0.07, z * 0.12));
                if (px * px + py * py + pz * pz <= rr * rr) {
                    col[y - minB] = OPEN;
                    any = true;
                }
            }
        }
        // pozo vertical
        double pdx = x - md.pitX, pdz = z - md.pitZ;
        if (pdx * pdx + pdz * pdz < Math.pow(md.pr * (0.9 + 0.2 * NoiseUtil.value2(s + 32, x * 0.2, z * 0.2)), 2)) {
            for (int y = yLo; y <= Math.min(md.pitTop, yHi); y++) col[y - minB] = OPEN;
            any = true;
        }
        // chimenea a la superficie
        if (inShaft) {
            for (int y = Math.max(md.shaftFrom, yLo); y <= yHi; y++) col[y - minB] = OPEN;
        }
        if (!any) return NONE;
        // pilares
        for (Chamber c : md.ch) {
            for (double[] pl : c.pillars) {
                double ddx = x - pl[0], ddz = z - pl[1];
                double d2 = ddx * ddx + ddz * ddz;
                if (d2 > (pl[2] + 1) * (pl[2] + 1)) continue;
                int ya = Math.max((int) Math.floor(c.y - c.rv), yLo), yb = Math.min((int) Math.ceil(c.y + c.rv), yHi);
                for (int y = ya; y <= yb; y++) {
                    if (col[y - minB] != OPEN) continue;
                    double rad = pl[2] * (0.55 + 0.45 * Math.abs(y - c.y) / c.rv);
                    if (d2 <= rad * rad) col[y - minB] = PILLAR;
                }
            }
        }
        // agua
        for (int y = yLo; y <= Math.min(md.waterY, yHi); y++) {
            if (col[y - minB] == OPEN) col[y - minB] = WET;
        }

        // escritura
        for (int y = yLo; y <= yHi; y++) {
            byte v = col[y - minB];
            if (v == OPEN) set(level, m, x, y, z, AIR);
            else if (v == WET) set(level, m, x, y, z, WATER);
            else if (v == PILLAR) set(level, m, x, y, z, NoiseUtil.hash01(s, x, y >> 2, z) < 0.5f ? Blocks.DRIPSTONE_BLOCK.defaultBlockState() : rock(s, x, y, z));
        }

        // decoracion de suelos y techos
        float dens = density();
        int stand = NONE;
        boolean chestCol = x == p.chestX && z == p.chestZ;
        for (int y = yLo + 1; y < yHi; y++) {
            int i = y - minB;
            if (col[i] != OPEN) continue;
            if (col[i - 1] == SOLID && isSolid(level, m, x, y - 1, z)) {
                if (chestCol && stand == NONE && y > md.waterY) stand = y;
                if (dens > 0.0f) decorateFloor(level, m, rand, p.variant, x, y, z, dens);
            }
            if (dens > 0.0f && col[i + 1] == SOLID && isSolid(level, m, x, y + 1, z)) {
                decorateCeiling(level, m, rand, p.variant, x, y, z, dens);
            }
        }
        return stand;
    }

    private static BlockState dripstone(Direction dir) {
        return Blocks.POINTED_DRIPSTONE.defaultBlockState()
                .setValue(PointedDripstoneBlock.TIP_DIRECTION, dir)
                .setValue(PointedDripstoneBlock.THICKNESS, DripstoneThickness.TIP);
    }

    private static void decorateFloor(WorldGenLevel level, BlockPos.MutableBlockPos m, RandomSource rand, int variant, int x, int y, int z, float dens) {
        float r = rand.nextFloat() / dens;
        switch (variant) {
            case 0 -> {
                if (rand.nextFloat() < 0.7f) set(level, m, x, y - 1, z, MOSS);
                if (r < 0.08f) set(level, m, x, y, z, Blocks.MOSS_CARPET.defaultBlockState());
                else if (r < 0.11f) set(level, m, x, y, z, GRASS);
                else if (r < 0.125f) set(level, m, x, y, z, Blocks.AZALEA.defaultBlockState());
            }
            case 1 -> {
                if (rand.nextFloat() < 0.35f) set(level, m, x, y - 1, z, Blocks.CALCITE.defaultBlockState());
                if (r < 0.03f) set(level, m, x, y, z, Blocks.AMETHYST_CLUSTER.defaultBlockState());
            }
            default -> {
                if (rand.nextFloat() < 0.4f) set(level, m, x, y - 1, z, Blocks.DRIPSTONE_BLOCK.defaultBlockState());
                if (r < 0.05f) set(level, m, x, y, z, dripstone(Direction.UP));
            }
        }
    }

    private static void decorateCeiling(WorldGenLevel level, BlockPos.MutableBlockPos m, RandomSource rand, int variant, int x, int y, int z, float dens) {
        float r = rand.nextFloat() / dens;
        switch (variant) {
            case 0 -> {
                if (r < 0.04f) hangVines(level, m, rand, x, y, z, 2 + rand.nextInt(8));
                else if (r < 0.048f) set(level, m, x, y + 1, z, Blocks.SHROOMLIGHT.defaultBlockState());
            }
            case 1 -> {
                if (r < 0.03f) set(level, m, x, y, z, Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
                else if (r < 0.04f) set(level, m, x, y + 1, z, Blocks.AMETHYST_BLOCK.defaultBlockState());
            }
            default -> {
                if (r < 0.06f) set(level, m, x, y, z, dripstone(Direction.DOWN));
            }
        }
    }
}
