package com.beyondthehorizon.network;

import com.beyondthehorizon.data.Discovery;
import com.beyondthehorizon.data.ExplorationData;
import com.beyondthehorizon.data.PlayerExploration;
import com.beyondthehorizon.journal.ExplorationService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: marcar/desmarcar un descubrimiento. */
public class TogglePinPacket {
    public final long id;

    public TogglePinPacket(long id) { this.id = id; }

    public void encode(FriendlyByteBuf buf) { buf.writeLong(id); }

    public static TogglePinPacket decode(FriendlyByteBuf buf) { return new TogglePinPacket(buf.readLong()); }

    public static void handle(TogglePinPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p == null || p.getServer() == null) return;
            ExplorationData data = ExplorationData.get(p.getServer());
            PlayerExploration pe = data.player(p.getUUID());
            Discovery d = pe.discoveries.get(msg.id);
            if (d != null) {
                d.pinned = !d.pinned;
                data.setDirty();
                ExplorationService.sync(p);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
