package com.beyondthehorizon.network;

import com.beyondthehorizon.data.ExplorationData;
import com.beyondthehorizon.data.Marker;
import com.beyondthehorizon.data.PlayerExploration;
import com.beyondthehorizon.journal.ExplorationService;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: anade un marcador personal en la posicion actual. */
public class AddMarkerPacket {
    public final String name;

    public AddMarkerPacket(String name) { this.name = name; }

    public void encode(FriendlyByteBuf buf) { buf.writeUtf(name, 32); }

    public static AddMarkerPacket decode(FriendlyByteBuf buf) { return new AddMarkerPacket(buf.readUtf(32)); }

    public static void handle(AddMarkerPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p == null || p.getServer() == null) return;
            ExplorationData data = ExplorationData.get(p.getServer());
            PlayerExploration pe = data.player(p.getUUID());
            if (pe.markers.size() >= PlayerExploration.MAX_MARKERS) return;
            String name = msg.name.trim();
            if (name.isEmpty()) name = "#" + (pe.markers.size() + 1);
            BlockPos pos = p.blockPosition();
            pe.markers.add(new Marker(name, pos.getX(), pos.getY(), pos.getZ()));
            data.setDirty();
            ExplorationService.sync(p);
        });
        ctx.get().setPacketHandled(true);
    }
}
