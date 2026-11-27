package com.beyondthehorizon.registry;

import com.beyondthehorizon.BeyondTheHorizon;
import com.beyondthehorizon.block.UpdraftBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BeyondTheHorizon.MOD_ID);

    public static final RegistryObject<Block> UPDRAFT = BLOCKS.register("updraft_vent",
            () -> new UpdraftBlock(BlockBehaviour.Properties.of().noCollission().noOcclusion().replaceable()
                    .strength(0.0F).noLootTable().pushReaction(PushReaction.DESTROY)));

    private ModBlocks() {}
}
