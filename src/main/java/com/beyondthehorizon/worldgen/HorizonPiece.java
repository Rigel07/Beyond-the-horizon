package com.beyondthehorizon.worldgen;

import com.beyondthehorizon.config.HorizonConfig;
import com.beyondthehorizon.location.LocationType;
import com.beyondthehorizon.location.Tier;
import com.beyondthehorizon.registry.ModStructures;
import com.beyondthehorizon.worldgen.gen.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Una localizacion extraordinaria. Se genera columna a columna como funcion pura de las
 * coordenadas y la semilla, asi que cada chunk coloca su porcion sin estado compartido.
 */
public class HorizonPiece extends StructurePiece {
    public final LocationType type;
    public final Tier tier;
    public final int cx, cz, baseY, radius, height, variant, extra;
    public final long seed;
    public final int chestX, chestZ;

    public HorizonPiece(LocationType type, Tier tier, int cx, int cz, int baseY, int radius, int height,
                        int variant, int extra, long seed, BoundingBox box) {
        super(ModStructures.HORIZON_PIECE.get(), 0, box);
        this.type = type;
        this.tier = tier;
        this.cx = cx;
        this.cz = cz;
        this.baseY = baseY;
        this.radius = radius;
        this.height = height;
        this.variant = variant;
        this.extra = extra;
        this.seed = seed;
        int[] c = computeChest();
        this.chestX = c[0];
        this.chestZ = c[1];
    }

    public HorizonPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.HORIZON_PIECE.get(), tag);
        this.type = LocationType.byOrdinal(tag.getInt("Type"));
        this.tier = Tier.byOrdinal(tag.getInt("Tier"));
        this.cx = tag.getInt("Cx");
        this.cz = tag.getInt("Cz");
        this.baseY = tag.getInt("BaseY");
        this.radius = tag.getInt("Radius");
        this.height = tag.getInt("Height");
        this.variant = tag.getInt("Variant");
        this.extra = tag.getInt("Extra");
        this.seed = tag.getLong("Seed");
        int[] c = computeChest();
        this.chestX = c[0];
        this.chestZ = c[1];
    }

    private int[] computeChest() {
        switch (type) {
            case HOLLOW_MOUNTAIN: return HollowMountainGen.chestSpot(this);
            case HIDDEN_VALLEY: return HiddenValleyGen.chestSpot(this);
            case FLOATING_ISLANDS: return FloatingIslandsGen.chestSpot(this);
            case GREAT_CAVERN: return GreatCavernGen.chestSpot(this);
            case PLATEAU: return PlateauGen.chestSpot(this);
            default: return GiantArchGen.chestSpot(this);
        }
    }

    public boolean hasChest() {
        return HorizonConfig.CHESTS.get() && (tier == Tier.LEGENDARY || (tier == Tier.RARE && ((seed >>> 3) & 1L) == 0L));
    }

    /** Zona "dentro" del lugar (descubrimiento y efectos ambientales). */
    public boolean containsForEffects(int x, int y, int z) {
        double d = Math.hypot(x - cx, z - cz);
        switch (type) {
            case HOLLOW_MOUNTAIN: return d < radius * 0.5 && y >= baseY - 12 && y <= baseY + height * 0.55;
            case HIDDEN_VALLEY: return d < radius * 0.85 && y >= baseY - 10;
            case FLOATING_ISLANDS: return d < radius && y >= extra - 45;
            case GREAT_CAVERN: return d < radius * 0.9 && y < baseY - 14;
            case PLATEAU: return d < radius * 0.95 && y >= baseY + height * 0.7;
            default: return d < radius;
        }
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("Type", type.ordinal());
        tag.putInt("Tier", tier.ordinal());
        tag.putInt("Cx", cx);
        tag.putInt("Cz", cz);
        tag.putInt("BaseY", baseY);
        tag.putInt("Radius", radius);
        tag.putInt("Height", height);
        tag.putInt("Variant", variant);
        tag.putInt("Extra", extra);
        tag.putLong("Seed", seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager sm, ChunkGenerator gen, RandomSource random,
                            BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        switch (type) {
            case HOLLOW_MOUNTAIN -> HollowMountainGen.generate(level, this, box, random);
            case HIDDEN_VALLEY -> HiddenValleyGen.generate(level, this, box, random);
            case FLOATING_ISLANDS -> FloatingIslandsGen.generate(level, this, box, random);
            case GREAT_CAVERN -> GreatCavernGen.generate(level, this, box, random);
            case PLATEAU -> PlateauGen.generate(level, this, box, random);
            case GIANT_ARCH -> GiantArchGen.generate(level, this, box, random);
        }
    }
}
