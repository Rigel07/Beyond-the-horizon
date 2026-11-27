package com.beyondthehorizon.network;

import com.beyondthehorizon.data.ExplorationData;
import com.beyondthehorizon.data.PlayerExploration;
import com.beyondthehorizon.journal.ExplorationService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: borra un marcador personal. */
public class RemoveMarkerPacket {
    public final int index;

    public RemoveMarkerPacket(int index) { this.index = index; }

    public void encode(FriendlyByteBuf buf) { buf.writeVarInt(index); }

    public static RemoveMarkerPacket decode(FriendlyByteBuf buf) { return new RemoveMarkerPacket(buf.readVarInt()); }

    public static void handle(RemoveMarkerPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p == null || p.getServer() == null) return;
            ExplorationData data = ExplorationData.get(p.getServer());
            PlayerExploration pe = data.player(p.getUUID());
            if (msg.index >= 0 && msg.index < pe.markers.size()) {
                pe.markers.remove(msg.index);
                data.setDirty();
                ExplorationService.sync(p);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
