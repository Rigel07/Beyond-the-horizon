package com.beyondthehorizon.worldgen.gen;

import com.beyondthehorizon.config.HorizonConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluids;

/** Utilidades compartidas por los generadores. Todo es funcion pura de (x,y,z,semilla). */
public final class GenUtil {
    private GenUtil() {}

    public static final int NONE = Integer.MIN_VALUE;
    public static final ResourceLocation LOOT = new ResourceLocation("beyond_the_horizon", "chests/horizon_treasure");

    public static final BlockState AIR = Blocks.AIR.defaultBlockState();
    public static final BlockState WATER = Blocks.WATER.defaultBlockState();
    public static final BlockState STONE = Blocks.STONE.defaultBlockState();
    public static final BlockState ANDESITE = Blocks.ANDESITE.defaultBlockState();
    public static final BlockState TUFF = Blocks.TUFF.defaultBlockState();
    public static final BlockState DIORITE = Blocks.DIORITE.defaultBlockState();
    public static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    public static final BlockState GRASS_BLOCK = Blocks.GRASS_BLOCK.defaultBlockState();
    public static final BlockState MOSS = Blocks.MOSS_BLOCK.defaultBlockState();
    public static final BlockState SNOW_BLOCK = Blocks.SNOW_BLOCK.defaultBlockState();
    public static final BlockState GRAVEL = Blocks.GRAVEL.defaultBlockState();
    public static final BlockState GRASS = Blocks.GRASS.defaultBlockState();
    public static final BlockState FERN = Blocks.FERN.defaultBlockState();
    public static final BlockState PODZOL = Blocks.PODZOL.defaultBlockState();

    private static final BlockState[] BADLANDS = {
            Blocks.TERRACOTTA.defaultBlockState(), Blocks.ORANGE_TERRACOTTA.defaultBlockState(),
            Blocks.WHITE_TERRACOTTA.defaultBlockState(), Blocks.YELLOW_TERRACOTTA.defaultBlockState(),
            Blocks.BROWN_TERRACOTTA.defaultBlockState(), Blocks.RED_TERRACOTTA.defaultBlockState(),
            Blocks.TERRACOTTA.defaultBlockState()};
    private static final BlockState[] FLOWERS = {
            Blocks.DANDELION.defaultBlockState(), Blocks.POPPY.defaultBlockState(), Blocks.AZURE_BLUET.defaultBlockState(),
            Blocks.CORNFLOWER.defaultBlockState(), Blocks.OXEYE_DAISY.defaultBlockState(), Blocks.ALLIUM.defaultBlockState(),
            Blocks.PINK_TULIP.defaultBlockState(), Blocks.LILY_OF_THE_VALLEY.defaultBlockState()};

    // ---------- bloques ----------
    public static void set(WorldGenLevel l, BlockPos.MutableBlockPos m, int x, int y, int z, BlockState s) {
        m.set(x, y, z);
        l.setBlock(m, s, 2);
    }

    public static BlockState get(WorldGenLevel l, BlockPos.MutableBlockPos m, int x, int y, int z) {
        m.set(x, y, z);
        return l.getBlockState(m);
    }

    public static boolean isAir(WorldGenLevel l, BlockPos.MutableBlockPos m, int x, int y, int z) {
        return get(l, m, x, y, z).isAir();
    }

    public static boolean isSolid(WorldGenLevel l, BlockPos.MutableBlockPos m, int x, int y, int z) {
        BlockState s = get(l, m, x, y, z);
        return !s.isAir() && s.getFluidState().isEmpty();
    }

    public static void water(WorldGenLevel l, BlockPos.MutableBlockPos m, int x, int y, int z, boolean tick) {
        set(l, m, x, y, z, WATER);
        if (tick) l.scheduleTick(new BlockPos(x, y, z), Fluids.WATER, 0);
    }

    public static BlockState leaves(Block b) {
        return b.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    public static BlockState rock(long s, int x, int y, int z) {
        float h = NoiseUtil.hash01(s + 77, x >> 2, y >> 2, z >> 2);
        if (h < 0.16f) return ANDESITE;
        if (h > 0.93f) return TUFF;
        if (h > 0.89f) return DIORITE;
        return STONE;
    }

    /** Estratos horizontales de roca. palette: 0 piedra, 2 mesa (terracota). */
    public static BlockState strata(long s, int x, int y, int z, int palette) {
        int off = (int) (NoiseUtil.value2(s + 5, x * 0.04, z * 0.04) * 8.0f);
        int band = Math.floorMod(Math.floorDiv(y + off, 3), 7);
        if (palette == 2) return BADLANDS[band];
        switch (band) {
            case 1: case 6: return ANDESITE;
            case 3: return TUFF;
            case 5: return Blocks.CALCITE.defaultBlockState();
            default: return STONE;
        }
    }

    public static BlockState flower(RandomSource r, int variant) {
        if (variant == 1) return FLOWERS[r.nextBoolean() ? 6 : 5];
        return FLOWERS[r.nextInt(FLOWERS.length)];
    }

    // ---------- geometria ----------
    public static int[] range(BoundingBox pieceBox, BoundingBox chunkBox) {
        return new int[]{Math.max(chunkBox.minX(), pieceBox.minX()), Math.min(chunkBox.maxX(), pieceBox.maxX()),
                Math.max(chunkBox.minZ(), pieceBox.minZ()), Math.min(chunkBox.maxZ(), pieceBox.maxZ())};
    }

    public static boolean near(int x, int z, int px, int pz, int d) {
        return Math.abs(x - px) <= d && Math.abs(z - pz) <= d;
    }

    /** true si (x,z) esta al menos margin bloques dentro del chunk (para que las copas no se salgan). */
    public static boolean inInner(BoundingBox box, int x, int z, int margin) {
        return x >= box.minX() + margin && x <= box.maxX() - margin && z >= box.minZ() + margin && z <= box.maxZ() - margin;
    }

    public static float density() {
        return HorizonConfig.DECOR_DENSITY.get().floatValue();
    }

    /** Altura de agujas/rocas en rejilla (0 si no hay). */
    public static int spireHeight(long s, int x, int z, int cell, float prob, double rMin, double rMax, int hMin, int hMax) {
        int gx = Math.floorDiv(x, cell), gz = Math.floorDiv(z, cell);
        int best = 0;
        for (int ix = gx - 1; ix <= gx + 1; ix++) {
            for (int iz = gz - 1; iz <= gz + 1; iz++) {
                if (NoiseUtil.hash01(s, ix, 1, iz) > prob) continue;
                double px = ix * cell + cell * (0.2 + 0.6 * NoiseUtil.hash01(s, ix, 2, iz));
                double pz = iz * cell + cell * (0.2 + 0.6 * NoiseUtil.hash01(s, ix, 3, iz));
                double r = rMin + (rMax - rMin) * NoiseUtil.hash01(s, ix, 4, iz);
                double h = hMin + (hMax - hMin) * NoiseUtil.hash01(s, ix, 5, iz);
                double dd = Math.hypot(x - px, z - pz);
                if (dd >= r) continue;
                best = Math.max(best, (int) (h * Math.pow(1.0 - dd / r, 0.8)));
            }
        }
        return best;
    }

    // ---------- arboles ----------
    public record TreeStyle(BlockState log, BlockState leaves, int minH, int maxH, int crown, boolean cone) {}

    public static final TreeStyle OAK = new TreeStyle(Blocks.OAK_LOG.defaultBlockState(), leaves(Blocks.OAK_LEAVES), 5, 8, 3, false);
    public static final TreeStyle BIRCH = new TreeStyle(Blocks.BIRCH_LOG.defaultBlockState(), leaves(Blocks.BIRCH_LEAVES), 6, 9, 3, false);
    public static final TreeStyle CHERRY = new TreeStyle(Blocks.CHERRY_LOG.defaultBlockState(), leaves(Blocks.CHERRY_LEAVES), 5, 7, 3, false);
    public static final TreeStyle SPRUCE = new TreeStyle(Blocks.SPRUCE_LOG.defaultBlockState(), leaves(Blocks.SPRUCE_LEAVES), 8, 14, 3, true);

    public static TreeStyle treeStyle(int variant, RandomSource r) {
        if (variant == 1) return CHERRY;
        if (variant == 2) return SPRUCE;
        return r.nextInt(3) == 0 ? BIRCH : OAK;
    }

    /** Arbol sencillo. y = bloque de suelo; el tronco empieza en y+1. Copa maxima 4 de radio. */
    public static void tree(WorldGenLevel l, BlockPos.MutableBlockPos m, RandomSource r, int x, int y, int z, TreeStyle st) {
        int trunk = st.minH() + r.nextInt(st.maxH() - st.minH() + 1);
        int base = y + 1;
        for (int i = 0; i < trunk; i++) set(l, m, x, base + i, z, st.log());
        int top = base + trunk;
        int crown = Math.min(st.crown(), 4);
        if (st.cone()) {
            putLeaf(l, m, x, top, z, st.leaves());
            putLeaf(l, m, x, top + 1, z, st.leaves());
            for (int ly = 1; ly < trunk - 1; ly++) {
                int yy = top - ly;
                int rad = Math.min(crown, 1 + (ly + 1) / 2);
                for (int dx = -rad; dx <= rad; dx++) {
                    for (int dz = -rad; dz <= rad; dz++) {
                        if (dx == 0 && dz == 0) continue;
                        if (dx * dx + dz * dz <= rad * rad + 1) putLeaf(l, m, x + dx, yy, z + dz, st.leaves());
                    }
                }
            }
        } else {
            int cy = top - 1;
            for (int dx = -crown; dx <= crown; dx++) {
                for (int dz = -crown; dz <= crown; dz++) {
                    for (int dy = -crown + 1; dy <= crown; dy++) {
                        double d2 = dx * dx + dz * dz + dy * dy * 1.4;
                        if (d2 <= crown * crown + 1 && (d2 < crown * crown - 2 || r.nextFloat() < 0.7f)) {
                            putLeaf(l, m, x + dx, cy + dy, z + dz, st.leaves());
                        }
                    }
                }
            }
        }
    }

    private static void putLeaf(WorldGenLevel l, BlockPos.MutableBlockPos m, int x, int y, int z, BlockState leaf) {
        if (isAir(l, m, x, y, z)) set(l, m, x, y, z, leaf);
    }

    // ---------- decoracion ----------
    /** Enredaderas con bayas colgando. y = primera celda de aire bajo el techo. */
    public static void hangVines(WorldGenLevel l, BlockPos.MutableBlockPos m, RandomSource r, int x, int y, int z, int len) {
        int n = 0;
        while (n < len && isAir(l, m, x, y - n, z)) n++;
        for (int i = 0; i < n; i++) {
            boolean berries = r.nextFloat() < 0.4f;
            BlockState st = i == n - 1
                    ? Blocks.CAVE_VINES.defaultBlockState().setValue(BlockStateProperties.BERRIES, berries)
                    : Blocks.CAVE_VINES_PLANT.defaultBlockState().setValue(BlockStateProperties.BERRIES, berries);
            set(l, m, x, y - i, z, st);
        }
    }

    public static void chest(WorldGenLevel l, BlockPos.MutableBlockPos m, RandomSource r, int x, int y, int z) {
        set(l, m, x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(r)));
        m.set(x, y, z);
        RandomizableContainerBlockEntity.setLootTable(l, r, m, LOOT);
    }
}
