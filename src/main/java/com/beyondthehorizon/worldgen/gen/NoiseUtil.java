package com.beyondthehorizon.worldgen.gen;

/** Ruido de valor determinista y barato (sin estado). */
public final class NoiseUtil {
    private NoiseUtil() {}

    private static long mix(long h) {
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= h >>> 33;
        return h;
    }

    /** Hash determinista en [0,1). */
    public static float hash01(long seed, int x, int y, int z) {
        long h = seed * 0x9E3779B97F4A7C15L;
        h = mix(h ^ (x * 0x632BE59BD9B4E019L));
        h = mix(h ^ (y * 0x85157AF5L));
        h = mix(h ^ (z * 0xC2B2AE3D27D4EB4FL));
        return (float) ((h >>> 40) & 0xFFFFFFL) / 16777216.0f;
    }

    private static float smooth(float t) { return t * t * (3.0f - 2.0f * t); }
    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    public static float value2(long seed, double x, double z) {
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        float fx = smooth((float) (x - x0)), fz = smooth((float) (z - z0));
        float a = hash01(seed, x0, 0, z0), b = hash01(seed, x0 + 1, 0, z0);
        float c = hash01(seed, x0, 0, z0 + 1), d = hash01(seed, x0 + 1, 0, z0 + 1);
        return lerp(lerp(a, b, fx), lerp(c, d, fx), fz);
    }

    public static float value3(long seed, double x, double y, double z) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y), z0 = (int) Math.floor(z);
        float fx = smooth((float) (x - x0)), fy = smooth((float) (y - y0)), fz = smooth((float) (z - z0));
        float c000 = hash01(seed, x0, y0, z0), c100 = hash01(seed, x0 + 1, y0, z0);
        float c010 = hash01(seed, x0, y0 + 1, z0), c110 = hash01(seed, x0 + 1, y0 + 1, z0);
        float c001 = hash01(seed, x0, y0, z0 + 1), c101 = hash01(seed, x0 + 1, y0, z0 + 1);
        float c011 = hash01(seed, x0, y0 + 1, z0 + 1), c111 = hash01(seed, x0 + 1, y0 + 1, z0 + 1);
        float a = lerp(lerp(c000, c100, fx), lerp(c010, c110, fx), fy);
        float b = lerp(lerp(c001, c101, fx), lerp(c011, c111, fx), fy);
        return lerp(a, b, fz);
    }

    public static float fbm2(long seed, double x, double z, int octaves) {
        float sum = 0.0f, amp = 0.5f, norm = 0.0f;
        double f = 1.0;
        for (int i = 0; i < octaves; i++) {
            sum += amp * value2(seed + i * 131L, x * f, z * f);
            norm += amp;
            amp *= 0.5f;
            f *= 2.03;
        }
        return sum / norm;
    }

    public static float fbm3(long seed, double x, double y, double z, int octaves) {
        float sum = 0.0f, amp = 0.5f, norm = 0.0f;
        double f = 1.0;
        for (int i = 0; i < octaves; i++) {
            sum += amp * value3(seed + i * 131L, x * f, y * f, z * f);
            norm += amp;
            amp *= 0.5f;
            f *= 2.03;
        }
        return sum / norm;
    }

    /** Smoothstep; admite e0 > e1 (curva invertida). */
    public static double smoothstep(double e0, double e1, double x) {
        double t = (x - e0) / (e1 - e0);
        t = t < 0.0 ? 0.0 : Math.min(t, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }
}
