package com.beyondthehorizon.client;

import com.beyondthehorizon.data.Discovery;
import com.beyondthehorizon.data.Marker;
import com.beyondthehorizon.network.SyncJournalPacket;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

/** Copia local del diario recibida del servidor. */
public final class ClientJournalData {
    private ClientJournalData() {}

    public static List<Discovery> discoveries = new ArrayList<>();
    public static List<Marker> markers = new ArrayList<>();
    public static long distanceCm;
    public static int spawnX, spawnZ;

    public static void apply(SyncJournalPacket msg) {
        discoveries = new ArrayList<>(msg.discoveries);
        markers = new ArrayList<>(msg.markers);
        distanceCm = msg.distanceCm;
        spawnX = msg.spawnX;
        spawnZ = msg.spawnZ;
        if (Minecraft.getInstance().screen instanceof ExplorerAtlasScreen s) s.refresh();
    }
}
