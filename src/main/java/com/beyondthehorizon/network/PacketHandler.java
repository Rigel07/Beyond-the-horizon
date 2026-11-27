package com.beyondthehorizon.network;

import com.beyondthehorizon.BeyondTheHorizon;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class PacketHandler {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(BeyondTheHorizon.MOD_ID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private PacketHandler() {}

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, SyncJournalPacket.class, SyncJournalPacket::encode, SyncJournalPacket::decode, SyncJournalPacket::handle);
        CHANNEL.registerMessage(id++, ZoneStatePacket.class, ZoneStatePacket::encode, ZoneStatePacket::decode, ZoneStatePacket::handle);
        CHANNEL.registerMessage(id++, RequestSyncPacket.class, RequestSyncPacket::encode, RequestSyncPacket::decode, RequestSyncPacket::handle);
        CHANNEL.registerMessage(id++, TogglePinPacket.class, TogglePinPacket::encode, TogglePinPacket::decode, TogglePinPacket::handle);
        CHANNEL.registerMessage(id++, AddMarkerPacket.class, AddMarkerPacket::encode, AddMarkerPacket::decode, AddMarkerPacket::handle);
        CHANNEL.registerMessage(id++, RemoveMarkerPacket.class, RemoveMarkerPacket::encode, RemoveMarkerPacket::decode, RemoveMarkerPacket::handle);
    }

    public static void sendTo(ServerPlayer player, Object msg) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    public static void sendToServer(Object msg) {
        CHANNEL.sendToServer(msg);
    }
}
