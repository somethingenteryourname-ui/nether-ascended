package dev.netherascended.design;

import static dev.netherascended.design.Noise.*;
import static dev.netherascended.design.Shapes.*;

/** A gothic cathedral of black stone, lit from inside by blue soul fire. The front faces south. */
final class Cathedral {
    private Cathedral() {}

    private static final int G = Isle.GROUND;
    private static final int FRONT = 58, BACK = -74, CROSS = -26;

    static void build(Store s) {
        Isle isle = Isle.make(s, 124, 2100, (x, z, r, n) -> {
            double box = Math.max(Math.abs(x) - 58, Math.max(z - 78, -z - 96));
            double k = smooth(0, 22, box);
            return k * (3 + 22 * ridged(x / 44.0, z / 44.0, 2101, 3) * (1 - 0.5 * n)) + 1.4 * k * fbm2(x / 9.0, z / 9.0, 2102, 2);
        }, (x, z, d, r, n) -> {
            double c = Math.abs(fbm2(x / 34.0, z / 34.0, 2103, 2));
            if (c < 0.012 && d < 2 && r > 40) return d == 0 ? B.CGLASS : B.SEA;
            if (d > 1) return B.SOULSOIL;
            double p = fbm2(x / 15.0, z / 15.0, 2104, 2);
            return p > 0.1 ? B.SOULSAND : p < -0.22 ? B.BONE : B.SOULSOIL;
        }, B.BLACKSTONE, B.DTILE, B.CYANTERRA, B.CRYING, B.SEA);

        for (int z = BACK - 14; z <= FRONT + 22; z++) for (int x = -50; x <= 50; x++) {
            if (isle.n(x, z) > 0.96) continue;
            isle.level(x, z, x, z, G, B.PBRICK);
            boolean line = Math.floorMod(x, 10) == 0 || Math.floorMod(z, 10) == 0;
            s.set(x, G, z, line ? B.POLBLACK : Arch.dark(x, G, z));
            if (Math.floorMod(x, 10) == 0 && Math.floorMod(z, 10) == 0) s.set(x, G, z, B.SEA);
        }
        nave(s);
        transept(s);
        apse(s);
        towers(s);
        crossingSpire(s);
        buttresses(s);
        front(s);
        inside(s);
        yard(s, isle);
        isle.underLights(80, 2190, B.SLANTERN);
    }

    private static B wall(int x, int y, int z) {
        int row = Math.floorMod(y - G, 13);
        if (row == 0) return Math.floorMod(x + z, 6) == 0 ? B.SEA : B.TUFF;
        if (row == 12) return B.TUFF;
        return Arch.worn(x, y, z, B.DBRICK, B.DTILE, B.PDEEP, 2110);
    }

    private static B roof(int x, int y, int z) {
        double p = n3(x / 5.0, y / 5.0, z / 5.0, 2111);
        return p > 0.22 ? B.WSTRIP : p < -0.3 ? B.CYANTERRA : p < -0.05 ? B.WPLANK : B.DTILE;
    }

    private static B glass(int u, int v, int seed) {
        if (Math.floorMod(v, 7) == 0 || u == 0 && Math.floorMod(v, 7) != 3) return B.POLBLACK;
        int h = Math.floorMod(hash(Math.abs(u), v / 2, 0, seed), 5);
        return h == 0 ? B.BGLASS : h < 3 ? B.CGLASS : B.LGLASS;
    }

    /** The inner side of a window: lights between glass panes, so every window glows at night and in the hall. */
    private static B lit(int u, int v, int seed) {
        B b = glass(u, v, seed);
        return b != B.POLBLACK && Math.floorMod(v, 7) == 3 ? B.SEA : b;
    }

    /** Steep roof along z. */
    private static void gable(Store s, int cx, int half, int z0, int z1, int y0, int rise) {
        for (int z = z0; z <= z1; z++) {
            for (int x = -half; x <= half; x++) {
                double t = 1 - Math.abs(x) / (half + 0.5);
                int top = y0 + (int) Math.round(rise * t);
                int low = y0 + (int) Math.round(rise * (1 - (Math.abs(x) + 1) / (half + 0.5)));
                for (int y = Math.min(low, top - 2); y <= top; y++) s.set(cx + x, y, z, Math.floorMod(z, 12) == 0 ? B.POLBLACK : roof(cx + x, y, z));
            }
            s.set(cx, y0 + rise + 1, z, Math.floorMod(z, 6) == 0 ? B.CHISEL : B.POLBLACK);
            if (Math.floorMod(z, 6) == 0) {
                s.set(cx, y0 + rise + 2, z, B.NBFENCE);
                s.set(cx, y0 + rise + 3, z, B.SLANTERN_S);
            }
        }
    }

    private static void gableX(Store s, int cz, int half, int x0, int x1, int y0, int rise) {
        for (int x = x0; x <= x1; x++) {
            for (int z = -half; z <= half; z++) {
                double t = 1 - Math.abs(z) / (half + 0.5);
                int top = y0 + (int) Math.round(rise * t);
                int low = y0 + (int) Math.round(rise * (1 - (Math.abs(z) + 1) / (half + 0.5)));
                for (int y = Math.min(low, top - 2); y <= top; y++) s.set(x, y, cz + z, Math.floorMod(x, 12) == 0 ? B.POLBLACK : roof(x, y, cz + z));
            }
            s.set(x, y0 + rise + 1, cz, B.POLBLACK);
        }
    }

    private static void nave(Store s) {
        int wall = 11, aisle = 23;
        // aisles: outer walls with pointed windows
        for (int side = -1; side <= 1; side += 2) {
            for (int z = BACK + 14; z <= FRONT; z++) for (int y = G + 1; y <= G + 24; y++) for (int t = 0; t < 2; t++) {
                int x = side * (aisle - t);
                int u = Math.floorMod(z - BACK, 12) - 6;
                s.set(x, y, z, Arch.gothic(u, y - G - 5, 3.4, 15) ? t == 0 ? glass(u, y - G, 2112) : lit(u, y - G, 2112) : wall(x, y, z));
            }
            // aisle roof leans on the nave
            for (int z = BACK + 14; z <= FRONT; z++) for (int k = 0; k <= aisle - wall + 1; k++) {
                int x = side * (aisle + 1 - k), y = G + 24 + k * 3 / 4;
                s.set(x, y, z, roof(x, y, z));
                s.set(x, y + 1, z, Math.floorMod(z, 12) == 6 ? B.POLBLACK : roof(x, y + 1, z));
            }
            // high nave walls with windows above the aisle roof and open arches below
            for (int z = BACK + 14; z <= FRONT; z++) for (int y = G + 1; y <= G + 56; y++) for (int t = 0; t < 2; t++) {
                int x = side * (wall + 1 - t);
                int u = Math.floorMod(z - BACK, 12) - 6;
                B b = wall(x, y, z);
                if (Arch.gothic(u, y - G - 1, 4.4, 19)) b = B.AIR;
                else if (Arch.gothic(u, y - G - 34, 3.4, 19)) b = t == 0 ? glass(u, y - G, 2113) : lit(u, y - G, 2113);
                else if (y - G == 23 || y - G == 31) b = B.GILDED;
                s.set(x, y, z, b);
            }
        }
        // clean inside, vaulted ceiling with ribs
        for (int z = BACK + 14; z < FRONT; z++) for (int x = -10; x <= 10; x++) {
            for (int y = G + 1; y <= G + 55; y++) {
                double curve = 55 - 14 * Math.pow(Math.abs(x) / 10.5, 2.2);
                int u = Math.floorMod(z - BACK, 12);
                if (y - G > curve) {
                    boolean rib = u == 0 || Math.abs(Math.abs(u - 6) - Math.abs(x) * 6 / 11.0) < 0.7;
                    s.set(x, y, z, rib ? B.POLBLACK : B.DTILE);
                } else s.set(x, y, z, B.AIR);
            }
        }
        gable(s, 0, 14, BACK + 12, FRONT, G + 55, 26);
    }

    private static void transept(Store s) {
        int half = 11;
        for (int side = -1; side <= 1; side += 2) {
            for (int x = 11; x <= 44; x++) {
                int px = side * x;
                for (int q = -half - 1; q <= half + 1; q++) for (int y = G + 1; y <= G + 55; y++) {
                    int z = CROSS + q;
                    boolean w = Math.abs(q) >= half;
                    int u = Math.floorMod(x, 11) - 5;
                    B b = w ? wall(px, y, z) : B.AIR;
                    if (w && x > 23 && Arch.gothic(u, y - G - 6, 3.0, 40)) b = Math.abs(q) == half ? lit(u, y - G, 2114) : glass(u, y - G, 2114);
                    if (w && x <= 23 && Arch.gothic(x - 17, y - G - 1, 4, 17)) b = B.AIR;
                    if (!w && y - G > 55 - 14 * Math.pow(Math.abs(q) / 10.5, 2.2)) b = u == 5 ? B.POLBLACK : B.DTILE;
                    s.set(px, y, z, b);
                }
            }
            // end wall with a rose window
            for (int q = -13; q <= 13; q++) for (int y = G + 1; y <= G + 82; y++) for (int t = 0; t < 2; t++) {
                if (y - G > 55 && Math.abs(q) > (82 - (y - G)) * 13 / 27.0) continue;
                int px = side * (44 + t);
                B b = rose(q, y - G - 44, 10, 2115);
                if (b == null) b = Arch.gothic(q, y - G - 1, 4, 13) ? t == 1 ? B.AIR : B.AIR : wall(px, y, CROSS + q);
                else if (t == 0 && b != B.POLBLACK && b != B.GILDED) b = (q + y & 1) == 0 ? B.SEA : b;
                s.set(px, y, CROSS + q, b);
            }
            gableX(s, CROSS, 14, side > 0 ? 10 : -43, side > 0 ? 43 : -10, G + 55, 26);
            for (int q = -1; q <= 1; q += 2) pinnacle(s, side * 45, CROSS + q * 14, 4.2, G + 62, 24);
            Arch.stairs(s, side * 52, G - 1, CROSS, -side, 0, 5, 1, true, B.PBRICK);
        }
    }

    /** Round window: petals of glass in stone rings. Null outside. */
    private static B rose(int u, int v, int radius, int seed) {
        double r = Math.hypot(u, v);
        if (r > radius + 0.5) return null;
        if (r > radius - 0.9) return B.GILDED;
        if (r < 1.6) return B.SEA;
        double a = Math.atan2(v, u) * 6 / Math.PI;
        double w = Math.abs(a - Math.rint(a)) * r * Math.PI / 6;
        if (Math.abs(r - radius * 0.52) < 0.55) return B.POLBLACK;
        if (w < 0.5) return B.POLBLACK;
        int ring = r < radius * 0.52 ? 0 : 1;
        int k = Math.floorMod((int) Math.floor(a), 12);
        return ring == 0 ? (k & 1) == 0 ? B.LGLASS : B.BGLASS : (k & 1) == 0 ? B.CGLASS : r > radius * 0.78 ? B.BGLASS : B.LGLASS;
    }

    private static void apse(Store s) {
        int cz = BACK + 14;
        for (int z = cz - 14; z < cz + 1; z++) for (int x = -14; x <= 14; x++) {
            double r = Math.hypot(x, z - cz);
            if (r > 13.4) continue;
            double a = Math.atan2(z - cz, x) * 7 / Math.PI;
            double u = (a - Math.floor(a) - 0.5) * 6;
            for (int y = G + 1; y <= G + 56; y++) {
                boolean w = r > 11.4;
                s.set(x, y, z, !w ? y > G + 55 - 14 * Math.pow(r / 11.5, 2.2) ? B.DTILE : B.AIR : Arch.gothic(u, y - G - 8, 1.7, 40) ? r > 12.4 ? glass((int) Math.round(u), y - G, 2116) : lit((int) Math.round(u), y - G, 2116) : wall(x, y, z));
            }
        }
        for (int y = 0; y <= 27; y++) for (int z = cz - 15; z <= cz; z++) for (int x = -15; x <= 15; x++) {
            double r = Math.hypot(x, z - cz), q = 14.5 * (1 - y / 27.0);
            if (r <= q && r > q - 2.5) s.set(x, G + 56 + y, z, roof(x, y, z));
        }
        for (int k = 1; k < 7; k++) {
            double a = -Math.PI * k / 7;
            int x = (int) Math.round(17 * Math.cos(a)), z = cz + (int) Math.round(17 * Math.sin(a));
            pinnacle(s, x, z, 2.6, G + 44, 18);
        }
    }

    /** A slim square pillar from the ground up to a needle with a blue flame. */
    private static void pinnacle(Store s, int x, int z, double r, int top, int h) {
        Arch.prism(s, x, z, r, G + 1, top, (px, y, pz) -> Math.floorMod(y - G, 13) == 0 ? B.CHISEL : wall(px, y, pz));
        Arch.prism(s, x, z, r + 1, top + 1, top + 2, (px, y, pz) -> B.POLBLACK);
        Arch.spire(s, x, z, r, top + 3, h, Cathedral::roof, B.POLBLACK, B.SLANTERN_S);
    }

    private static void towers(Store s) {
        for (int side = -1; side <= 1; side += 2) {
            int cx = side * 24, cz = FRONT - 2, h = 88;
            for (int y = G + 1; y <= G + h; y++) for (int dx = -11; dx <= 11; dx++) for (int dz = -11; dz <= 11; dz++) {
                int m = Math.max(Math.abs(dx), Math.abs(dz));
                boolean corner = Math.abs(dx) > 7 && Math.abs(dz) > 7;
                int v = y - G;
                int in = v > 58 ? 1 : 0;
                if (m > 11 - in && !corner) continue;
                if (m < 9) {
                    // floors with a ladderless shaft of light in the middle
                    s.set(cx + dx, y, cz + dz, v % 29 == 0 && m > 2 ? B.PBRICK : B.AIR);
                    continue;
                }
                int u = Math.abs(dx) >= 9 ? dz : dx;
                B b = wall(cx + dx, y, cz + dz);
                if (!corner && Arch.gothic(Math.abs(Math.abs(u) - 3.5), v - 30, 2.1, 24)) b = m == 11 ? B.AIR : m == 10 ? glass(u, v, 2117) : lit(u, v, 2117);
                if (!corner && Arch.gothic(Math.abs(Math.abs(u) - 3.5), v - 60, 2.2, 25)) b = B.AIR;
                if (v == 28 || v == 57 || v == 87) b = Math.floorMod(u, 4) == 0 ? B.SEA : B.GILDED;
                s.set(cx + dx, y, cz + dz, b);
            }
            // bell of blue light
            ellipsoid(s, cx, G + 71, cz, 4, 5, 4, (x, y, z) -> y < G + 68 ? B.GOLD : rand(x, y, z, 2118) < 0.3 ? B.RAWGOLD : B.GOLD);
            for (int y = G + 76; y <= G + 86; y++) s.set(cx, y, cz, B.CHAIN);
            box(s, cx - 10, G + 87, cz - 10, cx + 10, G + 87, cz + 10, B.DTILE);
            Arch.brazier(s, cx + 5, G + 58, cz + 5, 1, true, B.CHISEL);
            Arch.brazier(s, cx - 5, G + 58, cz - 5, 1, true, B.CHISEL);
            box(s, cx - 12, G + h + 1, cz - 12, cx + 12, G + h + 2, cz + 12, B.POLBLACK);
            for (int d = -12; d <= 12; d += 2) for (int q = -12; q <= 12; q += 24) {
                s.set(cx + d, G + h + 3, cz + q, B.PBRICK);
                s.set(cx + q, G + h + 3, cz + d, B.PBRICK);
            }
            Arch.spire(s, cx, cz, 10.5, G + h + 3, 44, Cathedral::roof, B.POLBLACK, B.SLANTERN_S);
            for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2)
                Arch.spire(s, cx + a * 10, cz + b * 10, 2.6, G + h + 3, 17, Cathedral::roof, B.POLBLACK, B.SLANTERN_S);
            // a doorway into the aisle and stairs winding up the inside wall
            box(s, cx - side * 9 - side * 2, G + 1, cz - 2, cx - side * 9 + side, G + 6, cz + 2, B.AIR);
            for (int k = 0; k < 57; k++) {
                int per = k % 56, seg = per / 14, q = per % 14 - 7;
                int dx = seg == 0 ? q : seg == 1 ? 7 : seg == 2 ? -q : -7, dz = seg == 0 ? -7 : seg == 1 ? q : seg == 2 ? 7 : -q;
                for (int a = 0; a <= 1; a++) {
                    int ax = seg == 1 ? 7 + a : seg == 3 ? -7 - a : dx, az = seg == 0 ? -7 - a : seg == 2 ? 7 + a : dz;
                    for (int c = 1; c <= 4; c++) s.set(cx + ax, G + 1 + k + c, cz + az, B.AIR);
                    s.set(cx + ax, G + 1 + k, cz + az, B.PBRICK);
                }
            }
            s.set(cx + 6, G + 59, cz - 6, B.CHEST_S);
        }
    }

    private static void crossingSpire(Store s) {
        int cz = CROSS;
        for (int y = G + 56; y <= G + 98; y++) for (int dz = -12; dz <= 12; dz++) for (int dx = -12; dx <= 12; dx++) {
            double d = Arch.oct(dx, dz);
            if (d > 11.6) continue;
            if (d < 9.8) {
                s.set(dx, y, cz + dz, B.AIR);
                continue;
            }
            double a = Math.atan2(dz, dx) * 4 / Math.PI + 0.5;
            double u = (a - Math.floor(a) - 0.5) * 8;
            B b = Arch.gothic(u, y - G - 82, 2.4, 14) ? d > 10.7 ? glass((int) Math.round(u), y - G, 2119) : lit((int) Math.round(u), y - G, 2119) : wall(dx, y, cz + dz);
            if (y == G + 98 || y == G + 80) b = B.GILDED;
            s.set(dx, y, cz + dz, b);
        }
        Arch.prism(s, 0, cz, 13, G + 99, G + 100, (x, y, z) -> B.POLBLACK);
        Arch.spire(s, 0, cz, 11, G + 101, 38, Cathedral::roof, B.POLBLACK, B.SLANTERN_S);
        for (int k = 0; k < 8; k++) {
            double a = Math.PI / 8 + k * Math.PI / 4;
            Arch.spire(s, 11.6 * Math.cos(a), cz + 11.6 * Math.sin(a), 1.8, G + 101, 13, Cathedral::roof, B.POLBLACK, B.SLANTERN_S);
        }
        // great light hanging in the crossing
        for (int y = G + 47; y <= G + 98; y++) s.set(0, y, cz, B.CHAIN);
        for (int k = 0; k < 24; k++) {
            double a = k * Math.PI / 12;
            int x = (int) Math.round(6 * Math.cos(a)), z = cz + (int) Math.round(6 * Math.sin(a));
            s.set(x, G + 46, z, B.GILDED);
            if (k % 3 == 0) {
                s.set(x, G + 47, z, B.SOULSOIL);
                s.set(x, G + 48, z, B.SOULFIRE);
                s.set(x, G + 45, z, B.SLANTERN);
            }
        }
        for (int q = -6; q <= 6; q++) {
            s.set(q, G + 46, cz, B.GILDED);
            s.set(0, G + 46, cz + q, B.GILDED);
        }
    }

    private static void buttresses(Store s) {
        for (int side = -1; side <= 1; side += 2) for (int z = BACK + 26; z <= FRONT - 16; z += 12) {
            if (Math.abs(z - CROSS) < 17) continue;
            int x = side * 34;
            pinnacle(s, x, z, 2.6, G + 36, 14);
            // two arches flying over the aisle to the nave wall
            for (int k = 0; k < 2; k++) {
                double y0 = G + 27 + k * 7, y1 = G + 38 + k * 14;
                for (double t = 0; t <= 1; t += 0.01) {
                    double px = side * (33 - 21 * t), py = y0 + (y1 - y0) * Math.sin(t * Math.PI / 2);
                    for (int w = 0; w <= 1; w++) for (int h = 0; h < 2; h++) s.set((int) Math.round(px), (int) Math.round(py) + h, z - w, h == 1 ? B.POLBLACK : B.PBRICK);
                }
            }
        }
    }

    private static void front(Store s) {
        int z = FRONT;
        for (int x = -13; x <= 13; x++) for (int y = G + 1; y <= G + 86; y++) for (int t = 0; t < 3; t++) {
            int v = y - G;
            if (v > 56 && Math.abs(x) > (87 - v) * 14 / 30.0) continue;
            B b = rose(x, v - 41, 11, 2120);
            if (b == null) {
                b = wall(x, y, z + t);
                double w = 7 - t * -1.2, h = 24 + t * 2.4;
                if (Arch.gothic(x, v - 1, w - 1.2, h)) b = B.AIR;
                else if (Arch.gothic(x, v - 1, w, h + 1.4)) b = B.GILDED;
                if (v == 28 || v == 55) b = B.CHISEL;
            } else if (t == 2 && b != B.GILDED) b = B.AIR;
            else if (t == 0 && b != B.GILDED && b != B.POLBLACK && (x + y & 1) == 0) b = B.SEA;
            s.set(x, y, z + t, b);
        }
        // glass and stone ribs over the doors
        for (int x = -6; x <= 6; x++) for (int v = 12; v <= 25; v++) if (Arch.gothic(x, v - 1, 5.8, 24)) s.set(x, G + v, z + 1, v == 12 ? B.GILDED : glass(x, v, 2121));
        for (int side = -1; side <= 1; side += 2) statue(s, side * 10, z + 9);
        // wide steps and a square with flames
        for (int k = 0; k < 5; k++) Arch.brazier(s, -36 + k * 18, G, z + 19, 4, true, B.PBRICK);
        for (int side = -1; side <= 1; side += 2) for (int k = 0; k < 2; k++) Arch.brazier(s, side * 8, G, z + 12 + k * 6, 3, true, B.PBRICK);
    }

    /** A hooded angel with a flame in its hands. */
    private static void statue(Store s, int x, int z) {
        box(s, x - 3, G + 1, z - 3, x + 3, G + 4, z + 3, B.POLBLACK);
        Mat m = (a, b, c) -> rand(a, b, c, 2122) < 0.6 ? B.TUFF : B.BASALT;
        for (int y = 0; y <= 11; y++) ellipsoid(s, x, G + 5 + y, z, 3.0 - y * 0.11, 0.6, 2.6 - y * 0.09, m);
        ellipsoid(s, x, G + 18, z + 0.4, 2, 2.4, 2, m);
        s.set(x, G + 18, z + 2, B.CRYING);
        for (int q = -1; q <= 1; q += 2) {
            limb(s, x + q * 2.5, G + 14, z, 1.2, x + q, G + 12, z + 3.4, 0.9, m);
            triangle(s, new double[]{x + q * 1.5, G + 15, z - 2}, new double[]{x + q * 8, G + 25, z - 4}, new double[]{x + q * 6, G + 8, z - 4}, 1, (a, b, c) -> rand(a, b, c, 2123) < 0.7 ? B.CALCITE : B.BONE);
        }
        s.set(x, G + 12, z + 4, B.SOULSOIL);
        s.set(x, G + 13, z + 4, B.SOULFIRE);
    }

    private static void inside(Store s) {
        // carpet, floor pattern, benches
        for (int z = BACK + 4; z <= FRONT + 2; z++) for (int x = -22; x <= 22; x++) {
            if (z < BACK + 15 && Math.hypot(x, z - BACK - 14) > 11) continue;
            s.set(x, G, z, Math.abs(x) < 3 ? (Math.abs(x) == 2 ? B.GILDED : B.CRYING) : (Math.floorDiv(x, 3) + Math.floorDiv(z, 3) & 1) == 0 ? B.DTILE : B.POLBLACK);
        }
        for (int z = CROSS + 20; z <= FRONT - 10; z += 4) for (int side = -1; side <= 1; side += 2) {
            if (Math.floorMod(z - BACK, 12) == 0) continue;
            for (int x = 4; x <= 9; x++) s.set(side * x, G + 1, z, B.WPLANK);
        }
        // hanging lamps along the nave and the aisles
        for (int z = BACK + 20; z <= FRONT - 6; z += 12) {
            if (Math.abs(z - CROSS) < 9) continue;
            for (int side = -1; side <= 1; side += 2) {
                Arch.lamp(s, side * 5, G + 50, z, 22, B.SLANTERN);
                Arch.lamp(s, side * 17, G + 25, z, 8, B.SLANTERN);
                s.set(side * 10, G + 1, z + 6, B.CHISEL);
                s.set(side * 10, G + 2, z + 6, B.SOULSOIL);
                s.set(side * 10, G + 3, z + 6, B.SOULFIRE);
            }
        }
        // the altar: a floating crystal over an open grave of light
        int az = BACK + 12;
        for (int k = 0; k < 4; k++) box(s, -9 + k, G + 1 + k, az - 7 + k, 9 - k, G + 1 + k, az + 12 - 2 * k, (x, y, z) -> Math.hypot(x, z - az - 2) < 12 ? B.POLBLACK : null);
        for (int k = 1; k <= 4; k++) for (int x = -3; x <= 3; x++) s.set(x, G + k, az + 14 - 2 * k, B.PBSTAIR_N);
        ellipsoid(s, 0, G + 15, az, 3.4, 8, 3.4, (x, y, z) -> Math.hypot(x, z - az) < 1.8 ? B.SEA : rand(x, y, z, 2124) < 0.5 ? B.LGLASS : B.CGLASS);
        for (int q = -1; q <= 1; q += 2) {
            limb(s, q * 7, G + 4, az, 1.4, q * 6, G + 20, az, 0.8, (x, y, z) -> B.BONE);
            limb(s, q * 6, G + 20, az, 0.9, q * 2, G + 26, az, 0.5, (x, y, z) -> B.BONE);
            s.set(q * 4, G + 5, az + 3, B.CHEST_S);
        }
        s.set(0, G + 4, az + 4, B.DEBRIS);
        s.set(0, G + 5, az - 4, B.CHEST_S);
        // a wither skeleton guard room in each arm of the cross
        for (int side = -1; side <= 1; side += 2) {
            s.set(side * 36, G + 1, CROSS, B.CHISEL);
            s.set(side * 36, G + 2, CROSS, B.SPAWN_WITHER);
            for (int q = -6; q <= 6; q += 12) Arch.brazier(s, side * 34, G, CROSS + q, 2, true, B.CHISEL);
            s.set(side * 30, G + 1, CROSS - 9, B.CHEST_S);
        }
    }

    private static void yard(Store s, Isle isle) {
        // graves and dead trees on the hills around
        for (int k = 0; k < 150; k++) {
            double a = rand(k, 1, 0, 2130) * Math.PI * 2, r = 62 + 52 * rand(k, 2, 0, 2130);
            int x = (int) (r * Math.cos(a)), z = (int) (r * Math.sin(a) * 1.05);
            int t = isle.top(x, z);
            if (t < 0 || isle.n(x, z) > 0.93 || Math.abs(x) < 54 && z > -92 && z < 84) continue;
            if (k % 6 == 0) {
                double h = 14 + 14 * rand(k, 3, 0, 2130), b = rand(k, 4, 0, 2130) * 6.28;
                Mat m = (px, y, pz) -> rand(px, y, pz, 2131) < 0.8 ? B.BONE : B.CALCITE;
                tube(s, curve(new double[][]{{x, t - 2, z, 2.2}, {x + 2 * Math.cos(b), t + h * 0.5, z + 2 * Math.sin(b), 1.5}, {x - 2 * Math.cos(b), t + h, z - 2 * Math.sin(b), 0.8}}), m);
                for (int q = 0; q < 5; q++) {
                    double c = b + q * 1.3, y = t + h * (0.45 + 0.12 * q);
                    double ex = x + Math.cos(c) * h * 0.4, ez = z + Math.sin(c) * h * 0.4;
                    limb(s, x, y, z, 0.9, ex, y + h * 0.22, ez, 0.5, m);
                    if (q % 2 == 0) Arch.lamp(s, (int) Math.round(ex), (int) Math.round(y + h * 0.22) - 1, (int) Math.round(ez), 2, B.SLANTERN);
                }
            } else {
                for (int y = 1; y <= 3; y++) for (int q = -1; q <= 1; q++) if (y < 3 || q == 0) s.set(x + q, t + y, z, Arch.dark(x + q, t + y, z));
                if (k % 5 == 0) {
                    s.set(x, t, z + 1, B.SOULSOIL);
                    s.set(x, t + 1, z + 1, B.SOULFIRE);
                }
            }
        }
    }
}
