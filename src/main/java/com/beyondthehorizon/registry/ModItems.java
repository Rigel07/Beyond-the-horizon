package com.beyondthehorizon.registry;

import com.beyondthehorizon.BeyondTheHorizon;
import com.beyondthehorizon.item.ExplorerAtlasItem;
import com.beyondthehorizon.item.HorizonCompassItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BeyondTheHorizon.MOD_ID);

    public static final RegistryObject<Item> ATLAS = ITEMS.register("explorers_atlas",
            () -> new ExplorerAtlasItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> COMPASS = ITEMS.register("horizon_compass",
            () -> new HorizonCompassItem(new Item.Properties().durability(32)));

    private ModItems() {}
}
