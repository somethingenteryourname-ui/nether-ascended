package dev.netherascended.design;

import static dev.netherascended.design.Noise.*;

/** Building parts shared by the islands and the structures. */
public final class Arch {
    private Arch() {}

    /** A little wear, so big walls do not look like one flat colour. */
    public static B worn(int x, int y, int z, B main, B cracked, B other, int seed) {
        double p = rand(x, y, z, seed), w = n3(x / 9.0, y / 9.0, z / 9.0, seed + 1);
        if (p < 0.10 + 0.25 * Math.max(0, w)) return cracked;
        if (w > 0.28 && p > 0.55) return other;
        return main;
    }

    public static B dark(int x, int y, int z) {
        return worn(x, y, z, B.PBRICK, B.CPBRICK, B.BLACKSTONE, 301);
    }

    public static B brick(int x, int y, int z) {
        return worn(x, y, z, B.NBRICK, B.CNBRICK, B.RBRICK, 302);
    }

    /** Distance that makes an eight sided tower. */
    static double oct(double x, double z) {
        x = Math.abs(x);
        z = Math.abs(z);
        return Math.max(Math.max(x, z), (x + z) * 0.7072);
    }

    static void prism(Store s, double cx, double cz, double r, int y0, int y1, Shapes.Mat m) {
        for (int z = (int) Math.floor(cz - r); z <= cz + r; z++) for (int x = (int) Math.floor(cx - r); x <= cx + r; x++) {
            if (oct(x - cx, z - cz) > r) continue;
            for (int y = y0; y <= y1; y++) {
                B b = m.at(x, y, z);
                if (b != null) s.set(x, y, z, b);
            }
        }
    }

    /** Eight sided wall with an empty inside. */
    static void shell(Store s, double cx, double cz, double r, double thick, int y0, int y1, Shapes.Mat m) {
        for (int z = (int) Math.floor(cz - r); z <= cz + r; z++) for (int x = (int) Math.floor(cx - r); x <= cx + r; x++) {
            double d = oct(x - cx, z - cz);
            if (d > r) continue;
            for (int y = y0; y <= y1; y++) s.set(x, y, z, d > r - thick ? m.at(x, y, z) : B.AIR);
        }
    }

    /** Pointed roof with ribs on its edges; slightly curved in, so it ends in a needle. */
    static void spire(Store s, double cx, double cz, double r, int y0, int h, Shapes.Mat skin, B rib, B tip) {
        for (int y = 0; y <= h; y++) {
            double t = y / (double) h;
            double q = r * Math.pow(1 - t, 1.25) + 0.35;
            for (int z = (int) Math.floor(cz - q); z <= cz + q; z++) for (int x = (int) Math.floor(cx - q); x <= cx + q; x++) {
                double dx = x - cx, dz = z - cz, d = oct(dx, dz);
                if (d > q) continue;
                boolean hollow = d < q - 1.8 && t < 0.8;
                if (hollow) {
                    s.set(x, y0 + y, z, B.AIR);
                    continue;
                }
                double a = Math.atan2(dz, dx) / (Math.PI / 4) + 0.5;
                boolean edge = Math.abs(a - Math.rint(a)) < 0.9 / Math.max(1, q);
                boolean ring = y % 9 == 8;
                s.set(x, y0 + y, z, edge || ring ? rib : skin.at(x, y0 + y, z));
            }
        }
        int ix = (int) Math.round(cx), iz = (int) Math.round(cz);
        for (int q = 1; q <= 3; q++) s.set(ix, y0 + h + q, iz, B.NBFENCE);
        s.set(ix, y0 + h + 4, iz, tip);
    }

    /** A pointed arch is open where this is true: w is half the width, h the full height, u across, v up from the sill. */
    static boolean gothic(double u, double v, double w, double h) {
        if (v < 0 || v > h) return false;
        u = Math.abs(u);
        double spring = h - w * 1.7;
        if (v <= spring) return u <= w;
        double t = (v - spring) / (h - spring);
        return u <= w * Math.sqrt(Math.max(0, 1 - Math.pow(t, 1.6)));
    }

    /** One giant chain hanging straight down, made of real links. */
    static void chain(Store s, double x, double z, int y0, int y1, double size, Shapes.Mat m) {
        double pitch = size * 2.5;
        int k = 0;
        for (double y = y0; y < y1; y += pitch, k++) {
            link(s, x, y + pitch / 2, z, size, k % 2 == 0, y0, y1, m);
        }
    }

    private static void link(Store s, double cx, double cy, double cz, double size, boolean alongX, int y0, int y1, Shapes.Mat m) {
        double w = size, h = size * 1.75, t = Math.max(0.8, size * 0.34);
        int q = (int) Math.ceil(h + t);
        for (int dy = -q; dy <= q; dy++) for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) {
            if (Math.abs(b) > t + 0.5) continue;
            double v = Math.max(0, Math.abs(dy) - (h - w));
            double d = Math.abs(Math.sqrt(a * a + v * v) - w);
            if (d * d + b * b > t * t + 0.2) continue;
            int x = (int) Math.round(cx) + (alongX ? a : b), z = (int) Math.round(cz) + (alongX ? b : a), y = (int) Math.round(cy) + dy;
            if (y < y0 || y > y1) continue;
            s.set(x, y, z, m.at(x, y, z));
        }
    }

    /** A bowl of fire on a stand; y is the ground block it stands on. */
    static void brazier(Store s, int x, int y, int z, int h, boolean soul, B stone) {
        for (int q = 1; q <= h; q++) s.set(x, y + q, z, q == h / 2 + 1 ? B.CHISEL : stone);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            int m = Math.abs(dx) + Math.abs(dz);
            if (m <= 1) s.set(x + dx, y + h, z + dz, stone);
            if (m <= 3) s.set(x + dx, y + h + 1, z + dz, m == 3 || Math.abs(dx) == 2 || Math.abs(dz) == 2 ? stone : soul ? B.SOULSOIL : B.NETHERRACK);
            if (m <= 1) s.set(x + dx, y + h + 2, z + dz, soul ? B.SOULFIRE : B.FIRE);
        }
    }

    static B stair(boolean blackstone, int dx, int dz) {
        if (blackstone) return dx > 0 ? B.PBSTAIR_E : dx < 0 ? B.PBSTAIR_W : dz > 0 ? B.PBSTAIR_S : B.PBSTAIR_N;
        return dx > 0 ? B.NBSTAIR_E : dx < 0 ? B.NBSTAIR_W : dz > 0 ? B.NBSTAIR_S : B.NBSTAIR_N;
    }

    /**
     * A straight flight of steps. It starts on the ground block (x, y, z) and
     * climbs one block for every step in the direction (dx, dz).
     */
    static void stairs(Store s, int x, int y, int z, int dx, int dz, int half, int rise, boolean blackstone, B under) {
        for (int k = 1; k <= rise; k++) {
            for (int q = -half; q <= half; q++) {
                int px = x + dx * k + dz * q, pz = z + dz * k + dx * q;
                for (int c = 1; c <= 5; c++) s.set(px, y + k + c, pz, B.AIR);
                s.set(px, y + k, pz, Math.abs(q) == half ? under : stair(blackstone, dx, dz));
                for (int c = y + k - 1; c >= y - 1; c--) s.set(px, c, pz, under);
                if (Math.abs(q) == half) s.set(px, y + k + 1, pz, under);
            }
        }
    }

    /** A hanging lamp on a chain. */
    static void lamp(Store s, int x, int yTop, int z, int len, B lantern) {
        for (int q = 0; q < len; q++) s.set(x, yTop - q, z, B.CHAIN);
        s.set(x, yTop - len, z, lantern);
    }
}
