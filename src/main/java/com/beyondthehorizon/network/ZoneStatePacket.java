package com.beyondthehorizon.network;

import com.beyondthehorizon.client.ZoneClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: en que tipo de lugar esta el jugador (-1 = ninguno). */
public class ZoneStatePacket {
    public final int type, tier, variant;

    public ZoneStatePacket(int type, int tier, int variant) {
        this.type = type;
        this.tier = tier;
        this.variant = variant;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(type + 1);
        buf.writeVarInt(tier);
        buf.writeVarInt(variant);
    }

    public static ZoneStatePacket decode(FriendlyByteBuf buf) {
        return new ZoneStatePacket(buf.readVarInt() - 1, buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(ZoneStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ZoneClientState.set(msg.type, msg.tier, msg.variant)));
        ctx.get().setPacketHandled(true);
    }
}
