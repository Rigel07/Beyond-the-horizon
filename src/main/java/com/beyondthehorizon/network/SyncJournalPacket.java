package com.beyondthehorizon.network;

import com.beyondthehorizon.client.ClientJournalData;
import com.beyondthehorizon.data.Discovery;
import com.beyondthehorizon.data.Marker;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Servidor -> cliente: contenido completo del diario. */
public class SyncJournalPacket {
    public final List<Discovery> discoveries;
    public final List<Marker> markers;
    public final long distanceCm;
    public final int spawnX, spawnZ;

    public SyncJournalPacket(List<Discovery> discoveries, List<Marker> markers, long distanceCm, int spawnX, int spawnZ) {
        this.discoveries = discoveries;
        this.markers = markers;
        this.distanceCm = distanceCm;
        this.spawnX = spawnX;
        this.spawnZ = spawnZ;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(discoveries.size());
        for (Discovery d : discoveries) d.write(buf);
        buf.writeVarInt(markers.size());
        for (Marker m : markers) m.write(buf);
        buf.writeLong(distanceCm);
        buf.writeInt(spawnX);
        buf.writeInt(spawnZ);
    }

    public static SyncJournalPacket decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<Discovery> ds = new ArrayList<>();
        for (int i = 0; i < n; i++) ds.add(Discovery.read(buf));
        int k = buf.readVarInt();
        List<Marker> ms = new ArrayList<>();
        for (int i = 0; i < k; i++) ms.add(Marker.read(buf));
        return new SyncJournalPacket(ds, ms, buf.readLong(), buf.readInt(), buf.readInt());
    }

    public static void handle(SyncJournalPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientJournalData.apply(msg)));
        ctx.get().setPacketHandled(true);
    }
}
