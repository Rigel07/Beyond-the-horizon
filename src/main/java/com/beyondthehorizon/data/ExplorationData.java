package com.beyondthehorizon.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Persistencia por mundo (se guarda junto al overworld). Solo guarda lo imprescindible. */
public class ExplorationData extends SavedData {
    private static final String NAME = "beyond_the_horizon_exploration";
    private final Map<UUID, PlayerExploration> players = new HashMap<>();

    public static ExplorationData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ExplorationData::load, ExplorationData::new, NAME);
    }

    public PlayerExploration player(UUID id) {
        return players.computeIfAbsent(id, k -> new PlayerExploration());
    }

    public static ExplorationData load(CompoundTag tag) {
        ExplorationData d = new ExplorationData();
        for (Tag e : tag.getList("players", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) e;
            d.players.put(c.getUUID("uuid"), PlayerExploration.load(c.getCompound("data")));
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, PlayerExploration> en : players.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putUUID("uuid", en.getKey());
            c.put("data", en.getValue().save());
            list.add(c);
        }
        tag.put("players", list);
        return tag;
    }
}
