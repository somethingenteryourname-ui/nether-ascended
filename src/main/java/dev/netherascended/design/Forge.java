package dev.netherascended.design;

import static dev.netherascended.design.Noise.*;
import static dev.netherascended.design.Shapes.*;

/** A giant's smithy: an armoured hand comes out of the roof and holds a hammer over a glowing sword on the anvil. */
final class Forge {
    private Forge() {}

    private static final int G = Isle.GROUND;

    static void build(Store s) {
        Isle isle = Isle.make(s, 126, 4100, (x, z, r, n) -> {
            double k = smooth(84, 106, r);
            return k * 11 * ridged(x / 36.0, z / 36.0, 4101, 2);
        }, (x, z, d, r, n) -> {
            if (d > 1) return B.BASALT;
            double p = fbm2(x / 14.0, z / 14.0, 4102, 2);
            return p > 0.18 ? B.SBASALT : p < -0.2 ? B.MAGMA : p < -0.1 ? B.BLACKSTONE : B.BASALT;
        }, B.BASALT, B.BLACKSTONE, B.SBASALT, B.MAGMA, B.SHROOM);

        floor(s, isle);
        moat(s, isle);
        anvil(s);
        blade(s);
        hammer(s);
        furnaces(s);
        chains(s, isle);
        gate(s, isle);
        isle.underLights(60, 4190, B.LANTERN);
    }

    private static B iron(int x, int y, int z) {
        double p = rand(x, y, z, 4110), w = n3(x / 7.0, y / 7.0, z / 7.0, 4111);
        return w > 0.25 ? B.TUFF : p < 0.10 ? B.POLBLACK : p < 0.5 ? B.PDEEP : B.DTILE;
    }

    private static B brass(int x, int y, int z) {
        return rand(x, y, z, 4112) < 0.25 ? B.RAWGOLD : B.GOLD;
    }

    private static void floor(Store s, Isle isle) {
        for (int z = -96; z <= 96; z++) for (int x = -96; x <= 96; x++) {
            double r = Arch.oct(x, z);
            if (r > 90 || isle.n(x, z) > 0.94) continue;
            isle.level(x, z, x, z, G, B.PBRICK);
            B b = Arch.dark(x, G, z);
            if (Math.floorMod(x, 14) == 0 || Math.floorMod(z, 14) == 0) b = B.POLBLACK;
            if (Math.floorMod(x, 14) == 0 && Math.floorMod(z, 14) == 0) b = B.GILDED;
            if (r > 87) b = B.CHISEL;
            s.set(x, G, z, b);
        }
    }

    private static void channel(Store s, int x, int z) {
        s.set(x, G, z, B.LAVA);
        s.set(x, G - 1, z, B.LAVA);
        s.set(x, G - 2, z, B.MAGMA);
    }

    private static void moat(Store s, Isle isle) {
        for (int z = -96; z <= 96; z++) for (int x = -96; x <= 96; x++) {
            double r = Arch.oct(x, z);
            boolean ring = r > 48 && r < 54;
            boolean arm = (Math.abs(x - z) < 4 || Math.abs(x + z) < 4) && r >= 53 && r < 60;
            boolean bridge = Math.abs(x) < 6 || Math.abs(z) < 6;
            if (ring && bridge) {
                s.set(x, G, z, B.PBRICK);
                if (Math.abs(x) == 5 || Math.abs(z) == 5) s.set(x, G + 1, z, B.PBRICK);
                continue;
            }
            if (ring || arm) channel(s, x, z);
            else if (r >= 47 && r <= 48 || r >= 54 && r < 55 && !arm) s.set(x, G + (bridge ? 0 : 1), z, B.POLBLACK);
        }
        isle.river(new double[][]{{-84, G, 0, 1}, {-100, G, 6, 1}, {-150, G, 14, 1}}, 3.5, B.BLACKSTONE);
        isle.river(new double[][]{{84, G, 0, 1}, {100, G, -6, 1}, {150, G, -10, 1}}, 3.5, B.BLACKSTONE);
        for (int side = -1; side <= 1; side += 2) for (int x = 60; x <= 84; x++) for (int z = -3; z <= 3; z++) channel(s, side * x, z);
        for (int side = -1; side <= 1; side += 2) for (int x = 59; x <= 84; x++) for (int q = -4; q <= 4; q += 8) s.set(side * x, G + 1, q, B.POLBLACK);
    }

    /** The anvil lies along x; its horn points west. */
    private static void anvil(Store s) {
        int y = G + 1;
        for (int k = 0; k < 6; k++) box(s, -36 + k, y + k, -22 + k, 36 - k, y + k, 22 - k, k == 5 ? (a, b, c) -> B.POLBLACK : Arch::dark);
        y += 6;
        for (int h = 0; h <= 36; h++) {
            double t = h / 36.0;
            // wide foot, thin waist, wide face
            double hx, hz;
            if (t < 0.18) {
                hx = 27 - 20 * t;
                hz = 15 - 14 * t;
            } else if (t < 0.55) {
                double q = Math.abs(t - 0.38) / 0.2;
                hx = 14 + 6 * q * q;
                hz = 7.5 + 3 * q * q;
            } else {
                double q = smooth(0.55, 0.70, t);
                hx = 17 + 9 * q;
                hz = 9.5 + 3.5 * q;
            }
            for (int x = (int) -hx; x <= hx; x++) for (int z = (int) -hz; z <= hz; z++) s.set(x, y + h, z, h == 36 ? B.PDEEP : h == 26 || h == 6 ? B.GILDED : iron(x, y + h, z));
        }
        // horn and heel
        for (int q = 0; q <= 26; q++) {
            double t = q / 26.0, r = 12.5 * Math.sqrt(1 - t * t * 0.98);
            for (int a = -13; a <= 13; a++) for (int b = -13; b <= 0; b++) if (Math.hypot(a, b * 1.0) <= r) s.set(-26 - q, y + 36 + b, a, iron(-26 - q, y + 36 + b, a));
        }
        box(s, 26, y + 27, -11, 36, y + 36, 11, Forge::iron);
        box(s, 30, y + 34, -3, 33, y + 36, 3, B.AIR);
        // rune of light on both sides
        for (int side = -1; side <= 1; side += 2) for (int u = -9; u <= 9; u++) for (int v = -5; v <= 5; v++) {
            double r = Math.hypot(u, v * 1.7);
            if (Math.abs(r - 8) < 0.8 || Math.abs(u) == Math.abs(v) && r < 8) s.set(u, y + 31, side * 13, B.SHROOM);
            if (Math.abs(r - 8) < 0.8 || Math.abs(u) == Math.abs(v) && r < 8) s.set(u, Math.min(y + 35, y + 31 + v), side * 13, B.SHROOM);
        }
    }

    /** The sword being made, white hot where the hammer falls. */
    private static void blade(Store s) {
        int y = G + 44;
        for (int x = -58; x <= 34; x++) {
            double w = x < -44 ? 6.0 * (x + 58) / 14.0 : 6;
            for (int z = -6; z <= 6; z++) {
                if (Math.abs(z) > w) continue;
                double heat = Math.abs(x + 4) + 1.5 * Math.abs(z) + 7 * n2(x / 5.0, z / 5.0, 4120);
                B b = heat < 13 ? B.OCHRE : heat < 25 ? B.GLOW : heat < 38 ? B.SHROOM : heat < 48 ? B.MAGMA : iron(x, y, z);
                s.set(x, y, z, b);
                if (Math.abs(z) < 2) s.set(x, y + 1, z, heat < 30 ? B.OCHRE : heat < 42 ? B.ORANGE : heat < 50 ? B.MAGMA : B.PDEEP);
            }
        }
        // tang, guard and grip hang over the heel
        box(s, 35, y - 1, -14, 38, y + 2, 14, Forge::brass);
        for (int side = -1; side <= 1; side += 2) limb(s, 36, y, side * 14, 2.4, 31, y, side * 20, 0.8, Forge::brass);
        limb(s, 38, y, 0, 2.6, 60, y, 0, 2.4, (a, b, c) -> Math.floorMod(a + b, 4) < 2 ? B.CSTEM : B.BLACK);
        ellipsoid(s, 63, y, 0, 5, 5, 5, (a, b, c) -> Math.floorMod(a + b + c, 4) == 0 ? B.GOLD : B.CRYING);
        // it rests on a stand
        for (int side = -1; side <= 1; side += 2) limb(s, 48, y - 3, 0, 1.6, 48, G, side * 13, 2.4, Forge::iron);
        // sparks
        for (int k = 0; k < 150; k++) {
            double a = rand(k, 1, 0, 4121) * 6.283, d = 9 + 30 * rand(k, 2, 0, 4121), h = 2 + 13 * rand(k, 3, 0, 4121) - d * d * 0.012;
            if (h > -8) s.set((int) (-4 + d * Math.cos(a)), (int) (y + 3 + h), (int) (d * Math.sin(a)), k % 3 == 0 ? B.GLOW : k % 3 == 1 ? B.SHROOM : B.MAGMA);
        }
    }

    private static void hammer(Store s) {
        int hx = -4;
        double y0 = G + 58;
        // head: a block with bevelled ends, standing upright over the blade
        for (int y = 0; y <= 36; y++) {
            double t = Math.min(y, 36 - y), r = t < 4 ? 10 + t : t < 9 ? 14 : 12.4;
            Arch.prism(s, hx, 0, r, (int) y0 + y, (int) y0 + y, (a, b, c) -> t == 4 || t == 8 ? brass(a, b, c) : b < y0 + 2 ? B.SHROOM : iron(a, b, c));
        }
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            limb(s, hx + 12 * Math.cos(a), y0 + 12, 12 * Math.sin(a), 1.2, hx + 12 * Math.cos(a), y0 + 24, 12 * Math.sin(a), 1.2, (p, q, r) -> B.SHROOM);
        }
        // shaft to the east, slightly rising
        limb(s, hx + 10, y0 + 18, 0, 4, hx + 74, y0 + 30, 0, 3.4, (a, b, c) -> Math.floorMod(a, 9) == 0 ? B.GOLD : rand(a, b, c, 4122) < 0.8 ? B.CSTEM : B.CSTRIP);
        ellipsoid(s, hx + 77, y0 + 31, 0, 6, 6, 6, Forge::brass);
        // the gauntlet round the shaft
        double gx = hx + 52, gy = y0 + 26;
        ellipsoid(s, gx, gy + 7, 0, 12, 7, 11, Forge::iron);
        for (int k = 0; k < 4; k++) {
            double fx = gx - 9 + k * 6;
            tube(s, curve(new double[][]{{fx, gy + 9, 7, 3.2}, {fx, gy + 2, 11, 3.1}, {fx, gy - 6, 8, 2.9}, {fx, gy - 8, 1, 2.4}}), Forge::iron);
            ellipsoid(s, fx, gy + 5, 11.5, 2.4, 2.4, 2.6, Forge::brass);
        }
        tube(s, curve(new double[][]{{gx - 6, gy + 8, -8, 3.6}, {gx - 9, gy, -9.5, 3.3}, {gx - 6, gy - 6, -5, 2.6}}), Forge::iron);
        // forearm up into the roof
        double[][] arm = {{gx, gy + 11, 0, 8.5}, {gx + 6, gy + 26, 0, 10}, {gx + 15, gy + 46, 0, 14}, {gx + 24, gy + 70, 0, 18}};
        tube(s, curve(arm), (a, b, c) -> {
            if (b > 246) return null;
            double q = Math.abs(n3(a / 9.0, b / 12.0, c / 9.0, 4123));
            if (q < 0.035) return B.SHROOM;
            return Math.floorMod((int) (b - gy), 13) == 0 ? brass(a, b, c) : iron(a, b, c);
        });
        for (int k = 0; k < 3; k++) {
            double t = 0.25 + k * 0.25, ax = gx + 24 * t, ay = gy + 11 + 59 * t;
            limb(s, ax, ay, 9 + 7 * t, 3.4, ax - 4, ay + 13, 19 + 9 * t, 0.5, (a, b, c) -> b > 246 ? null : B.BASALT);
            limb(s, ax, ay, -9 - 7 * t, 3.4, ax - 4, ay + 13, -19 - 9 * t, 0.5, (a, b, c) -> b > 246 ? null : B.BASALT);
        }
    }

    /** Four furnace towers with fiery faces that look at the anvil. */
    private static void furnaces(Store s) {
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
            int cx = sx * 62, cz = sz * 62;
            if (Math.hypot(cx, cz) > 100) continue;
            int top = G + 58;
            for (int y = G + 1; y <= top; y++) {
                double t = (y - G) / 58.0, r = 17 - 5 * t + (y - G < 5 ? 2 : 0) + (y > top - 3 ? 2 : 0);
                int yy = y;
                Arch.shell(s, cx, cz, r, 3.4, y, y, (a, b, c) -> (yy - G) % 14 == 0 ? B.GILDED : Arch.brick(a, b, c));
            }
            // fire inside and a pool at the bottom
            Arch.prism(s, cx, cz, 13, G + 1, G + 2, (a, b, c) -> B.LAVA);
            Arch.prism(s, cx, cz, 10, G + 28, G + 28, (a, b, c) -> B.NBRICK);
            Arch.prism(s, cx, cz, 8, top - 2, top - 2, (a, b, c) -> B.NBRICK);
            Arch.prism(s, cx, cz, 8, top - 1, top - 1, (a, b, c) -> B.LAVA);
            // chimneys
            for (int k = 0; k < 4; k++) {
                double a = Math.PI / 4 + k * Math.PI / 2;
                double px = cx + 9 * Math.cos(a), pz = cz + 9 * Math.sin(a);
                int h = 22 + 9 * (k % 3);
                Arch.prism(s, px, pz, 3.4, top - 2, top + h, (p, q, r) -> Math.floorMod(q, 8) == 0 ? B.POLBLACK : Arch.brick(p, q, r));
                Arch.prism(s, px, pz, 2, top + h - 1, top + h, (p, q, r) -> q == top + h ? B.LAVA : B.MAGMA);
                Arch.shell(s, px, pz, 4.4, 1.6, top + h + 1, top + h + 1, (p, q, r) -> B.POLBLACK);
            }
            face(s, cx, cz, -sx, -sz);
        }
    }

    /** Eyes and a mouth cut into the tower on the side of the anvil. */
    private static void face(Store s, int cx, int cz, int dx, int dz) {
        double ux = dx * 0.7071, uz = dz * 0.7071;
        for (int u = -12; u <= 12; u++) for (int v = 0; v <= 46; v++) for (int d = 6; d <= 21; d++) {
            int x = (int) Math.round(cx + ux * d - uz * u), z = (int) Math.round(cz + uz * d + ux * u), y = G + 1 + v;
            double au = Math.abs(u);
            boolean mouth = v >= 2 && v <= 15 - au * 0.35 && au <= 8;
            boolean tooth = mouth && v > 10 - au * 0.35 && u % 3 == 0;
            boolean eye = v >= 27 + au * 0.5 && v <= 34 + au * 0.25 && au >= 2.5 && au <= 8;
            if (tooth) {
                if (s.solid(x, y, z)) s.set(x, y, z, B.QUARTZ);
            } else if (mouth) {
                s.set(x, y, z, v == 2 && d < 14 ? B.LAVA : d == 6 ? B.SHROOM : B.AIR);
            } else if (eye && s.solid(x, y, z)) s.set(x, y, z, d > 12 ? B.OGLASS : B.SHROOM);
        }
        // brow
        for (int u = -10; u <= 10; u++) for (int d = 13; d <= 17; d++) {
            int x = (int) Math.round(cx + ux * d - uz * u), z = (int) Math.round(cz + uz * d + ux * u);
            for (int q = 0; q < 3; q++) s.set(x, (int) (G + 34 + Math.abs(u) * 0.5) + q, z, B.POLBLACK);
        }
    }

    private static void chains(Store s, Isle isle) {
        int[][] at = {{0, 100}, {0, -100}, {-100, 34}, {100, -34}, {-62, -96}, {66, 96}};
        for (int[] p : at) {
            int t = isle.top(p[0], p[1]);
            if (t < 0) continue;
            for (int k = 0; k < 7; k++) Arch.prism(s, p[0], p[1], 11 - k, t - 3 + k, t - 3 + k, Arch::dark);
            Arch.chain(s, p[0], p[1], t + 2, 246, 5.4, (x, y, z) -> n3(x / 9.0, y / 9.0, z / 9.0, 4130) > 0.3 ? B.TUFF : iron(x, y, z));
        }
    }

    private static void gate(Store s, Isle isle) {
        // the workshop shed south of the anvil: racks, chests and the smith's desk
        for (int side = -1; side <= 1; side += 2) {
            int cx = side * 24, cz = 74;
            box(s, cx - 10, G + 1, cz - 7, cx + 10, G + 10, cz + 7, Arch::brick);
            box(s, cx - 9, G + 1, cz - 6, cx + 9, G + 9, cz + 6, B.AIR);
            box(s, cx - 2, G + 1, cz - 7, cx + 2, G + 5, cz - 7, B.AIR);
            for (int x = -8; x <= 8; x += 8) if (x != 0) box(s, cx + x - 1, G + 3, cz - 7, cx + x + 1, G + 6, cz - 7, B.OGLASS);
            for (int k = 0; k <= 8; k++) for (int x = -12; x <= 12; x++) for (int q = -1; q <= 1; q += 2) {
                s.set(cx + x, G + 10 + k, cz + q * (9 - k), q > 0 ? B.RBSTAIR_N : B.RBSTAIR_S);
                if (Math.abs(x) <= 10 && k < 8) for (int z = -8 + k; z <= 8 - k; z++) if (Math.abs(x) == 10) s.set(cx + x, G + 10 + k, cz + z, B.NBRICK);
            }
            box(s, cx - 12, G + 19, cz, cx + 12, G + 19, cz, B.POLBLACK);
            Arch.lamp(s, cx, G + 17, cz, 9, B.LANTERN);
            for (int x : new int[]{-8, 8}) s.set(cx + x, G + 1, cz + 5, B.CHEST_N);
            s.set(cx, G + 1, cz + 6, B.LAVA);
            box(s, cx - 1, G + 1, cz + 6, cx - 1, G + 2, cz + 6, B.POLBLACK);
            box(s, cx + 1, G + 1, cz + 6, cx + 1, G + 2, cz + 6, B.POLBLACK);
            box(s, cx - 1, G + 1, cz + 5, cx + 1, G + 1, cz + 5, B.PBSLAB);
            s.set(cx, G + 2, cz + 6, B.POLBLACK);
        }
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4 + Math.PI / 8;
            Arch.brazier(s, (int) Math.round(43 * Math.cos(a)), G, (int) Math.round(43 * Math.sin(a)), 4, false, B.PBRICK);
        }
        // ingots under the anvil's steps
        for (int k = 0; k < 9; k++) {
            int x = 40 + k % 3, z = -30 - k / 3;
            s.set(x, G + 1, z, k % 2 == 0 ? B.GOLD : B.RAWGOLD);
        }
        s.set(41, G + 2, -31, B.CHEST_N);
        s.set(-41, G + 1, -31, B.DEBRIS);
        s.set(-42, G + 1, -31, B.DEBRIS);
        s.set(-41, G + 2, -31, B.CHEST_N);
    }
}
