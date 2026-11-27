package com.beyondthehorizon.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Datos de exploracion de un jugador. */
public class PlayerExploration {
    public static final int MAX_MARKERS = 64;
    public final Map<Long, Discovery> discoveries = new LinkedHashMap<>();
    public final List<Marker> markers = new ArrayList<>();
    public boolean atlasGiven;

    public boolean has(long id) { return discoveries.containsKey(id); }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putBoolean("atlas", atlasGiven);
        ListTag d = new ListTag();
        for (Discovery x : discoveries.values()) d.add(x.save());
        t.put("d", d);
        ListTag m = new ListTag();
        for (Marker x : markers) m.add(x.save());
        t.put("m", m);
        return t;
    }

    public static PlayerExploration load(CompoundTag t) {
        PlayerExploration p = new PlayerExploration();
        p.atlasGiven = t.getBoolean("atlas");
        for (Tag e : t.getList("d", Tag.TAG_COMPOUND)) {
            Discovery d = Discovery.load((CompoundTag) e);
            p.discoveries.put(d.id, d);
        }
        for (Tag e : t.getList("m", Tag.TAG_COMPOUND)) p.markers.add(Marker.load((CompoundTag) e));
        return p;
    }
}
