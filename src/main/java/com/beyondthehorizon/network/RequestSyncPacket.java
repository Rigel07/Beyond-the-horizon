package com.beyondthehorizon.network;

import com.beyondthehorizon.journal.ExplorationService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: pide el contenido del diario. */
public class RequestSyncPacket {
    public void encode(FriendlyByteBuf buf) {}

    public static RequestSyncPacket decode(FriendlyByteBuf buf) {
        return new RequestSyncPacket();
    }

    public static void handle(RequestSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ExplorationService.sync(p);
        });
        ctx.get().setPacketHandled(true);
    }
}
