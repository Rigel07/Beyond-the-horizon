package com.beyondthehorizon.journal;

import com.beyondthehorizon.data.ExplorationData;
import com.beyondthehorizon.data.PlayerExploration;
import com.beyondthehorizon.network.PacketHandler;
import com.beyondthehorizon.network.SyncJournalPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;

import java.util.ArrayList;

public final class ExplorationService {
    private ExplorationService() {}

    private static final ResourceLocation[] DISTANCE_STATS = {
            Stats.WALK_ONE_CM, Stats.SPRINT_ONE_CM, Stats.CROUCH_ONE_CM, Stats.SWIM_ONE_CM, Stats.FLY_ONE_CM,
            Stats.AVIATE_ONE_CM, Stats.CLIMB_ONE_CM, Stats.WALK_ON_WATER_ONE_CM, Stats.WALK_UNDER_WATER_ONE_CM,
            Stats.BOAT_ONE_CM, Stats.HORSE_ONE_CM, Stats.MINECART_ONE_CM, Stats.PIG_ONE_CM, Stats.STRIDER_ONE_CM};

    public static long totalDistanceCm(ServerPlayer player) {
        long sum = 0;
        for (ResourceLocation s : DISTANCE_STATS) sum += player.getStats().getValue(Stats.CUSTOM.get(s));
        return sum;
    }

    /** Envia el diario completo al jugador. */
    public static void sync(ServerPlayer player) {
        if (player.getServer() == null) return;
        PlayerExploration pe = ExplorationData.get(player.getServer()).player(player.getUUID());
        BlockPos spawn = player.serverLevel().getSharedSpawnPos();
        PacketHandler.sendTo(player, new SyncJournalPacket(new ArrayList<>(pe.discoveries.values()),
                new ArrayList<>(pe.markers), totalDistanceCm(player), spawn.getX(), spawn.getZ()));
    }
}
