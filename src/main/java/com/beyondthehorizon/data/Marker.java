package com.beyondthehorizon.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

/** Marcador personal del jugador. */
public record Marker(String name, int x, int y, int z) {
    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("name", name);
        t.putInt("x", x); t.putInt("y", y); t.putInt("z", z);
        return t;
    }

    public static Marker load(CompoundTag t) {
        return new Marker(t.getString("name"), t.getInt("x"), t.getInt("y"), t.getInt("z"));
    }

    public void write(FriendlyByteBuf b) {
        b.writeUtf(name, 32);
        b.writeInt(x); b.writeInt(y); b.writeInt(z);
    }

    public static Marker read(FriendlyByteBuf b) {
        return new Marker(b.readUtf(32), b.readInt(), b.readInt(), b.readInt());
    }
}
