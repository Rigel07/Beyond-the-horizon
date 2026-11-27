package com.beyondthehorizon;

import com.beyondthehorizon.config.HorizonClientConfig;
import com.beyondthehorizon.config.HorizonConfig;
import com.beyondthehorizon.network.PacketHandler;
import com.beyondthehorizon.registry.ModBlocks;
import com.beyondthehorizon.registry.ModCreativeTabs;
import com.beyondthehorizon.registry.ModItems;
import com.beyondthehorizon.registry.ModStructures;
import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(BeyondTheHorizon.MOD_ID)
public class BeyondTheHorizon {
    public static final String MOD_ID = "beyond_the_horizon";
    public static final Logger LOGGER = LogUtils.getLogger();

    public BeyondTheHorizon() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(bus);
        ModItems.ITEMS.register(bus);
        ModStructures.STRUCTURE_TYPES.register(bus);
        ModStructures.PIECES.register(bus);
        ModCreativeTabs.TABS.register(bus);
        bus.addListener(this::commonSetup);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, HorizonConfig.SPEC, "beyond_the_horizon-common.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, HorizonClientConfig.SPEC, "beyond_the_horizon-client.toml");
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(PacketHandler::register);
    }
}
