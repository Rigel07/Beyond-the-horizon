package com.beyondthehorizon.registry;

import com.beyondthehorizon.BeyondTheHorizon;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, BeyondTheHorizon.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.beyond_the_horizon"))
            .icon(() -> new ItemStack(ModItems.ATLAS.get()))
            .displayItems((params, output) -> {
                output.accept(ModItems.ATLAS.get());
                output.accept(ModItems.COMPASS.get());
                output.accept(ModBlocks.UPDRAFT.get());
            })
            .build());

    private ModCreativeTabs() {}
}
