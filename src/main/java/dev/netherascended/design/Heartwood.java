package dev.netherascended.design;

import static dev.netherascended.design.Noise.*;
import static dev.netherascended.design.Shapes.*;

/** A tree the size of a mountain: a crimson and a warped trunk twisted round each other, with a village in the branches. */
final class Heartwood {
    private Heartwood() {}

    private static final int G = Isle.GROUND;
    private static final int TOP = G + 96;

    static void build(Store s) {
        Isle isle = Isle.make(s, 132, 3100, (x, z, r, n) -> {
            double h = 7 * smooth(70, 12, r) + 5 * fbm2(x / 28.0, z / 28.0, 3101, 3) * smooth(20, 50, r);
            return h + smooth(70, 100, r) * 16 * ridged(x / 48.0, z / 48.0, 3102, 2) * (1 - 0.6 * n);
        }, (x, z, d, r, n) -> {
            double side = x + 22 * fbm2(x / 30.0, z / 30.0, 3103, 2);
            if (d > 0) return null;
            if (Math.abs(side) < 1.2 && r > 20) return B.SHROOM;
            double p = rand(x, 0, z, 3104);
            return side > 0 ? p < 0.93 ? B.WNYL : B.WWART : p < 0.93 ? B.CNYL : B.WART;
        }, B.NETHERRACK, B.CSTEM, B.WSTEM, B.WART, B.SHROOM);

        roots(s, isle);
        trunk(s);
        crown(s);
        fungi(s, isle);
        stairway(s);
        village(s);
        hollow(s, isle);
        undergrowth(s, isle);
        isle.underLights(60, 3190, B.LANTERN);
    }

    private static B red(int x, int y, int z) {
        double g = Math.abs(n3(x / 5.0, y / 24.0, z / 5.0, 3110));
        return g < 0.05 ? B.SHROOM : g < 0.12 ? B.CSTRIP : B.CSTEM;
    }

    private static B blue(int x, int y, int z) {
        double g = Math.abs(n3(x / 5.0, y / 24.0, z / 5.0, 3111));
        return g < 0.05 ? B.SHROOM : g < 0.12 ? B.WSTRIP : B.WSTEM;
    }

    private static double[] strand(double t, int k) {
        double a = t * 5.2 + k * Math.PI;
        double r = 11.5 - 4 * Math.sin(t * Math.PI) + 10 * smooth(0.75, 1, t);
        return new double[]{r * Math.cos(a), G + 2 + t * (TOP - G - 2), r * Math.sin(a), 13.5 - 5.5 * t + 6 * smooth(0.18, 0, t)};
    }

    private static void trunk(Store s) {
        for (int k = 0; k < 2; k++) {
            double[] last = null;
            for (double t = 0; t <= 1; t += 0.008) {
                double[] p = strand(t, k);
                if (last != null) limb(s, last[0], last[1], last[2], last[3], p[0], p[1], p[2], p[3], k == 0 ? Heartwood::red : Heartwood::blue);
                last = p;
            }
        }
    }

    private static void roots(Store s, Isle isle) {
        for (int k = 0; k < 16; k++) {
            double a = k * Math.PI / 8 + 0.25 * (rand(k, 1, 0, 3120) - 0.5);
            double len = 74 + 56 * rand(k, 2, 0, 3120);
            boolean warm = Math.cos(a) < 0;
            double[][] p = new double[7][];
            for (int i = 0; i < 7; i++) {
                double t = i / 6.0, r = 10 + len * t, b = a + 0.5 * Math.sin(t * 5 + k) * t;
                double x = r * Math.cos(b), z = r * Math.sin(b);
                int top = isle.top((int) x, (int) z);
                boolean off = top < 0;
                double y = off ? p[i - 1][1] - 26 : top + 1.5 + 9 * (1 - t) * (1 - t) + (i % 2 == 0 ? 0 : 3.5) * (1 - t);
                if (off) {
                    double q = 0.35;
                    x = p[i - 1][0] + (x - p[i - 1][0]) * q;
                    z = p[i - 1][2] + (z - p[i - 1][2]) * q;
                }
                p[i] = new double[]{x, Math.max(38, y), z, Math.max(0.9, 7.2 * (1 - t) + 0.8)};
            }
            tube(s, curve(p), warm ? Heartwood::red : Heartwood::blue);
        }
    }

    private static void leaf(Store s, double x, double y, double z, double r, boolean warm, int seed) {
        int q = (int) Math.ceil(r * 1.25);
        for (int dx = -q; dx <= q; dx++) for (int dz = -q; dz <= q; dz++) for (int dy = -q; dy <= q; dy++) {
            int ix = (int) Math.round(x) + dx, iy = (int) Math.round(y) + dy, iz = (int) Math.round(z) + dz;
            if (iy > 243) continue;
            double d = Math.sqrt(dx * dx + dz * dz + (dy > 0 ? 4.5 : 7) * dy * dy) / (r * (1 + 0.4 * n3(ix / 5.0, iy / 5.0, iz / 5.0, seed)));
            if (d > 1) continue;
            double p = rand(ix, iy, iz, 3130);
            if (d < 0.6 && p > 0.12) continue;                     // light and hollow inside
            s.set(ix, iy, iz, p < 0.035 ? B.SHROOM : warm ? B.WART : B.WWART);
        }
        // curtains hanging from the rim
        int hang = (int) (r * 2.2);
        for (int k = 0; k < hang; k++) {
            double a = rand(k, 1, seed, 3131) * 6.283, d = r * (0.35 + 0.6 * rand(k, 2, seed, 3131));
            int ix = (int) Math.round(x + d * Math.cos(a)), iz = (int) Math.round(z + d * Math.sin(a));
            int iy = -1;
            for (int y0 = (int) (y - r); y0 < y + r; y0++) if (s.solid(ix, y0, iz)) {
                iy = y0;
                break;
            }
            if (iy < 0) continue;
            int len = 3 + (int) (r * 0.9 * rand(k, 3, seed, 3131));
            for (int c = 1; c <= len; c++) {
                if (s.solid(ix, iy - c, iz)) break;
                boolean end = c == len;
                if (warm) s.set(ix, iy - c, iz, end ? k % 3 == 0 ? B.SHROOM : B.WEEPTIP : k % 3 == 0 ? B.WART : B.WEEP);
                else s.set(ix, iy - c, iz, end && k % 3 == 0 ? B.SHROOM : k % 3 == 0 ? B.WWART : B.CHAIN);
                if (end && !warm && k % 3 != 0) s.set(ix, iy - c, iz, B.SLANTERN);
            }
        }
    }

    private static void crown(Store s) {
        for (int k = 0; k < 14; k++) {
            boolean warm = k % 2 == 0;
            double a = k * Math.PI / 7 + 0.2 * rand(k, 1, 0, 3140), len = 48 + 40 * rand(k, 2, 0, 3140) + (k % 3 == 0 ? 12 : 0);
            double y0 = TOP - 26 + 22 * rand(k, 3, 0, 3140), y1 = TOP + 6 + 26 * rand(k, 4, 0, 3140);
            double[] base = strand((y0 - G - 2) / (TOP - G - 2), warm ? 0 : 1);
            double bend = 0.5 * (rand(k, 5, 0, 3140) - 0.5);
            double[][] p = {{base[0], y0, base[2], 7}, {0.45 * len * Math.cos(a), y0 + (y1 - y0) * 0.25, 0.45 * len * Math.sin(a), 5.2}, {0.75 * len * Math.cos(a + bend * 0.6), y0 + (y1 - y0) * 0.7, 0.75 * len * Math.sin(a + bend * 0.6), 3.6}, {len * Math.cos(a + bend), y1, len * Math.sin(a + bend), 1.6}};
            tube(s, curve(p), warm ? Heartwood::red : Heartwood::blue);
            leaf(s, p[3][0], y1 + 3, p[3][2], 23 + 7 * rand(k, 6, 0, 3140), warm, 3200 + k);
            for (int q = 0; q < 3; q++) {
                double b = a + bend + (q - 1) * 0.9, l = 20 + 9 * rand(k, q, 7, 3140);
                double bx = p[2][0], bz = p[2][2], ex = bx + l * Math.cos(b), ez = bz + l * Math.sin(b), ey = p[2][1] + 8 + 11 * rand(k, q, 8, 3140);
                limb(s, bx, p[2][1], bz, 2.8, ex, ey, ez, 1.1, warm ? Heartwood::red : Heartwood::blue);
                leaf(s, ex, ey + 2, ez, 14 + 6 * rand(k, q, 9, 3140), warm, 3300 + k * 4 + q);
            }
        }
        leaf(s, -13, TOP + 30, 4, 29, true, 3400);
        leaf(s, 15, TOP + 33, -5, 27, false, 3401);
    }

    /** Giant mushrooms of the forest floor. */
    private static void fungi(Store s, Isle isle) {
        for (int k = 0; k < 44; k++) {
            double a = rand(k, 1, 0, 3150) * 6.283, r = 44 + 78 * Math.sqrt(rand(k, 2, 0, 3150));
            int x = (int) (r * Math.cos(a)), z = (int) (r * Math.sin(a)), t = isle.top(x, z);
            if (t < 0 || isle.n(x, z) > 0.94) continue;
            boolean warm = s.get(x, t, z) == B.CNYL || x < 0;
            double h = 12 + 22 * rand(k, 3, 0, 3150), w = h * 0.36, lean = 4 * (rand(k, 4, 0, 3150) - 0.5);
            limb(s, x, t - 1, z, 1.9, x + lean, t + h, z, 1.4, warm ? Heartwood::red : Heartwood::blue);
            for (int dy = (int) (-h * 0.30); dy <= h * 0.26; dy++) for (int dx = (int) -w - 1; dx <= w + 1; dx++) for (int dz = (int) -w - 1; dz <= w + 1; dz++) {
                double q = Math.hypot(dx, dz), f = dy > 0 ? Math.sqrt(Math.max(0, 1 - Math.pow(dy / (h * 0.27), 2))) : 1 + 0.05 * dy;
                if (q > w * f || q < w * f - 1.7 && dy < h * 0.17) continue;
                if (dy < 0 && rand(x + dx, 0, z + dz, 3151) < -dy / (h * 0.30)) continue;
                double p = rand(x + dx, dy, z + dz, 3152);
                s.set((int) Math.round(x + lean) + dx, (int) (t + h) + dy, z + dz, p < 0.07 ? B.SHROOM : warm ? B.WART : B.WWART);
            }
        }
    }

    private static double[] path(double t) {
        double a = -1.2 + t * 17.5;
        double r = 27 - 5 * Math.sin(t * Math.PI) + 3 * smooth(0.8, 1, t);
        return new double[]{r * Math.cos(a), G + 8 + t * 84, r * Math.sin(a)};
    }

    /** A plank path winding up around the trunk, with rails and lamps. */
    private static void stairway(Store s) {
        int n = 2600, lamp = 0;
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            double[] p = path(t);
            double l = Math.hypot(p[0], p[2]), ux = p[0] / l, uz = p[2] / l;
            int y = (int) Math.floor(p[1]);
            for (double q = -2.6; q <= 2.6; q += 0.5) {
                int x = (int) Math.round(p[0] + ux * q), z = (int) Math.round(p[2] + uz * q);
                for (int c = 1; c <= 4; c++) if (s.get(x, y + c, z) != B.CPLANK && s.get(x, y + c, z) != B.WPLANK) s.set(x, y + c, z, B.AIR);
                s.set(x, y, z, Math.abs(q) > 2.2 ? B.CSTEM : Math.floorMod(i / 40, 2) == 0 ? B.CPLANK : B.WPLANK);
            }
            if (i % 60 == 0) {
                int x = (int) Math.round(p[0] + ux * 3.4), z = (int) Math.round(p[2] + uz * 3.4);
                s.set(x, y, z, B.CSTEM);
                s.set(x, y + 1, z, B.NBFENCE);
                s.set(x, y + 2, z, B.LANTERN_S);
                // a brace to the trunk
                limb(s, p[0] + ux * 2, y - 1, p[2] + uz * 2, 0.6, ux * 13, y - 10, uz * 13, 0.8, (a, b, c) -> b < y ? B.CSTRIP : null);
            }
        }
    }

    private static void village(Store s) {
        double[] at = {0.17, 0.36, 0.55, 0.74, 0.97};
        for (int k = 0; k < at.length; k++) {
            double[] p = path(at[k]);
            double l = Math.hypot(p[0], p[2]);
            hut(s, (int) Math.round(p[0] / l * (l + 13)), (int) Math.floor(p[1]), (int) Math.round(p[2] / l * (l + 13)), k, -p[0] / l, -p[2] / l);
        }
    }

    /** A round house on a disc, held by a thick branch; (ix, iz) points to the trunk. */
    private static void hut(Store s, int x, int y, int z, int k, double ix, double iz) {
        boolean warm = k % 2 == 0;
        B plank = warm ? B.CPLANK : B.WPLANK, stem = warm ? B.CSTEM : B.WSTEM, roof = warm ? B.WART : B.WWART;
        limb(s, x, y - 4, z, 3, x + ix * 32, y - 20, z + iz * 32, 5, warm ? Heartwood::red : Heartwood::blue);
        for (int dx = -12; dx <= 12; dx++) for (int dz = -12; dz <= 12; dz++) {
            double r = Math.hypot(dx, dz);
            if (r > 11.4) continue;
            for (int c = 1; c <= 12; c++) s.set(x + dx, y + c, z + dz, B.AIR);
            s.set(x + dx, y, z + dz, r > 10.4 ? stem : plank);
            if (r < 9) s.set(x + dx, y - 1, z + dz, stem);
            if (r < 6) s.set(x + dx, y - 2, z + dz, stem);
            double in = dx * ix + dz * iz, across = Math.abs(dx * -iz + dz * ix);
            if (r > 10.4 && !(in > 6 && across < 4)) s.set(x + dx, y + 1, z + dz, B.NBFENCE);
            if (r <= 7.4 && r > 6.3) for (int c = 1; c <= 6; c++) {
                boolean door = in > 0 && across < 1.6 && c < 4;
                boolean window = in < 2 && c >= 3 && c <= 4 && Math.floorMod((int) Math.round(Math.atan2(dz, dx) * 6), 5) < 2;
                s.set(x + dx, y + c, z + dz, door ? B.AIR : window ? B.OGLASS : c == 6 ? stem : plank);
            }
        }
        for (int h = 0; h <= 11; h++) {
            double q = 9.4 * Math.pow(1 - h / 11.5, 0.8);
            for (int dx = -10; dx <= 10; dx++) for (int dz = -10; dz <= 10; dz++) {
                double r = Math.hypot(dx, dz);
                if (r <= q && r > q - 1.8) s.set(x + dx, y + 7 + h, z + dz, rand(x + dx, h, z + dz, 3160) < 0.05 ? B.SHROOM : roof);
            }
        }
        Arch.lamp(s, x, y + 14, z, 6, B.LANTERN);
        s.set(x - (int) Math.round(ix * 5), y + 1, z - (int) Math.round(iz * 5), Math.abs(ix) > Math.abs(iz) ? ix > 0 ? B.CHEST_E : B.CHEST_W : iz > 0 ? B.CHEST_S : B.CHEST_N);
        for (int q = 0; q < 6; q++) {
            double a = q * Math.PI / 3 + 0.4;
            int lx = (int) Math.round(x + 10 * Math.cos(a)), lz = (int) Math.round(z + 10 * Math.sin(a));
            Arch.lamp(s, lx, y - 1, lz, 3 + q % 3, warm ? B.LANTERN : B.SLANTERN);
        }
    }

    /** A glowing cave between the roots with the heart of the tree in it. */
    private static void hollow(Store s, Isle isle) {
        int f = G - 16;
        ellipsoid(s, 0, f + 8, 0, 25, 14, 25, (x, y, z) -> y < f ? null : B.AIR);
        for (int x = -27; x <= 27; x++) for (int z = -27; z <= 27; z++) {
            double r = Math.hypot(x, z);
            if (r < 25) s.set(x, f - 1, z, r < 9 ? B.LAVA : x > 0 ? B.WNYL : B.CNYL);
            if (r < 25) s.set(x, f - 2, z, B.NETHERRACK);
        }
        ellipsoid(s, 0, f + 10, 0, 6, 7.5, 6, (x, y, z) -> rand(x, y, z, 3170) < 0.5 ? B.SHROOM : x > 0 ? B.WSTRIP : B.CSTRIP);
        for (int k = 0; k < 9; k++) {
            double a = k * Math.PI * 2 / 9;
            tube(s, curve(new double[][]{{4 * Math.cos(a), f + 11, 4 * Math.sin(a), 1.6}, {13 * Math.cos(a + 0.3), f + 15, 13 * Math.sin(a + 0.3), 1.4}, {23 * Math.cos(a + 0.5), f + (k % 2 == 0 ? 19 : 1), 23 * Math.sin(a + 0.5), 2.4}}), k % 2 == 0 ? Heartwood::red : Heartwood::blue);
        }
        s.set(14, f, 14, B.CHEST_N);
        s.set(-14, f, -14, B.CHEST_S);
        s.set(-15, f - 1, 13, B.DEBRIS);
        // the way in: a sloping tunnel from the south
        for (int k = 0; k <= 34; k++) {
            int z = 20 + k, y = f + Math.max(0, k - 5) * 18 / 27;
            for (int x = -3; x <= 3; x++) for (int c = 0; c <= 5; c++) if (Math.abs(x) + Math.max(0, c - 2) <= 4) s.set(x, y + c, z, B.AIR);
            for (int x = -3; x <= 3; x++) if (y - 1 <= G + 9) s.set(x, y - 1, z, k % 4 == 0 && x == 0 ? B.SHROOM : (x & 1) == 0 ? B.CPLANK : B.WPLANK);
        }
    }

    private static void undergrowth(Store s, Isle isle) {
        for (int x = -140; x < 140; x++) for (int z = -140; z < 140; z++) {
            int t = isle.top(x, z);
            if (t < 0) continue;
            B g = s.get(x, t, z);
            if (g != B.CNYL && g != B.WNYL || s.get(x, t + 1, z) != B.NONE) continue;
            if (rand(x, 0, z, 3180) < 0.13) s.set(x, t + 1, z, g == B.CNYL ? B.CROOTS : B.WROOTS);
        }
    }
}
