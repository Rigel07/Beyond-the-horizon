package com.beyondthehorizon.item;

import com.beyondthehorizon.config.HorizonConfig;
import com.beyondthehorizon.location.LocationType;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.ArrayList;
import java.util.List;

/** Brujula del Horizonte: indica direccion y distancia aproximada al lugar extraordinario mas cercano. */
public class HorizonCompassItem extends Item {
    private static final String[] DIRS = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};

    public HorizonCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(Items.AMETHYST_SHARD);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.consume(stack);
        if (level.dimension() != Level.OVERWORLD || !(level instanceof ServerLevel sl)) {
            player.displayClientMessage(Component.translatable("message.beyond_the_horizon.compass.wrong_dimension"), true);
            return InteractionResultHolder.fail(stack);
        }
        Registry<Structure> reg = sl.registryAccess().registryOrThrow(Registries.STRUCTURE);
        List<Holder<Structure>> list = new ArrayList<>();
        for (LocationType t : LocationType.values()) {
            reg.getHolder(t.structureKey()).ifPresent(list::add);
        }
        player.getCooldowns().addCooldown(this, HorizonConfig.COMPASS_COOLDOWN.get() * 20);
        if (list.isEmpty()) return InteractionResultHolder.fail(stack);

        Pair<BlockPos, Holder<Structure>> found = sl.getChunkSource().getGenerator()
                .findNearestMapStructure(sl, HolderSet.direct(list), player.blockPosition(), HorizonConfig.COMPASS_CELLS.get(), false);
        if (found == null) {
            player.displayClientMessage(Component.translatable("message.beyond_the_horizon.compass.none"), true);
            return InteractionResultHolder.success(stack);
        }
        BlockPos pos = found.getFirst();
        double dx = pos.getX() - player.getX();
        double dz = pos.getZ() - player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        int idx = (int) Math.round(Math.atan2(dx, -dz) / (Math.PI / 4.0));
        idx = ((idx % 8) + 8) % 8;
        long rounded = Math.max(50L, Math.round(dist / 50.0) * 50L);
        player.displayClientMessage(Component.translatable("message.beyond_the_horizon.compass.found",
                Component.translatable("bth.dir." + DIRS[idx]), rounded), true);
        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        return InteractionResultHolder.success(stack);
    }
}
