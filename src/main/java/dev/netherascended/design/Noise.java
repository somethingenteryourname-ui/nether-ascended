package dev.netherascended.design;

/** Small fixed-seed gradient noise, so every shape can be drawn again from its position alone. */
public final class Noise {
    private Noise() {}

    public static int hash(int x, int y, int z, int seed) {
        int h = seed * 0x27d4eb2d ^ x * 0x1b873593 ^ y * 0xcc9e2d51 ^ z * 0x85ebca6b;
        h ^= h >>> 15;
        h *= 0x2c1b3c6d;
        h ^= h >>> 12;
        h *= 0x297a2d39;
        h ^= h >>> 15;
        return h;
    }

    /** 0..1 */
    public static double rand(int x, int y, int z, int seed) {
        return (hash(x, y, z, seed) & 0xffffff) / (double) 0x1000000;
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static double grad(int h, double x, double y, double z) {
        int g = h & 15;
        double u = g < 8 ? x : y;
        double v = g < 4 ? y : g == 12 || g == 14 ? x : z;
        return ((g & 1) == 0 ? u : -u) + ((g & 2) == 0 ? v : -v);
    }

    /** about -1..1 */
    public static double n3(double x, double y, double z, int seed) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        double fx = x - ix, fy = y - iy, fz = z - iz;
        double u = fade(fx), v = fade(fy), w = fade(fz);
        double a = lerp(u, grad(hash(ix, iy, iz, seed), fx, fy, fz), grad(hash(ix + 1, iy, iz, seed), fx - 1, fy, fz));
        double b = lerp(u, grad(hash(ix, iy + 1, iz, seed), fx, fy - 1, fz), grad(hash(ix + 1, iy + 1, iz, seed), fx - 1, fy - 1, fz));
        double c = lerp(u, grad(hash(ix, iy, iz + 1, seed), fx, fy, fz - 1), grad(hash(ix + 1, iy, iz + 1, seed), fx - 1, fy, fz - 1));
        double d = lerp(u, grad(hash(ix, iy + 1, iz + 1, seed), fx, fy - 1, fz - 1), grad(hash(ix + 1, iy + 1, iz + 1, seed), fx - 1, fy - 1, fz - 1));
        return lerp(w, lerp(v, a, b), lerp(v, c, d));
    }

    public static double n2(double x, double z, int seed) {
        return n3(x, 0.37, z, seed);
    }

    public static double fbm2(double x, double z, int seed, int octaves) {
        double s = 0, a = 1, t = 0;
        for (int i = 0; i < octaves; i++) {
            s += a * n2(x, z, seed + i * 17);
            t += a;
            a *= 0.5;
            x *= 2.03;
            z *= 2.03;
        }
        return s / t;
    }

    /** 0..1 with sharp crests at 1 */
    public static double ridged(double x, double z, int seed, int octaves) {
        double s = 0, a = 1, t = 0;
        for (int i = 0; i < octaves; i++) {
            double r = 1 - Math.abs(n2(x, z, seed + i * 31)) * 1.6;
            r = Math.max(0, r);
            s += a * r * r;
            t += a;
            a *= 0.5;
            x *= 2.1;
            z *= 2.1;
        }
        return s / t;
    }

    public static double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }

    public static double smooth(double e0, double e1, double x) {
        double t = Math.max(0, Math.min(1, (x - e0) / (e1 - e0)));
        return t * t * (3 - 2 * t);
    }
}
