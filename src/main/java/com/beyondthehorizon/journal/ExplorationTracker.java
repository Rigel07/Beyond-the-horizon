package com.beyondthehorizon.journal;

import com.beyondthehorizon.BeyondTheHorizon;
import com.beyondthehorizon.config.HorizonConfig;
import com.beyondthehorizon.data.Discovery;
import com.beyondthehorizon.data.ExplorationData;
import com.beyondthehorizon.data.PlayerExploration;
import com.beyondthehorizon.location.NameGenerator;
import com.beyondthehorizon.network.PacketHandler;
import com.beyondthehorizon.network.ZoneStatePacket;
import com.beyondthehorizon.registry.ModItems;
import com.beyondthehorizon.worldgen.HorizonPiece;
import com.beyondthehorizon.worldgen.HorizonStructure;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Detecta en que localizacion esta cada jugador (cada pocos ticks), registra descubrimientos y avisa al cliente. */
@Mod.EventBusSubscriber(modid = BeyondTheHorizon.MOD_ID)
public final class ExplorationTracker {
    private ExplorationTracker() {}

    private static final Map<UUID, Integer> LAST_ZONE = new HashMap<>();

    private record Zone(HorizonPiece piece, long id) {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % HorizonConfig.DETECTION_INTERVAL.get() != 0) return;
        ServerLevel level = player.serverLevel();
        Zone zone = level.dimension() == Level.OVERWORLD ? detect(level, player.blockPosition()) : null;
        int code = zone == null ? -1 : zone.piece().type.ordinal() * 100 + zone.piece().tier.ordinal() * 10 + zone.piece().variant;
        Integer prev = LAST_ZONE.put(player.getUUID(), code);
        if (prev == null || prev != code) {
            if (zone == null) PacketHandler.sendTo(player, new ZoneStatePacket(-1, 0, 0));
            else PacketHandler.sendTo(player, new ZoneStatePacket(zone.piece().type.ordinal(), zone.piece().tier.ordinal(), zone.piece().variant));
        }
        if (zone != null) register(player, zone);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_ZONE.remove(event.getEntity().getUUID());
    }

    private static Zone detect(ServerLevel level, BlockPos pos) {
        StructureManager sm = level.structureManager();
        Map<Structure, LongSet> map = sm.getAllStructuresAt(pos);
        if (map.isEmpty()) return null;
        for (Map.Entry<Structure, LongSet> en : map.entrySet()) {
            if (!(en.getKey() instanceof HorizonStructure)) continue;
            final Zone[] found = new Zone[1];
            sm.fillStartsForStructure(en.getKey(), en.getValue(), start -> {
                if (found[0] != null || !start.getBoundingBox().isInside(pos)) return;
                for (StructurePiece sp : start.getPieces()) {
                    if (sp instanceof HorizonPiece hp && hp.containsForEffects(pos.getX(), pos.getY(), pos.getZ())) {
                        found[0] = new Zone(hp, start.getChunkPos().toLong());
                    }
                }
            });
            if (found[0] != null) return found[0];
        }
        return null;
    }

    private static void register(ServerPlayer player, Zone zone) {
        if (player.getServer() == null) return;
        ExplorationData data = ExplorationData.get(player.getServer());
        PlayerExploration pe = data.player(player.getUUID());
        if (pe.has(zone.id())) return;
        HorizonPiece hp = zone.piece();
        long nameSeed = zone.id() * 0x9E3779B97F4A7C15L ^ hp.seed;
        Discovery d = new Discovery(zone.id(), hp.type, hp.tier, hp.cx, hp.baseY, hp.cz, hp.radius, hp.height,
                nameSeed, player.level().getGameTime(), System.currentTimeMillis(), false);
        pe.discoveries.put(d.id, d);
        data.setDirty();

        MutableComponent name = NameGenerator.generate(d.type, d.nameSeed);
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 25));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("message.beyond_the_horizon.discovered").withStyle(ChatFormatting.GOLD)));
        player.connection.send(new ClientboundSetSubtitleTextPacket(name.copy().withStyle(d.tier.color)));
        player.sendSystemMessage(Component.translatable("message.beyond_the_horizon.logged", name.copy().withStyle(d.tier.color),
                Component.translatable(d.type.translationKey()), Component.translatable(d.tier.translationKey())));
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6F, 1.2F);

        if (!pe.atlasGiven && HorizonConfig.GIVE_ATLAS.get()) {
            pe.atlasGiven = true;
            ItemStack atlas = new ItemStack(ModItems.ATLAS.get());
            if (!player.getInventory().add(atlas)) player.drop(atlas, false);
        }
        ExplorationService.sync(player);
    }
}
