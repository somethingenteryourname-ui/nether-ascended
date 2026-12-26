package dev.netherascended.design;

import static dev.netherascended.design.Noise.*;
import static dev.netherascended.design.Shapes.*;

/** The skeleton of a giant serpent wound round a golden step temple. You walk in through its open mouth. */
final class Wyrm {
    private Wyrm() {}

    private static final int G = Isle.GROUND;

    static void build(Store s) {
        Isle isle = Isle.make(s, 128, 5100, (x, z, r, n) -> {
            double k = smooth(46, 70, r) * (z > 0 ? smooth(11, 26, Math.abs(x)) : 1);       // flat where the road runs
            double dunes = 5 * Math.abs(fbm2(x / 26.0, z / 40.0, 5101, 2)) * 2;
            return k * (dunes + 13 * ridged(x / 50.0, z / 50.0, 5102, 2) * smooth(84, 112, r));
        }, (x, z, d, r, n) -> {
            if (d > 2) return null;
            double p = fbm2(x / 20.0, z / 20.0, 5103, 2);
            return p > 0.05 ? B.SOULSAND : p < -0.25 ? B.REDTERRA : B.SOULSOIL;
        }, B.NETHERRACK, B.REDTERRA, B.BROWNTERRA, B.BONE, B.SHROOM);

        temple(s, isle);
        serpent(s, isle);
        skull(s, isle);
        ruins(s, isle);
        isle.underLights(60, 5190, B.SLANTERN);
    }

    private static B bone(int x, int y, int z) {
        double p = rand(x, y, z, 5110), w = n3(x / 6.0, y / 6.0, z / 6.0, 5111);
        return w > 0.28 ? B.CALCITE : w < -0.33 ? B.BASALT : p < 0.8 ? B.BONE : B.QUARTZ;
    }

    private static double[] spine(double t) {
        // from the back of the skull, twice round the temple, rising; the tail ends high above it
        double a = Math.PI / 2 + 0.42 + t * 11.4;
        double r = 90 - 58 * Math.pow(t, 1.25);
        double y = G + 25 + 9 * Math.sin(t * 11) * (1 - t) + 86 * Math.pow(t, 1.35);
        return new double[]{r * Math.cos(a), y, r * Math.sin(a), 5.2 * (1 - t) + 1.2};
    }

    private static void serpent(Store s, Isle isle) {
        double[] last = null;
        double run = 0;
        int rib = 0;
        for (double t = 0; t <= 1; t += 0.0012) {
            double[] p = spine(t);
            if (last != null) {
                double dx = p[0] - last[0], dy = p[1] - last[1], dz = p[2] - last[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz);
                run += l;
                limb(s, last[0], last[1], last[2], last[3] * 0.62, p[0], p[1], p[2], p[3] * 0.62, Wyrm::bone);
                double gap = 6.5 - 2.6 * t;
                if (run >= gap) {
                    run = 0;
                    rib++;
                    double h = Math.hypot(dx, dz) + 1e-9, sx = -dz / h, sz = dx / h;
                    ellipsoid(s, p[0], p[1], p[2], p[3], p[3] * 0.95, p[3], Wyrm::bone);
                    limb(s, p[0], p[1], p[2], p[3] * 0.55, p[0] - dx / l * 3, p[1] + p[3] * 2.3, p[2] - dz / l * 3, 0.5, Wyrm::bone);
                    double size = (17.5 * Math.pow(1 - t, 0.8) + 2.5) * (0.6 + 0.4 * smooth(0, 0.08, t));
                    if (t < 0.93) for (int q = -1; q <= 1; q += 2) {
                        if (rand(rib, q, 0, 5112) < 0.08) continue;            // a few are missing
                        double w = size * q;
                        double[][] c = {{p[0], p[1], p[2], 1.9 * (1 - t) + 0.7}, {p[0] + sx * w * 0.8, p[1] - size * 0.15, p[2] + sz * w * 0.8, 1.7 * (1 - t) + 0.7},
                                {p[0] + sx * w * 0.95, p[1] - size * 0.85, p[2] + sz * w * 0.95, 1.4 * (1 - t) + 0.6}, {p[0] + sx * w * 0.38, p[1] - size * 1.45, p[2] + sz * w * 0.38, 0.6}};
                        tube(s, curve(c), Wyrm::bone);
                    }
                    if (rib % 4 == 0 && t < 0.9) Arch.lamp(s, (int) Math.round(p[0]), (int) Math.round(p[1] - p[3]) - 1, (int) Math.round(p[2]), 3 + rib % 3, B.SLANTERN);
                }
            }
            last = p;
        }
    }

    private static void skull(Store s, Isle isle) {
        // lies in the south with its mouth to the coast; the road runs through it
        double cz = 86, y = G + 1;
        double[] neck = spine(0);
        limb(s, 0, y + 27, cz - 16, 6, neck[0], neck[1], neck[2], 5, Wyrm::bone);
        // brain case and long snout
        ellipsoid(s, 0, y + 24, cz - 8, 19, 15, 17, Wyrm::bone);
        for (int k = 0; k <= 34; k++) {
            double t = k / 34.0, w = 16 - 6.5 * t, h = 10.5 - 4.5 * t, py = y + 25 - 2 * t + 3 * Math.sin(t * 3.1);
            ellipsoid(s, 0, py, cz + 2 + k, w, h, 1.4, Wyrm::bone);
        }
        // room for the road
        for (int z = (int) cz - 30; z <= cz + 40; z++) for (int x = -11; x <= 11; x++) for (int h = 0; h <= 17; h++)
            if (Math.hypot(x / 10.5, Math.max(0, h - 6) / 11.0) < 1 && s.solid(x, (int) y + h, z)) s.set(x, (int) y + h, z, B.AIR);
        // eyes, nostrils
        for (int q = -1; q <= 1; q += 2) {
            ellipsoid(s, q * 15, y + 29, cz + 2, 7, 5.5, 7, (a, b, c) -> B.AIR);
            ellipsoid(s, q * 11, y + 28, cz + 1, 3.4, 3.4, 3.4, (a, b, c) -> rand(a, b, c, 5120) < 0.4 ? B.SEA : B.LGLASS);
            ellipsoid(s, q * 4, y + 31, cz + 33, 2.2, 2.4, 4, (a, b, c) -> B.AIR);
            // brow ridge and swept horns
            tube(s, curve(new double[][]{{q * 7, y + 36, cz + 13, 2}, {q * 16, y + 36, cz + 4, 2.8}, {q * 19, y + 32, cz - 6, 2.4}}), Wyrm::bone);
            tube(s, curve(new double[][]{{q * 12, y + 34, cz - 12, 4.6}, {q * 24, y + 43, cz - 24, 4}, {q * 33, y + 56, cz - 30, 2.8}, {q * 34, y + 70, cz - 24, 0.6}}), (a, b, c) -> Math.floorMod(b, 5) == 0 ? B.BASALT : B.BLACKSTONE);
            tube(s, curve(new double[][]{{q * 17, y + 24, cz - 14, 3}, {q * 29, y + 26, cz - 25, 2.4}, {q * 37, y + 32, cz - 33, 0.6}}), (a, b, c) -> B.BLACKSTONE);
            // lower jaw on the ground on both sides of the road
            tube(s, curve(new double[][]{{q * 17, y + 17, cz - 8, 3.6}, {q * 17, y + 6, cz + 2, 4}, {q * 15, y + 2, cz + 20, 3.6}, {q * 11, y + 2, cz + 37, 3}}), Wyrm::bone);
            for (int k = 0; k < 8; k++) {
                double t = k / 7.0, zz = cz + 8 + 28 * t, top = 9 - 3 * Math.abs(t - 0.6) + (k == 6 ? 5 : 0);
                double wx = q * (14.2 - 5 * t);
                limb(s, wx, y + 17 - 0.5 * t, zz, 1.7, wx * 0.98, y + 17 - top, zz + 1, 0.4, (a, b, c) -> B.QUARTZ);
                if (k < 7) limb(s, q * (15.5 - 4 * t), y + 4, zz + 2, 1.5, q * (15 - 4 * t), y + 4 + top * 0.75, zz + 2, 0.4, (a, b, c) -> B.QUARTZ);
            }
        }
    }

    private static B step(int x, int y, int z) {
        double w = n3(x / 8.0, y / 8.0, z / 8.0, 5130);
        return w > 0.3 ? B.GILDED : Arch.dark(x, y, z);
    }

    private static void temple(Store s, Isle isle) {
        for (int z = 40; z <= 140; z++) for (int x = -8; x <= 8; x++) {
            if (isle.top(x, z) < 0 || isle.n(x, z) > 0.98) continue;
            isle.level(x, z, x, z, G, B.PBRICK);
            s.set(x, G, z, Math.abs(x) == 8 ? B.POLBLACK : Math.abs(x) == 6 ? B.GOLD : Arch.dark(x, G, z));
        }
        int half = 42, y = G;
        int[] rise = {9, 9, 8, 8, 7};
        for (int k = 0; k < rise.length; k++) {
            int h = half - k * 7;
            for (int q = 1; q <= rise[k]; q++) for (int x = -h; x <= h; x++) for (int z = -h; z <= h; z++) {
                int m = Math.max(Math.abs(x), Math.abs(z));
                if (m < h - 8 && k > 0 && q < rise[k]) {
                    s.set(x, y + q, z, B.BLACKSTONE);
                    continue;
                }
                B b = step(x, y + q, z);
                if (q == rise[k]) b = m == h ? B.POLBLACK : (x + z & 7) == 0 ? B.GILDED : B.PBRICK;
                if (m == h && q >= 3 && q <= rise[k] - 2) {
                    int u = Math.floorMod(Math.abs(x) == h ? z : x, 10);
                    if (u < 5) b = (u + q & 1) == 0 && u != 2 ? B.GOLD : u == 2 ? B.SHROOM : B.CHISEL;
                }
                s.set(x, y + q, z, b);
            }
            for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) {
                int cx = a * (h - 2), cz = b * (h - 2);
                Arch.brazier(s, cx, y + rise[k], cz, 2, k % 2 == 1, B.CHISEL);
            }
            y += rise[k];
        }
        int top = y;                                 // G + 41
        // one long stair in front
        for (int k = 0; k <= top - G; k++) {
            int z = 42 + 8 - k;
            int py = G + k;
            for (int x = -7; x <= 7; x++) {
                for (int c = 1; c <= 5; c++) if (Math.abs(x) < 6) s.set(x, py + c, z, B.AIR);
                for (int c = py - 1; c > Math.max(G, py - 10); c--) s.set(x, c, z, step(x, c, z));
                s.set(x, py, z, Math.abs(x) >= 6 ? B.GOLD : k == 0 ? B.PBRICK : B.PBSTAIR_N);
                if (Math.abs(x) >= 6 && k > 0) s.set(x, py + 1, z, B.POLBLACK);
            }
        }
        // shrine on top: columns, a golden roof and a beam of light
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) for (int q = 0; q < 2; q++) {
            int cx = a * (q == 0 ? 11 : 5), cz = b * (q == 0 ? 5 : 11);
            Arch.prism(s, cx, cz, 1.8, top + 1, top + 14, (x, yy, z) -> yy == top + 7 ? B.GOLD : B.PBASALT);
        }
        for (int k = 0; k < 8; k++) {
            int h = 14 - k * 2;
            box(s, -h, top + 15 + k, -h, h, top + 15 + k, h, (x, yy, z) -> {
                int m = Math.max(Math.abs(x), Math.abs(z));
                if (m < 3) return B.AIR;
                return m == h ? B.GOLD : B.PBRICK;
            });
        }
        for (int q = 1; q <= 3; q++) box(s, -4 + q, top + q, -4 + q, 4 - q, top + q, 4 - q, q == 3 ? B.CRYING : B.POLBLACK);
        for (int yy = top + 4; yy <= 246; yy++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            boolean mid = x == 0 && z == 0;
            if (Math.abs(x) + Math.abs(z) < 2) s.set(x, yy, z, mid ? B.SEA : B.LGLASS);
        }
        for (int a = -1; a <= 1; a += 2) {
            s.set(a * 8, top + 1, 0, a > 0 ? B.CHEST_W : B.CHEST_E);
            s.set(0, top + 1, a * 8, a > 0 ? B.CHEST_N : B.CHEST_S);
        }
        vault(s);
    }

    /** The gold vault inside the lowest step, entered from the east and the west. */
    private static void vault(Store s) {
        box(s, -20, G + 1, -20, 20, G + 11, 20, (x, y, z) -> B.PBRICK);
        box(s, -18, G + 1, -18, 18, G + 9, 18, B.AIR);
        for (int side = -1; side <= 1; side += 2) {
            for (int x = 18; x <= 43; x++) for (int z = -3; z <= 3; z++) for (int h = 1; h <= 6; h++) if (Arch.gothic(z, h - 1, 2.6, 6)) s.set(side * x, G + h, z, B.AIR);
            for (int h = 1; h <= 8; h++) for (int z = -4; z <= 4; z++) if (!Arch.gothic(z, h - 1, 2.6, 6)) s.set(side * 42, G + h, z, B.GOLD);
        }
        for (int x = -18; x <= 18; x++) for (int z = -18; z <= 18; z++) {
            s.set(x, G, z, (Math.floorDiv(x, 2) + Math.floorDiv(z, 2) & 1) == 0 ? B.POLBLACK : B.GILDED);
            double r = Math.hypot(x, z);
            double h = 4.5 * (1 - r / 8.5) + 1.2 * n2(x / 3.0, z / 3.0, 5140);
            for (int q = 1; q <= h; q++) s.set(x, G + q, z, rand(x, q, z, 5141) < 0.12 ? B.GOLD : rand(x, q, z, 5142) < 0.6 ? B.GILDED : B.RAWGOLD);
        }
        s.set(0, G + 5, 0, B.DEBRIS);
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) {
            box(s, a * 12 - 1, G + 1, b * 12 - 1, a * 12 + 1, G + 9, b * 12 + 1, (x, y, z) -> y == G + 5 ? B.SHROOM : B.PBASALT);
            s.set(a * 16, G + 1, b * 16, b > 0 ? B.CHEST_N : B.CHEST_S);
            Arch.lamp(s, a * 6, G + 9, b * 6, 3, B.LANTERN);
        }
        s.set(0, G + 1, -15, B.CHISEL);
        s.set(0, G + 2, -15, B.SPAWN_BLAZE);
        s.set(0, G + 1, 15, B.CHISEL);
        s.set(0, G + 2, 15, B.SPAWN_BLAZE);
    }

    private static void ruins(Store s, Isle isle) {
        for (int k = 0; k < 46; k++) {
            double a = rand(k, 1, 0, 5150) * 6.283, r = 56 + 62 * rand(k, 2, 0, 5150);
            int x = (int) (r * Math.cos(a)), z = (int) (r * Math.sin(a)), t = isle.top(x, z);
            if (t < 0 || isle.n(x, z) > 0.92 || Math.abs(x) < 26 && z > 0) continue;
            int kind = k % 4;
            if (kind == 0) {                          // broken column
                int h = 6 + (int) (16 * rand(k, 3, 0, 5150));
                box(s, x - 3, t - 2, z - 3, x + 3, t + 1, z + 3, Arch::dark);
                Arch.prism(s, x, z, 2.2, t + 2, t + h, (p, y, q) -> y > t + h - 4 * rand(p, 0, q, 5151) ? null : y % 6 == 0 ? B.GILDED : B.PBASALT);
            } else if (kind == 1) {                   // soul fire pit
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (dx * dx + dz * dz < 6 && isle.top(x + dx, z + dz) > 0) {
                    int y = isle.top(x + dx, z + dz);
                    s.set(x + dx, y, z + dz, B.SOULSOIL);
                    s.set(x + dx, y + 1, z + dz, B.SOULFIRE);
                }
            } else {                                  // half buried old bones
                double b = rand(k, 4, 0, 5150) * 6.283, h = 6 + 9 * rand(k, 5, 0, 5150);
                for (int q = 0; q < 4; q++) {
                    double ox = x + q * 4 * Math.cos(b), oz = z + q * 4 * Math.sin(b);
                    tube(s, curve(new double[][]{{ox, t - 3, oz, 1.4}, {ox - Math.sin(b) * h * 0.4, t + h * 0.7, oz + Math.cos(b) * h * 0.4, 1.1}, {ox - Math.sin(b) * h * 0.1, t + h, oz + Math.cos(b) * h * 0.1, 0.5}}), Wyrm::bone);
                }
            }
        }
    }
}
