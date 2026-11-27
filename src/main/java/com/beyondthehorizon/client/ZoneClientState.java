package com.beyondthehorizon.client;

/** Estado ambiental actual del jugador en el cliente. */
public final class ZoneClientState {
    private ZoneClientState() {}

    public static int type = -1, tier, variant;
    public static float intensity;

    public static void set(int t, int ti, int v) {
        type = t;
        tier = ti;
        variant = v;
    }
}
