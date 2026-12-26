package dev.netherascended.design;

import static dev.netherascended.design.Noise.*;

/** The rock of one mega island: a broad top, ragged cliffs and a long root of hanging spikes over the lava. */
public final class Isle {
    /** Highest ground block of the flat middle. */
    public static final int GROUND = 96;
    static final int N = 152;

    interface Height {
        double at(int x, int z, double r, double n);
    }

    interface Cover {
        /** depth 0 is the top block; n is 0 in the middle and 1 on the coast */
        B at(int x, int z, int depth, double r, double n);
    }

    final int[] top = new int[4 * N * N];
    final int[] bottom = new int[4 * N * N];
    final double[] n = new double[4 * N * N];
    final Store s;

    Isle(Store s) {
        this.s = s;
    }

    private static int i(int x, int z) {
        return (z + N) * 2 * N + x + N;
    }

    /** Highest ground block here, or -1 outside. */
    int top(int x, int z) {
        return x < -N || z < -N || x >= N || z >= N ? -1 : top[i(x, z)];
    }

    int bottom(int x, int z) {
        return x < -N || z < -N || x >= N || z >= N ? -1 : bottom[i(x, z)];
    }

    /** Where between the middle (0) and the coast (1); above 1 outside. */
    double n(int x, int z) {
        return x < -N || z < -N || x >= N || z >= N ? 9 : n[i(x, z)];
    }

    static Isle make(Store s, double radius, int seed, Height h, Cover cover, B rock, B band, B band2, B tip, B glow) {
        Isle o = new Isle(s);
        for (int z = -N; z < N; z++) for (int x = -N; x < N; x++) {
            double r = Math.hypot(x, z);
            double cx = x / (r + 1e-6), cz = z / (r + 1e-6);
            double e = radius * (1 + 0.16 * fbm2(cx * 1.5 + 5, cz * 1.5, seed, 2) + 0.07 * fbm2(cx * 5, cz * 5, seed + 1, 2)) + 6 * fbm2(x / 15.0, z / 15.0, seed + 2, 2);
            e = Math.min(e, N - 3);
            double n = r / e;
            int k = i(x, z);
            o.n[k] = n;
            o.top[k] = -1;
            o.bottom[k] = -1;
            if (n >= 1) continue;
            double t = GROUND + h.at(x, z, r, n) - 5 * smooth(0.90, 1.0, n);
            double body = Math.pow(1 - n * n, 0.62);
            double depth = 9 + 34 * body + 6 * fbm2(x / 19.0, z / 19.0, seed + 3, 3)
                    + 26 * Caverns.cone(x, z, 23, seed + 4) * (0.35 + 0.65 * body) + 10 * Caverns.cone(x, z, 10, seed + 5);
            int b = (int) Math.max(35, Math.ceil(GROUND + 1 - depth));
            o.top[k] = (int) Math.floor(t);
            o.bottom[k] = Math.min(b, o.top[k]);
        }
        for (int z = -N; z < N; z++) for (int x = -N; x < N; x++) {
            int k = i(x, z);
            int t = o.top[k];
            if (t < 0) continue;
            double r = Math.hypot(x, z), n = o.n[k];
            int low = 255;
            for (int[] q : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) low = Math.min(low, o.top(x + q[0], z + q[1]));
            for (int y = o.bottom[k]; y <= t; y++) {
                int d = t - y;
                B b = d <= 3 ? cover.at(x, z, d, r, n) : null;
                if (b == null) {
                    double wave = y + 5 * n3(x / 27.0, y / 40.0, z / 27.0, seed + 6) + 1.5 * rand(x, y, z, seed + 7);
                    int m = Math.floorMod((int) Math.floor(wave), 19);
                    b = m < 3 ? band : m == 9 || m == 10 ? band2 : m == 14 ? band : rock;
                    int up = y - o.bottom[k];
                    if (up < 3 + 4 * rand(x, 0, z, seed + 8) && y < GROUND - 14) b = tip;
                    double crack = Math.abs(n3(x / 21.0, y / 27.0, z / 21.0, seed + 9));
                    if (crack < 0.022 + 0.02 * n2(x / 9.0, z / 9.0, seed + 10)) b = glow;
                    else if (crack < 0.05 && rand(x, y, z, seed + 11) < 0.5) b = B.OBSIDIAN;
                }
                s.set(x, y, z, b);
            }
        }
        return o;
    }

    /** Clears trees, rocks and slopes for a building and gives it a solid level floor. */
    void level(int x0, int z0, int x1, int z1, int y, B floor) {
        for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) {
            int t = top(x, z);
            if (t < 0) continue;
            for (int q = Math.min(t, y); q <= y; q++) s.set(x, q, z, floor);
            for (int q = y + 1; q <= t; q++) s.set(x, q, z, B.NONE);
            top[i(x, z)] = y;
        }
    }

    void setTop(int x, int z, int y) {
        if (x >= -N && z >= -N && x < N && z < N) top[i(x, z)] = y;
    }

    /**
     * A river of lava from the first point to the last, in a stone bed. Where it
     * leaves the island it falls into the ocean below.
     */
    void river(double[][] path, double width, B bank) {
        java.util.List<double[]> c = Shapes.curve(path);
        double level = GROUND + 40;
        java.util.Map<Long, Integer> bed = new java.util.LinkedHashMap<>();
        for (double[] p : c) {
            int px = (int) Math.round(p[0]), pz = (int) Math.round(p[2]);
            int here = top(px, pz);
            if (here > 0) {
                int lo = here;
                int q = (int) Math.ceil(width) + 1;
                for (int dx = -q; dx <= q; dx++) for (int dz = -q; dz <= q; dz++) if (dx * dx + dz * dz <= q * q) {
                    int t = top(px + dx, pz + dz);
                    if (t > 0) lo = Math.min(lo, t);
                }
                level = Math.min(level, lo - 1);
            }
            int q = (int) Math.ceil(width) + 2;
            for (int dx = -q; dx <= q; dx++) for (int dz = -q; dz <= q; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > width + 1.8) continue;
                long key = ((long) (px + dx) << 32) ^ (pz + dz & 0xffffffffL);
                int v = (int) level * 4 + (d <= width ? 1 : 0);
                Integer old = bed.get(key);
                if (old == null || (v & 1) > (old & 1) || (v & 1) == (old & 1) && v < old) bed.put(key, v);
            }
        }
        for (var e : bed.entrySet()) {
            int x = (int) (e.getKey() >> 32), z = (int) (long) e.getKey();
            int y = e.getValue() >> 2;
            boolean wet = (e.getValue() & 1) == 1;
            int t = top(x, z);
            if (t < 0) {
                if (!wet) continue;
                boolean lip = false;
                for (int[] q : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    Integer o = bed.get(((long) (x + q[0]) << 32) ^ (z + q[1] & 0xffffffffL));
                    if (o != null && (o & 1) == 1 && top(x + q[0], z + q[1]) > 0) lip = true;
                }
                if (!lip) continue;
                for (int q = y; q >= Caverns.SEA; q--) s.set(x, q, z, B.LAVAFALL);
                continue;
            }
            for (int q = y + 1; q <= t; q++) s.set(x, q, z, B.AIR);
            if (wet) {
                s.set(x, y, z, B.LAVA);
                s.set(x, y - 1, z, B.MAGMA);
                s.set(x, y - 2, z, bank);
                setTop(x, z, y);
            } else {
                s.set(x, y, z, bank);
                s.set(x, y - 1, z, bank);
                if (t >= y + 1) s.set(x, y + 1, z, B.AIR);
                setTop(x, z, y);
            }
        }
    }

    /** Hanging chains with lights under the island. */
    void underLights(int count, int seed, B lantern) {
        for (int k = 0; k < count; k++) {
            int x = (int) ((rand(k, 1, 0, seed) - 0.5) * 1.7 * N), z = (int) ((rand(k, 2, 0, seed) - 0.5) * 1.7 * N);
            int b = bottom(x, z);
            if (b < 46) continue;
            int len = Math.min(b - 38, 3 + (int) (12 * rand(k, 3, 0, seed)));
            for (int q = 1; q <= len; q++) s.set(x, b - q, z, B.CHAIN);
            s.set(x, b - len - 1, z, lantern);
        }
    }
}
