package com.beyondthehorizon.registry;

import com.beyondthehorizon.BeyondTheHorizon;
import com.beyondthehorizon.worldgen.HorizonPiece;
import com.beyondthehorizon.worldgen.HorizonStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModStructures {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, BeyondTheHorizon.MOD_ID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, BeyondTheHorizon.MOD_ID);

    public static final RegistryObject<StructureType<HorizonStructure>> HORIZON =
            STRUCTURE_TYPES.register("horizon", () -> () -> HorizonStructure.CODEC);

    public static final RegistryObject<StructurePieceType> HORIZON_PIECE =
            PIECES.register("horizon_piece", () -> (StructurePieceType) (ctx, tag) -> new HorizonPiece(ctx, tag));

    private ModStructures() {}
}
