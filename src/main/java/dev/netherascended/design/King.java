package dev.netherascended.design;

import static dev.netherascended.design.Noise.*;
import static dev.netherascended.design.Shapes.*;

/** A burning king as tall as a mountain climbs out of a lava lake, both hands on a sword in the ground. */
final class King {
    private King() {}

    private static final int G = Isle.GROUND;

    static void build(Store s) {
        Isle isle = Isle.make(s, 128, 1100, (x, z, r, n) -> {
            double h = 2.5 * fbm2(x / 25.0, z / 25.0, 1101, 2);
            double ring = smooth(62, 96, r);
            double front = smooth(0.35, 0.8, Math.abs(x) / (r + 1e-6)) + (z < 0 ? 1 : 0);
            h += ring * Math.min(1, front) * (34 * ridged(x / 52.0, z / 52.0, 1102, 3)) * (1 - 0.6 * smooth(0.8, 1, n));
            return r < 60 ? 0 : h * smooth(58, 74, r);
        }, (x, z, d, r, n) -> {
            double c = Math.abs(fbm2(x / 30.0, z / 30.0, 1103, 2));
            if (c < 0.014 && r > 50) return d == 0 ? B.MAGMA : B.SHROOM;
            if (d > 0) return B.BLACKSTONE;
            double p = fbm2(x / 17.0, z / 17.0, 1104, 2) + 0.2 * (rand(x, 0, z, 1105) - 0.5);
            return p > 0.16 ? B.BASALT : p < -0.2 ? B.NETHERRACK : B.BLACKSTONE;
        }, B.BLACKSTONE, B.BASALT, B.NETHERRACK, B.MAGMA, B.SHROOM);

        plaza(s, isle);
        lake(s);
        isle.river(new double[][]{{30, G, -30, 1}, {62, G, -48, 1}, {92, G, -40, 1}, {150, G, -58, 1}}, 3.2, B.BLACKSTONE);
        isle.river(new double[][]{{-30, G, -30, 1}, {-58, G, -56, 1}, {-90, G, -62, 1}, {-150, G, -74, 1}}, 3.2, B.BLACKSTONE);
        body(s);
        cape(s);
        head(s);
        arms(s);
        sword(s);
        halo(s);
        avenue(s, isle);
        crypt(s);
        isle.underLights(70, 1190, B.LANTERN);
    }

    private static void plaza(Store s, Isle isle) {
        for (int z = -62; z <= 62; z++) for (int x = -62; x <= 62; x++) {
            double r = Math.hypot(x, z);
            if (r > 60) continue;
            isle.level(x, z, x, z, G, B.PBRICK);
            B b = Arch.dark(x, G, z);
            for (double q : new double[]{58.5, 47, 36}) if (Math.abs(r - q) < 1.1) b = Math.abs(r - q) < 0.45 ? B.GILDED : B.POLBLACK;
            double a = Math.atan2(z, x) * 16 / Math.PI;
            double w = Math.abs(a - Math.rint(a)) * r * Math.PI / 16;
            if (r > 47 && r < 58 && w < 0.7) b = B.GOLD;
            if (r > 37 && r < 46 && w < 0.7) b = B.MAGMA;
            s.set(x, G, z, b);
        }
    }

    private static void lake(Store s) {
        for (int z = -62; z <= 10; z++) for (int x = -44; x <= 44; x++) {
            double q = Math.hypot(x / 34.0, (z + 26) / 27.0) + 0.05 * n2(x / 6.0, z / 6.0, 1110);
            if (q > 1.1) continue;
            if (q > 1) {
                s.set(x, G, z, B.OBSIDIAN);
                s.set(x, G + 1, z, rand(x, 1, z, 1111) < 0.75 ? B.BLACKSTONE : B.NONE);
                continue;
            }
            s.set(x, G, z, B.LAVA);
            int deep = (int) (1 + 5 * (1 - q));
            for (int d = 1; d <= deep; d++) s.set(x, G - d, z, d == deep ? B.MAGMA : B.LAVA);
        }
    }

    /** Burnt armour skin with glowing cracks. */
    private static B skin(int x, int y, int z) {
        double c = Math.abs(n3(x / 11.0, y / 13.0, z / 11.0, 1120));
        double c2 = Math.abs(n3(x / 7.0, y / 9.0, z / 7.0, 1121));
        double heat = smooth(150, 98, y);
        if (c < 0.035 + 0.05 * heat) return rand(x, y, z, 1122) < 0.55 ? B.SHROOM : B.MAGMA;
        if (c2 < 0.03 * heat) return B.MAGMA;
        double m = n3(x / 6.0, y / 6.0, z / 6.0, 1123);
        return m > 0.14 ? B.TUFF : m < -0.28 ? B.BLACKSTONE : m < -0.05 ? B.PBASALT : B.BASALT;
    }

    private static B plate(int x, int y, int z) {
        return Math.floorMod(y, 7) == 0 ? B.GILDED : Arch.worn(x, y, z, B.PDEEP, B.POLBLACK, B.DTILE, 1124);
    }

    private static B bone(int x, int y, int z) {
        double p = rand(x, y, z, 1125);
        return p < 0.7 ? B.BONE : p < 0.9 ? B.CALCITE : B.QUARTZ;
    }

    private static void body(Store s) {
        // hips and belly rising out of the lava
        ellipsoid(s, 0, G + 6, -28, 21, 16, 15, King::skin);
        limb(s, 0, G + 8, -28, 15, 0, G + 34, -29, 14, King::skin);
        // chest, wide at the shoulders
        ellipsoid(s, 0, G + 52, -30, 28, 23, 17, King::skin);
        ellipsoid(s, -14, G + 58, -22, 13, 11, 11, King::plate);
        ellipsoid(s, 14, G + 58, -22, 13, 11, 11, King::plate);
        // open chest with a burning heart behind ribs
        ellipsoid(s, 0, G + 42, -13, 11, 14, 11, (x, y, z) -> B.AIR);
        ellipsoid(s, 0, G + 43, -20, 6.5, 8, 5, (x, y, z) -> rand(x, y, z, 1126) < 0.35 ? B.SHROOM : rand(x, y, z, 1127) < 0.5 ? B.MAGMA : B.OCHRE);
        for (int i = 0; i < 6; i++) {
            double y = G + 31 + i * 4.6, w = 12 - Math.abs(i - 3) * 0.9;
            for (int side = -1; side <= 1; side += 2) {
                tube(s, curve(new double[][]{{side * (w + 3), y + 3, -22, 1.6}, {side * w, y + 1, -13, 1.5}, {side * w * 0.55, y - 1, -9.5, 1.3}, {side * 1.8, y - 2, -9.5, 0.9}}), King::bone);
            }
        }
        // shoulder plates with spikes
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k < 3; k++) ellipsoid(s, side * (33 + k * 3), G + 66 - k * 8, -29, 15 - k * 2, 8, 14 - k * 2, King::plate);
            for (int k = 0; k < 5; k++) {
                double a = -0.5 + k * 0.42;
                double bx = side * (30 + 9 * Math.sin(a) + 4), by = G + 72 - k * 2.0, bz = -40 + k * 6;
                limb(s, bx, by, bz, 2.6, bx + side * (6 + k), by + 17 - 2 * k, bz - 3, 0.4, King::bone);
            }
            for (int k = 0; k < 40; k++) {
                double a = k * Math.PI * 2 / 40;
                s.set((int) Math.round(side * 33 + 15.3 * Math.cos(a)), G + 66, (int) Math.round(-29 + 14.3 * Math.sin(a)), B.GOLD);
            }
        }
        // belt
        for (int z = -48; z <= -8; z++) for (int x = -24; x <= 24; x++) {
            double q = Math.hypot(x / 17.5, (z + 29) / 17.0);
            if (q < 1 && q > 0.75) for (int y = G + 22; y <= G + 25; y++) s.set(x, y, z, y == G + 22 || y == G + 25 ? B.GOLD : B.PDEEP);
        }
        ellipsoid(s, 0, G + 23, -11, 5, 5, 3, (x, y, z) -> Math.hypot(x, y - G - 23) < 2.6 ? B.CRYING : B.GOLD);
    }

    private static void cape(Store s) {
        for (int i = -120; i <= 120; i++) {
            double u = i / 120.0;
            double tear = 10 * Math.abs(n2(i / 9.0, 3, 1130)) + 16 * rand(i / 7, 0, 0, 1131) * Math.abs(u);
            for (double v = 0; v <= 1; v += 0.006) {
                double y = G + 70 - v * 74;
                if (y < G - 2 + tear) break;
                double w = 30 + 20 * v + 3 * Math.sin(v * 7);
                double x = u * w;
                double z = -44 - 17 * v + 9 * (u * u) - 3.2 * Math.sin(u * 11 + v * 3) * (0.3 + v);
                int ix = (int) Math.round(x), iy = (int) Math.round(y), iz = (int) Math.round(z);
                boolean hem = Math.abs(u) > 0.955;
                B b = hem ? B.GOLD : Math.sin(u * 11 + v * 3) > 0.35 ? B.RED : Math.sin(u * 11 + v * 3) < -0.45 ? B.RBRICK : B.WART;
                if (rand(ix, iy, iz, 1132) < 0.03 + 0.12 * v * v) b = B.MAGMA;
                s.set(ix, iy, iz, b);
                s.set(ix, iy, iz - 1, B.RBRICK);
            }
        }
    }

    private static void head(Store s) {
        double hy = G + 88, hz = -21;
        limb(s, 0, G + 70, -29, 9, 0, G + 80, -25, 7.5, King::skin);
        // skull like face with a long jaw
        ellipsoid(s, 0, hy + 2, hz - 1, 11, 12, 12, King::bone);
        ellipsoid(s, 0, hy - 8, hz + 4, 7.5, 7, 8, King::bone);
        for (int side = -1; side <= 1; side += 2) {
            ellipsoid(s, side * 5.2, hy + 1, hz + 10, 3.4, 2.6, 4.5, (x, y, z) -> B.AIR);
            ellipsoid(s, side * 5.2, hy + 1, hz + 7, 3.0, 2.2, 2, (x, y, z) -> B.OCHRE);
            // angry brows and cheeks
            limb(s, side * 1.5, hy + 3.6, hz + 11.5, 1.6, side * 9.5, hy + 7, hz + 8, 1.8, King::plate);
            limb(s, side * 9.5, hy - 2, hz + 5, 1.6, side * 5.5, hy - 12, hz + 9, 1.2, King::plate);
            // great horns
            tube(s, curve(new double[][]{{side * 8, hy + 8, hz - 2, 4.6}, {side * 21, hy + 13, hz - 7, 4.2}, {side * 31, hy + 24, hz - 9, 3.4}, {side * 31, hy + 38, hz - 4, 2.4}, {side * 24, hy + 48, hz + 3, 0.6}}),
                    (x, y, z) -> Math.floorMod(x + y, 6) == 0 ? B.BLACKSTONE : y > hy + 36 ? B.QUARTZ : rand(x, y, z, 1140) < 0.6 ? B.BASALT : B.COAL);
        }
        ellipsoid(s, 0, hy - 3.5, hz + 12, 1.4, 2, 3, (x, y, z) -> B.AIR);
        // mouth full of fire, with teeth
        box(s, -5, (int) hy - 11, (int) hz + 6, 5, (int) hy - 8, (int) hz + 12, (x, y, z) -> s.solid(x, y, z) ? z > hz + 9 ? (x & 1) == 0 && y != (int) hy - 10 ? B.QUARTZ : B.AIR : B.SHROOM : null);
        // the crown
        for (int z = -14; z <= 14; z++) for (int x = -14; x <= 14; x++) {
            double r = Math.hypot(x, z);
            if (r > 12.4 || r < 10.4) continue;
            int px = x, pz = (int) hz - 1 + z;
            double a = Math.atan2(z, x);
            double spike = Math.pow(Math.abs(Math.cos(a * 4.5)), 3) * 11;
            for (int y = 0; y <= 4 + spike; y++) s.set(px, (int) hy + 7 + y, pz, y == 2 && Math.abs(Math.cos(a * 4.5)) > 0.93 ? B.CRYING : rand(px, y, pz, 1141) < 0.2 ? B.RAWGOLD : B.GOLD);
        }
    }

    private static void arms(Store s) {
        for (int side = -1; side <= 1; side += 2) {
            double[] elbow = {side * 45, G + 38, -8};
            double[] wrist = {side * 14, G + 47, 17};
            limb(s, side * 35, G + 61, -28, 9.5, elbow[0], elbow[1], elbow[2], 7.5, King::skin);
            limb(s, elbow[0], elbow[1], elbow[2], 8, wrist[0], wrist[1], wrist[2], 5.6, King::skin);
            // bracers and an elbow spike
            limb(s, side * 37, G + 40.5, -1.5, 9, side * 21, G + 45, 11.5, 7.2, (x, y, z) -> rand(x, y, z, 1150) < 0.08 ? B.GOLD : plate(x, y, z));
            limb(s, elbow[0], elbow[1], elbow[2], 4, side * 58, G + 33, -20, 0.5, King::bone);
            // hands closed round the grip
            ellipsoid(s, side * 7, G + 48 + side * 3, 21, 6.5, 5, 6.5, King::plate);
            for (int k = 0; k < 4; k++) {
                double y = G + 44.5 + side * 3.4 + k * 2.6;
                tube(s, curve(new double[][]{{side * 8, y, 25, 1.1}, {side * 3, y, 28.5, 1.0}, {-side * 3, y, 27.5, 0.9}}), King::bone);
            }
        }
    }

    private static void sword(Store s) {
        int cz = 24;
        // blade
        for (int y = G - 12; y <= G + 33; y++) {
            double w = 7.5 - 2.0 * smooth(G + 30, G, y);
            for (int x = -9; x <= 9; x++) {
                if (Math.abs(x) > w) continue;
                int t = Math.abs(x) > w - 1.4 ? 0 : Math.abs(x) < 1.6 ? 1 : 1;
                for (int z = -t; z <= t; z++) {
                    B b = Math.abs(x) > w - 1.4 ? B.MAGMA : Math.abs(x) < 1.5 ? (Math.floorMod(y, 6) < 4 ? B.SHROOM : B.GOLD) : Arch.worn(x, y, z, B.PDEEP, B.DTILE, B.POLBLACK, 1160);
                    s.set(x, y, cz + z, b);
                }
            }
        }
        // guard with curled ends
        for (int side = -1; side <= 1; side += 2) {
            tube(s, curve(new double[][]{{0, G + 36, cz, 3.6}, {side * 12, G + 36, cz, 3}, {side * 21, G + 39, cz, 2.4}, {side * 24, G + 45, cz, 1.0}}), (x, y, z) -> rand(x, y, z, 1161) < 0.15 ? B.RAWGOLD : B.GOLD);
        }
        ellipsoid(s, 0, G + 36, cz + 2, 4, 4, 3.6, (x, y, z) -> B.CRYING);
        limb(s, 0, G + 38, cz, 2.6, 0, G + 58, cz, 2.6, (x, y, z) -> Math.floorMod(y + x, 4) < 2 ? B.CSTEM : B.BLACK);
        ellipsoid(s, 0, G + 61, cz, 5, 5, 5, (x, y, z) -> Math.hypot(Math.hypot(x, y - G - 61), z - cz) > 3.4 && Math.floorMod(x + y + z, 3) == 0 ? B.GOLD : B.CRYING);
        // the ground is split where it went in
        for (int k = 0; k < 9; k++) {
            double a = k * Math.PI * 2 / 9 + 0.35;
            double x = 0, z = cz;
            for (int q = 0; q < 26; q++) {
                a += (rand(k, q, 0, 1162) - 0.5) * 0.7;
                x += Math.cos(a);
                z += Math.sin(a);
                s.set((int) Math.round(x), G, (int) Math.round(z), q < 18 ? B.SHROOM : B.MAGMA);
            }
        }
    }

    private static void halo(Store s) {
        double cy = G + 86, cz = -46;
        for (int y = -58; y <= 58; y++) for (int x = -58; x <= 58; x++) {
            double r = Math.hypot(x, y), a = Math.atan2(y, x);
            if (a < -0.35 && a > -Math.PI + 0.35) continue;
            if (n2(a * 3 + 20, r / 30, 1170) > 0.33) continue;                    // broken in places
            double ray = Math.abs(((a / (Math.PI / 12)) % 1 + 1) % 1 - 0.5) * r * Math.PI / 6;
            boolean ring = r > 41 && r < 46.5, thin = r > 36.4 && r < 38;
            boolean spike = r >= 46 && r < 57 && (0.5 - Math.abs(((a / (Math.PI / 12)) % 1 + 1) % 1 - 0.5)) * r * Math.PI / 12 < (57 - r) * 0.28;
            if (!ring && !thin && !spike) continue;
            for (int d = 0; d < (ring ? 3 : 1); d++) {
                B b = spike ? B.GOLD : thin ? B.GILDED : r > 43 && r < 44.7 && d == 2 ? ray > r * 0.12 ? B.SHROOM : B.GOLD : r < 42 || r > 45.5 ? B.GOLD : B.POLBLACK;
                s.set(x, (int) cy + y, (int) cz + d, b);
            }
        }
    }

    private static void avenue(Store s, Isle isle) {
        // road from the south coast, lined with pillars and kneeling guards
        for (int z = 58; z < 150; z++) for (int x = -9; x <= 9; x++) {
            int t = isle.top(x, z);
            if (t < 0 || isle.n(x, z) > 0.985) continue;
            isle.level(x, z, x, z, G, B.PBRICK);
            s.set(x, G, z, Math.abs(x) == 9 ? B.POLBLACK : Math.abs(x) == 7 ? B.GILDED : x == 0 && z % 4 != 0 ? B.MAGMA : Arch.dark(x, G, z));
        }
        for (int k = 0; k < 4; k++) for (int side = -1; side <= 1; side += 2) {
            int x = side * 17, z = 64 + k * 16;
            if (isle.top(x, z) < 0 || isle.n(x, z) > 0.9) continue;
            int broken = rand(k, side, 0, 1180) < 0.3 ? 14 : 0;
            pillar(s, isle, x, z, 34 - broken, broken > 0);
        }
        for (int k = 0; k < 12; k++) {
            double a = k * Math.PI / 6 + Math.PI / 12;
            int x = (int) Math.round(54 * Math.cos(a)), z = (int) Math.round(54 * Math.sin(a));
            if (z < -40) continue;
            Arch.brazier(s, x, G, z, 5, false, B.PBRICK);
        }
        for (int side = -1; side <= 1; side += 2) guard(s, side * 40, 34, side);
    }

    private static void pillar(Store s, Isle isle, int x, int z, int h, boolean broken) {
        isle.level(x - 5, z - 5, x + 5, z + 5, G, B.PBRICK);
        box(s, x - 5, G + 1, z - 5, x + 5, G + 2, z + 5, Arch::dark);
        box(s, x - 4, G + 3, z - 4, x + 4, G + 3, z + 4, B.POLBLACK);
        Arch.prism(s, x, z, 3.2, G + 4, G + h, (px, y, pz) -> broken && y > G + h - 7 * rand(px, 0, pz, 1181) ? null : Math.floorMod(y, 10) == 0 ? B.GILDED : B.PBASALT);
        if (broken) return;
        box(s, x - 4, G + h + 1, z - 4, x + 4, G + h + 1, z + 4, B.POLBLACK);
        box(s, x - 5, G + h + 2, z - 5, x + 5, G + h + 3, z + 5, Arch::dark);
        Arch.brazier(s, x, G + h + 3, z, 1, false, B.CHISEL);
        for (int q = -1; q <= 1; q += 2) for (int y = G + h; y > G + h - 15; y--) for (int dx = -1; dx <= 1; dx++)
            if (y > G + h - 13 + Math.abs(dx)) s.set(x + dx, y, z + 4 * q, dx == 0 && y % 3 == 0 ? B.GOLD : B.RED);
    }

    /** An armoured knight on one knee, facing the king. */
    private static void guard(Store s, int x, int z, int side) {
        Mat m = King::plate;
        box(s, x - 8, G + 1, z - 8, x + 8, G + 3, z + 8, Arch::dark);
        int y = G + 3;
        limb(s, x + 3, y + 2, z + 4, 2.6, x + 3, y + 2, z - 4, 2.4, m);
        limb(s, x - 3, y + 1, z - 5, 2.4, x - 3, y + 9, z - 5, 2.6, m);
        limb(s, x - 3, y + 9, z - 5, 2.6, x - 2, y + 8, z + 3, 3, m);
        limb(s, x, y + 8, z + 3, 4.4, x, y + 18, z - 1, 6, m);
        ellipsoid(s, x, y + 25, z - 4, 3.6, 4, 3.8, m);
        box(s, x - 2, y + 25, z - 8, x + 2, y + 25, z - 7, (a, b, c) -> B.SHROOM);
        for (int q = -1; q <= 1; q += 2) {
            ellipsoid(s, x + q * 7, y + 19, z, 3.6, 3.2, 3.6, m);
            limb(s, x + q * 7, y + 18, z, 2.4, x + q * 6, y + 11, z - 6, 2, m);
            limb(s, x + q * 6, y + 11, z - 6, 2, x, y + 11, z - 9, 1.8, m);
            limb(s, x + q * 2.5, y + 28, z - 4, 1.2, x + q * 7, y + 34, z - 2, 0.4, King::bone);
        }
        limb(s, x, y + 30, z - 9, 0.8, x, y - 2, z - 9, 0.8, (a, b, c) -> b > y + 13 ? B.CSTEM : B.PDEEP);
        box(s, x - 3, y + 14, z - 9, x + 3, y + 14, z - 9, B.GOLD);
    }

    /** A treasure room under the plaza, with stairs down behind the sword. */
    private static void crypt(Store s) {
        int f = G - 14;
        box(s, -13, f - 1, 34, 13, f + 9, 56, Arch::dark);
        box(s, -12, f, 35, 12, f + 8, 55, B.AIR);
        for (int z = 35; z <= 55; z++) for (int x = -12; x <= 12; x++) s.set(x, f - 1, z, (x + z & 3) == 0 ? B.GILDED : B.POLBLACK);
        for (int x : new int[]{-8, 8}) for (int z : new int[]{39, 45, 51}) {
            box(s, x - 1, f, z - 1, x + 1, f + 8, z + 1, (a, b, c) -> b == f + 4 ? B.GILDED : B.PBASALT);
            Arch.lamp(s, x / 2, f + 8, z, 3, B.LANTERN);
        }
        // sarcophagus with loot around it
        box(s, -3, f, 37, 3, f + 1, 41, (x, y, z) -> y == f + 1 ? B.CHISEL : B.POLBLACK);
        s.set(0, f + 2, 39, B.GOLD);
        s.set(-5, f, 36, B.CHEST_S);
        s.set(5, f, 36, B.CHEST_S);
        s.set(-11, f, 45, B.CHEST_E);
        s.set(11, f, 45, B.CHEST_W);
        s.set(0, f - 1, 48, B.DEBRIS);
        s.set(1, f - 1, 48, B.DEBRIS);
        // the stairs climb east from the room to the plaza
        Arch.stairs(s, 12, f - 1, 50, 1, 0, 2, 15, true, B.PBRICK);
        for (int k = 0; k < 9; k++) for (int q = -3; q <= 3; q++) s.set(13 + k, Math.min(G, f + 6 + k), 50 + q, B.PBRICK);
        for (int q = -1; q <= 1; q++) for (int y = f; y <= f + 4; y++) s.set(13, y, 50 + q, B.AIR);
        for (int x = 22; x <= 27; x++) for (int q = -2; q <= 2; q++) for (int y = Math.min(G, x - 13 + f + 1); y <= G + 3; y++) if (y > x - 12 + f - 1) s.set(x, y, 50 + q, B.AIR);
        for (int q = -3; q <= 3; q += 6) for (int x = 22; x <= 27; x++) s.set(x, G + 1, 50 + q, B.PBSLAB);
    }
}
