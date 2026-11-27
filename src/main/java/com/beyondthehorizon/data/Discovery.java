package com.beyondthehorizon.data;

import com.beyondthehorizon.location.LocationType;
import com.beyondthehorizon.location.Tier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

/** Un lugar extraordinario descubierto por un jugador. El nombre se regenera desde nameSeed. */
public class Discovery {
    public final long id;
    public final LocationType type;
    public final Tier tier;
    public final int x, y, z, radius, height;
    public final long nameSeed, gameTime, realTime;
    public boolean pinned;

    public Discovery(long id, LocationType type, Tier tier, int x, int y, int z, int radius, int height,
                     long nameSeed, long gameTime, long realTime, boolean pinned) {
        this.id = id; this.type = type; this.tier = tier;
        this.x = x; this.y = y; this.z = z; this.radius = radius; this.height = height;
        this.nameSeed = nameSeed; this.gameTime = gameTime; this.realTime = realTime; this.pinned = pinned;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putLong("id", id);
        t.putInt("type", type.ordinal());
        t.putInt("tier", tier.ordinal());
        t.putInt("x", x); t.putInt("y", y); t.putInt("z", z);
        t.putInt("radius", radius); t.putInt("height", height);
        t.putLong("seed", nameSeed); t.putLong("game", gameTime); t.putLong("real", realTime);
        t.putBoolean("pin", pinned);
        return t;
    }

    public static Discovery load(CompoundTag t) {
        return new Discovery(t.getLong("id"), LocationType.byOrdinal(t.getInt("type")), Tier.byOrdinal(t.getInt("tier")),
                t.getInt("x"), t.getInt("y"), t.getInt("z"), t.getInt("radius"), t.getInt("height"),
                t.getLong("seed"), t.getLong("game"), t.getLong("real"), t.getBoolean("pin"));
    }

    public void write(FriendlyByteBuf b) {
        b.writeLong(id);
        b.writeByte(type.ordinal());
        b.writeByte(tier.ordinal());
        b.writeInt(x); b.writeInt(y); b.writeInt(z);
        b.writeVarInt(radius); b.writeVarInt(height);
        b.writeLong(nameSeed); b.writeLong(gameTime); b.writeLong(realTime);
        b.writeBoolean(pinned);
    }

    public static Discovery read(FriendlyByteBuf b) {
        long id = b.readLong();
        LocationType type = LocationType.byOrdinal(b.readByte());
        Tier tier = Tier.byOrdinal(b.readByte());
        int x = b.readInt(), y = b.readInt(), z = b.readInt();
        int radius = b.readVarInt(), height = b.readVarInt();
        long seed = b.readLong(), game = b.readLong(), real = b.readLong();
        boolean pin = b.readBoolean();
        return new Discovery(id, type, tier, x, y, z, radius, height, seed, game, real, pin);
    }
}
