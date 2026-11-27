package com.beyondthehorizon.client;

import com.beyondthehorizon.network.PacketHandler;
import com.beyondthehorizon.network.RequestSyncPacket;
import net.minecraft.client.Minecraft;

/** Solo se carga en el cliente. */
public final class ClientHooks {
    private ClientHooks() {}

    public static void openAtlas() {
        Minecraft.getInstance().setScreen(new ExplorerAtlasScreen());
        PacketHandler.sendToServer(new RequestSyncPacket());
    }
}
