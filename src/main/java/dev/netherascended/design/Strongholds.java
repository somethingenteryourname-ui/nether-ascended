package dev.netherascended.design;

import java.util.ArrayList;
import java.util.List;

import static dev.netherascended.design.Noise.*;
import static dev.netherascended.design.Shapes.*;

/**
 * What the mod builds onto the game's own fortresses and bastions. The rooms,
 * paths, spawners and chests stay as they are; this adds towers, roofs, arches
 * and walls around and above them. Lamps near the paths are soul lanterns and
 * windows start high up, so it stays dark enough for wither skeletons.
 */
public final class Strongholds {
    /** Kinds of fortress rooms. */
    public static final int BRIDGE = 1, CROSSING = 2, HALL = 3, CORRIDOR = 4, CORNER = 5, BALCONY = 6, BLAZE = 7, TURRET = 8, END = 9, OTHER = 0;

    public record Room(int kind, int x0, int y0, int z0, int x1, int y1, int z1) {
        boolean has(int x, int y, int z) {
            return x >= x0 && x <= x1 && y >= y0 && y <= y1 && z >= z0 && z <= z1;
        }

        boolean alongX() {
            return x1 - x0 > z1 - z0;
        }

        int cx() {
            return (x0 + x1) / 2;
        }

        int cz() {
            return (z0 + z1) / 2;
        }
    }

    /** Continue this block downwards until there is ground. */
    public record Down(int x, int y, int z, B block) {}

    public final Store store = new Store();
    public final List<Down> downs = new ArrayList<>();
    public final List<Room> rooms;
    private final int seed;

    private Strongholds(List<Room> rooms, int seed) {
        this.rooms = rooms;
        this.seed = seed;
    }

    /** 0: free, 1: only into empty space (under a bridge), 2: leave alone */
    public int guard(int x, int y, int z) {
        int g = 0;
        for (Room r : rooms) {
            if (!r.has(x, y, z)) continue;
            if (r.kind == CROSSING && (x - r.x0 < 7 || r.x1 - x < 7) && (z - r.z0 < 7 || r.z1 - z < 7)) continue;
            if ((r.kind == BRIDGE || r.kind == CROSSING) && y <= r.y0 + 2) g = Math.max(g, 1);
            else return 2;
        }
        return g;
    }

    // ---------------------------------------------------------------- fortress

    public static Strongholds fortress(List<Room> rooms, int seed) {
        Strongholds f = new Strongholds(rooms, seed);
        for (Room r : rooms) {
            int q = hash(r.x0, r.y0, r.z0, seed);
            switch (r.kind) {
                case BRIDGE -> f.bridge(r, q);
                case CROSSING -> f.crossing(r, q);
                case HALL -> f.hall(r, q);
                case CORRIDOR -> f.roof(r);
                case CORNER -> f.cap(r, 9);
                case BALCONY -> f.balcony(r);
                case BLAZE -> f.claws(r);
                case TURRET -> f.turret(r, q);
                case END -> f.end(r);
                default -> { }
            }
        }
        return f;
    }

    private static B brick(int x, int y, int z) {
        return Arch.brick(x, y, z);
    }

    private static B tile(int x, int y, int z) {
        double p = n3(x / 4.0, y / 4.0, z / 4.0, 6101);
        return p > 0.1 ? B.WART : p < -0.35 ? B.REDTERRA : B.RBRICK;
    }

    /** One stair of a roof that rises in the direction (dx, dz). */
    private static B slope(int dx, int dz) {
        return dx > 0 ? B.RBSTAIR_E : dx < 0 ? B.RBSTAIR_W : dz > 0 ? B.RBSTAIR_S : B.RBSTAIR_N;
    }

    private void set(boolean alongX, int l, int y, int w, B b) {
        if (alongX) store.set(l, y, w, b);
        else store.set(w, y, l, b);
    }

    private void down(boolean alongX, int l, int y, int w, B b) {
        if (alongX) downs.add(new Down(l, y, w, b));
        else downs.add(new Down(w, y, l, b));
    }

    /** An arched viaduct with ribs over the path. */
    private void bridge(Room r, int q) {
        boolean ax = r.alongX();
        int l0 = ax ? r.x0 : r.z0, l1 = ax ? r.x1 : r.z1, w0 = ax ? r.z0 : r.x0, w1 = ax ? r.z1 : r.x1;
        double mid = (l0 + l1) / 2.0, half = (l1 - l0) / 2.0;
        for (int l = l0; l <= l1; l++) {
            double t = Math.abs(l - mid) / half;
            int depth = (int) (15 * (1 - Math.sqrt(Math.max(0, 1 - t * t * 0.985))));
            for (int w = w0 - 1; w <= w1 + 1; w++) {
                boolean rim = w < w0 || w > w1;
                for (int y = r.y0 + 2; y >= r.y0 + 1 - depth; y--) set(ax, l, y, w, y == r.y0 + 1 - depth ? B.RBRICK : brick(l, y, w));
                if (rim) {
                    for (int y = r.y0 + 3; y <= r.y0 + 4; y++) set(ax, l, y, w, y == r.y0 + 4 ? B.CHNBRICK : brick(l, y, w));
                    set(ax, l, r.y0 + 5, w, Math.floorMod(l, 2) == 0 ? B.NBRICK : B.NBSLAB);
                }
            }
        }
        for (int k = -1; k <= 1; k++) {
            int l = (int) Math.round(mid) + k * 6;
            for (int side = 0; side <= 1; side++) {
                int w = side == 0 ? w0 - 1 : w1 + 1, out = side == 0 ? -1 : 1;
                for (int y = r.y0 + 1; y <= r.y0 + 11; y++) set(ax, l, y, w, y == r.y0 + 8 ? B.CHNBRICK : B.NBRICK);
                for (int y = r.y0; y <= r.y0 + 6; y++) set(ax, l, y, w + out, y == r.y0 ? B.NBFENCE : brick(l, y, w));
                set(ax, l, r.y0 + 7, w + out, B.NBFENCE);
                set(ax, l, r.y0 + 8, w + out, B.SLANTERN_S);
            }
            // the rib
            double wm = (w0 + w1) / 2.0, hw = (w1 - w0) / 2.0 + 1;
            for (double a = 0; a <= Math.PI; a += 0.06) {
                int w = (int) Math.round(wm + hw * Math.cos(a)), y = (int) Math.round(r.y0 + 11 + 5.4 * Math.pow(Math.sin(a), 0.8));
                set(ax, l, y, w, B.RBRICK);
                set(ax, l, y + 1, w, B.NBRICK);
            }
            int wc = (int) Math.round(wm);
            for (int y = 1; y <= 5; y++) set(ax, l, r.y0 + 17 + y, wc, y < 3 ? B.NBRICK : B.NBFENCE);
            if (k == 0) {
                set(ax, l, r.y0 + 15, wc, B.CHAIN);
                set(ax, l, r.y0 + 14, wc, B.CHAIN);
                set(ax, l, r.y0 + 13, wc, B.SLANTERN);
            }
        }
        // a lamp under the middle of the arch
        int l = (int) Math.round(mid), w = (w0 + w1) / 2, len = 4 + Math.floorMod(q, 9);
        for (int y = 0; y < len; y++) set(ax, l, r.y0 - 1 - y, w, B.CHAIN);
        set(ax, l, r.y0 - 1 - len, w, B.LANTERN);
    }

    /** A round tower with lit windows and a pointed roof; its foot goes down to the ground. */
    private void tower(double cx, double cz, double r, int y0, int h, int roof) {
        int top = y0 + h;
        Arch.prism(store, cx, cz, r, y0, top, (x, y, z) -> {
            double d = Arch.oct(x - cx, z - cz);
            int v = y - y0;
            if (v % 11 == 10) return v > 20 && d > r - 0.9 && Math.floorMod(x + z, 3) == 0 ? B.SHROOM : B.CHNBRICK;
            boolean slit = (Math.abs(x - cx) < 0.6 || Math.abs(z - cz) < 0.6) && v > 13 && v % 11 >= 4 && v % 11 <= 7;
            if (slit) return d > r - 0.9 ? B.OGLASS : d > r - 1.9 ? B.SHROOM : B.NBRICK;
            return brick(x, y, z);
        });
        for (int z = (int) Math.floor(cz - r); z <= cz + r; z++) for (int x = (int) Math.floor(cx - r); x <= cx + r; x++)
            if (Arch.oct(x - cx, z - cz) <= r) downs.add(new Down(x, y0 - 1, z, B.NBRICK));
        Arch.prism(store, cx, cz, r + 1, top + 1, top + 2, (x, y, z) -> y == top + 1 ? B.NBRICK : B.CHNBRICK);
        int ir = (int) Math.ceil(r + 1);
        for (int d = -ir; d <= ir; d++) for (int e = -ir; e <= ir; e++) {
            double o = Arch.oct(d, e);
            if (o <= r + 1 && o > r && (d + e & 1) == 0) store.set((int) Math.round(cx) + d, top + 3, (int) Math.round(cz) + e, B.NBRICK);
        }
        Arch.spire(store, cx, cz, r + 0.2, top + 3, roof, Strongholds::tile, B.NBRICK, B.LANTERN_S);
    }

    /** Four towers in the corners of the crossing hold a tall spire over its middle. */
    private void crossing(Room r, int q) {
        int cx = r.cx(), cz = r.cz(), base = r.y0;
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) {
            int h = 26 + Math.floorMod(q + a * 3 + b * 5, 3) * 5;
            tower(cx + a * 6.0, cz + b * 6.0, 3.1, base, h, 17);
            for (double t = 0; t <= 1; t += 0.02) {
                double w = 6 - 5 * t, y = base + 17 + 9 * Math.sin(t * Math.PI / 2);
                int x = (int) Math.round(cx + a * w), z = (int) Math.round(cz + b * w), yy = (int) Math.round(y);
                for (int c = 0; c < 3; c++) store.set(x, yy + c, z, c == 1 ? B.CHNBRICK : B.RBRICK);
                store.set(x + a, yy + 1, z, B.NBRICK);
            }
        }
        Arch.shell(store, cx, cz, 4.4, 1.2, base + 27, base + 37, (x, y, z) -> Math.abs(x - cx) < 2 || Math.abs(z - cz) < 2 ? y > base + 29 && y < base + 35 ? B.OGLASS : B.NBRICK : brick(x, y, z));
        Arch.prism(store, cx, cz, 4.4, base + 27, base + 27, (x, y, z) -> x == cx && z == cz ? B.NBRICK : B.RBRICK);
        Arch.prism(store, cx, cz, 1.2, base + 28, base + 34, (x, y, z) -> B.SHROOM);
        Arch.prism(store, cx, cz, 5.4, base + 38, base + 38, (x, y, z) -> B.CHNBRICK);
        Arch.spire(store, cx, cz, 4.8, base + 39, 27, Strongholds::tile, B.NBRICK, B.LANTERN_S);
        // a great lamp over the path
        for (int y = 0; y < 8; y++) store.set(cx, base + 26 - y, cz, B.CHAIN);
        ellipsoid(store, cx, base + 16, cz, 1.6, 2.3, 1.6, (x, y, z) -> Math.abs(x - cx) + Math.abs(z - cz) == 0 ? B.GLOW : B.OGLASS);
    }

    /** The big halls become keeps: buttressed corners, a battlement storey and a high roof. */
    private void hall(Room r, int q) {
        int y = r.y1 + 1;
        int[] xs = {r.x0 - 2, r.x1 + 2}, zs = {r.z0 - 2, r.z1 + 2};
        for (int x : xs) for (int z : zs) tower(x, z, 2.4, r.y0, r.y1 - r.y0 + 14 + Math.floorMod(q + x, 4), 15);
        int x0 = r.x0 - 1, x1 = r.x1 + 1, z0 = r.z0 - 1, z1 = r.z1 + 1;
        for (int h = 0; h <= 11; h++) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean wall = x == x0 || x == x1 || z == z0 || z == z1;
            if (!wall) {
                store.set(x, y + h, z, h == 0 ? B.NBRICK : B.AIR);
                continue;
            }
            int u = x == x0 || x == x1 ? z - (z0 + z1) / 2 : x - (x0 + x1) / 2;
            int m = Math.abs(u) <= 1 ? 9 : Math.abs(Math.abs(u) - 4);
            boolean window = m <= 1 && h >= 3 && h <= 8 - m;
            store.set(x, y + h, z, h == 0 || h == 10 ? B.CHNBRICK : window ? B.OGLASS : h == 11 ? (u & 1) == 0 ? B.NBRICK : B.RBRICK : brick(x, y + h, z));
        }
        // fire in the attic makes the windows glow
        int cx = r.cx(), cz = r.cz();
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) store.set(cx + a * 4, y + 5, cz + b * 4, B.SHROOM);
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) for (int h = 1; h < 5; h++) store.set(cx + a * 4, y + h, cz + b * 4, B.NBRICK);
        // steep four sided roof
        int half = (x1 - x0) / 2 + 1;
        for (int k = 0; k <= half; k++) {
            int e = half - k;
            for (int c = 0; c < 2; c++) for (int d = -e; d <= e; d++) for (int s = -1; s <= 1; s += 2) {
                int yy = y + 12 + k * 2 + c;
                store.set(cx + s * e, yy, cz + d, Math.abs(d) == e ? B.NBRICK : tile(cx + s * e, yy, cz + d));
                store.set(cx + d, yy, cz + s * e, Math.abs(d) == e ? B.NBRICK : tile(cx + d, yy, cz + s * e));
            }
        }
        int peak = y + 13 + half * 2;
        Arch.spire(store, cx, cz, 2.6, peak - 4, 18, (a, b, c) -> B.NBRICK, B.GILDED, B.LANTERN_S);
        for (int s = -1; s <= 1; s += 2) {                 // banners on two sides
            for (int h = 0; h < 9; h++) for (int d = -1; d <= 1; d++) if (h < 7 + (d == 0 ? 1 : 0)) store.set(cx + d, y + 9 - h, cz + s * (half + 0), d == 0 && h % 3 == 1 ? B.GOLD : B.RED);
        }
    }

    private void roof(Room r) {
        cap(r, 0);
    }

    /** Roofs for the small passages. With a height it also gets a little spire. */
    private void cap(Room r, int spire) {
        int cx = r.cx(), cz = r.cz(), half = Math.max(r.x1 - r.x0, r.z1 - r.z0) / 2 + 1;
        for (int k = 0; k <= half; k++) {
            int e = half - k, y = r.y1 + 1 + k;
            for (int d = -e; d <= e; d++) {
                store.set(cx + e, y, cz + d, slope(-1, 0));
                store.set(cx - e, y, cz + d, slope(1, 0));
                store.set(cx + d, y, cz + e, slope(0, -1));
                store.set(cx + d, y, cz - e, slope(0, 1));
            }
            for (int a = -e + 1; a < e; a++) for (int b = -e + 1; b < e; b++) store.set(cx + a, y, cz + b, B.NBRICK);
        }
        int y = r.y1 + 2 + half;
        if (spire > 0) Arch.spire(store, cx, cz, 1.7, y - 2, spire, Strongholds::tile, B.NBRICK, B.LANTERN_S);
        else {
            store.set(cx, y - 1, cz, B.NBRICK);
            store.set(cx, y, cz, B.NBFENCE);
            store.set(cx, y + 1, cz, B.NBFENCE);
        }
    }

    private void balcony(Room r) {
        for (int x : new int[]{r.x0 - 1, r.x1 + 1}) for (int z : new int[]{r.z0 - 1, r.z1 + 1}) {
            for (int y = r.y0 - 3; y <= r.y1 + 5; y++) store.set(x, y, z, y == r.y1 + 1 ? B.CHNBRICK : B.NBRICK);
            store.set(x, r.y1 + 6, z, B.NETHERRACK);
            store.set(x, r.y1 + 7, z, B.FIRE);
        }
        cap(r, 14);
    }

    /** Four burning claws bend over the blaze spawner. */
    private void claws(Room r) {
        double cx = (r.x0 + r.x1) / 2.0, cz = (r.z0 + r.z1) / 2.0, hx = (r.x1 - r.x0) / 2.0 + 2.5, hz = (r.z1 - r.z0) / 2.0 + 2.5;
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) {
            double[][] p = {{cx + a * hx * 0.7, r.y0 - 4, cz + b * hz * 0.7, 1.4}, {cx + a * (hx + 1), r.y0 + 3, cz + b * (hz + 1), 1.9}, {cx + a * (hx + 1.5), r.y0 + 12, cz + b * (hz + 1.5), 1.6}, {cx + a * (hx - 1), r.y0 + 19, cz + b * (hz - 1), 1.1}, {cx + a * 1.8, r.y0 + 22, cz + b * 2.2, 0.5}};
            tube(store, curve(p), (x, y, z) -> {
                double c = Math.abs(n3(x / 4.0, y / 5.0, z / 4.0, 6110));
                return c < 0.09 ? B.SHROOM : c < 0.17 ? B.MAGMA : Math.floorMod(y, 5) == 0 ? B.BLACKSTONE : B.BASALT;
            });
        }
    }

    private void turret(Room r, int q) {
        int cx = r.cx(), cz = r.cz(), y = r.y1 + 1, h = 9 + Math.floorMod(q, 5);
        double rad = (r.x1 - r.x0) / 2.0 + 0.6;
        Arch.shell(store, cx, cz, rad + 0.5, 1.3, y, y + h, (x, yy, z) -> {
            int v = yy - y;
            if (v == 0 || v == h) return B.CHNBRICK;
            return (Math.abs(x - cx) < 1 || Math.abs(z - cz) < 1) && v >= 3 && v <= h - 3 ? B.OGLASS : brick(x, yy, z);
        });
        Arch.prism(store, cx, cz, rad + 0.5, y, y, (x, yy, z) -> B.NBRICK);
        Arch.prism(store, cx, cz, 1, y + 1, y + h - 1, (x, yy, z) -> yy < y + 3 ? B.NBRICK : B.SHROOM);
        Arch.prism(store, cx, cz, rad + 1.4, y + h + 1, y + h + 1, (x, yy, z) -> B.NBRICK);
        Arch.spire(store, cx, cz, rad + 0.8, y + h + 2, 19, Strongholds::tile, B.NBRICK, B.LANTERN_S);
    }

    /** Broken ends trail chains into the lava. */
    private void end(Room r) {
        for (int k = 0; k < 4; k++) {
            int x = r.x0 + Math.floorMod(hash(k, 1, r.x0, seed), r.x1 - r.x0 + 1), z = r.z0 + Math.floorMod(hash(k, 2, r.z0, seed), r.z1 - r.z0 + 1);
            int len = 5 + Math.floorMod(hash(k, 3, r.z0, seed), 9);
            for (int y = 0; y < len; y++) store.set(x, r.y0 - y, z, B.CHAIN);
            store.set(x, r.y0 - len, z, k % 2 == 0 ? B.SLANTERN : B.CHAIN);
        }
    }

    // ----------------------------------------------------------------- bastion

    /** A ring of towers and high arches round the bastion, with a golden piglin head over the gate. */
    public static Strongholds bastion(List<Room> rooms, int seed, int centerX, int centerZ) {
        Strongholds f = new Strongholds(rooms, seed);
        int x0 = 1 << 30, z0 = 1 << 30, x1 = -x0, z1 = -z0, y0 = 1 << 30, y1 = 0;
        for (Room r : rooms) {
            x0 = Math.min(x0, r.x0);
            z0 = Math.min(z0, r.z0);
            x1 = Math.max(x1, r.x1);
            z1 = Math.max(z1, r.z1);
            y0 = Math.min(y0, r.y0);
            y1 = Math.max(y1, r.y1);
        }
        // stay where every chunk still knows about this bastion
        x0 = Math.max(x0 - 8, centerX - 112);
        z0 = Math.max(z0 - 8, centerZ - 112);
        x1 = Math.min(x1 + 8, centerX + 112);
        z1 = Math.min(z1 + 8, centerZ + 112);
        f.ring(x0, z0, x1, z1, y0, y1, Math.floorMod(seed, 4));
        return f;
    }

    private static B black(int x, int y, int z) {
        double w = n3(x / 8.0, y / 8.0, z / 8.0, 6201);
        return w > 0.33 ? B.GILDED : w < -0.3 ? B.BASALT : Arch.dark(x, y, z);
    }

    private void ring(int x0, int z0, int x1, int z1, int y0, int y1, int gate) {
        int wall = Math.min(150, y0 + Math.max(26, (y1 - y0) * 2 / 3));
        int[][] side = {{x0, z0, x1, z0}, {x1, z0, x1, z1}, {x1, z1, x0, z1}, {x0, z1, x0, z0}};
        for (int k = 0; k < 4; k++) {
            int ax = side[k][0], az = side[k][1], bx = side[k][2], bz = side[k][3];
            int len = Math.abs(bx - ax) + Math.abs(bz - az), dx = Integer.signum(bx - ax), dz = Integer.signum(bz - az);
            int parts = Math.max(2, Math.round(len / 26f / 2) * 2);
            for (int l = 0; l <= len; l++) {
                double u = (l * parts / (double) len) % 1 * (len / (double) parts), span = len / (double) parts;
                boolean g = k == gate && Math.abs(l - len / 2) < 12;
                for (int t = -1; t <= 1; t++) {
                    int x = ax + dx * l + dz * t, z = az + dz * l + dx * t;
                    double w = g ? l - len / 2.0 : u - span / 2;
                    double hw = g ? 7.5 : span / 2 - 5, hh = g ? 24 : wall - y0 - 9;
                    for (int y = y0; y <= wall + 3; y++) {
                        if (Arch.gothic(w, y - y0, hw, hh)) continue;
                        boolean frame = Arch.gothic(w, y - y0, hw + 1.3, hh + 1.6);
                        if (y > wall && (t == 0 || (l & 3) > 1 && y > wall + 1)) continue;
                        store.set(x, y, z, y == wall ? B.CHISEL : frame ? g ? B.GOLD : B.POLBLACK : black(x, y, z));
                    }
                    if (Math.abs(w) > hw) downs.add(new Down(x, y0 - 1, z, B.BLACKSTONE));
                }
                if (!g && Math.abs(u - span / 2) < 0.51) {
                    int x = ax + dx * l, z = az + dz * l;
                    for (int c = 1; c <= 9; c++) store.set(x, wall - 7 - c, z, B.CHAIN);
                    store.set(x, wall - 17, z, B.LANTERN);
                }
            }
            for (int p = 0; p < parts; p++) {
                int l = p * len / parts;
                if (p > 0 && k == gate && Math.abs(l - len / 2) < 10) continue;
                keep(ax + dx * l, az + dz * l, p == 0 ? 6.4 : 4.6, y0, wall + (p == 0 ? 16 : 6), p == 0);
            }
            if (k == gate) {
                int mx = ax + dx * (len / 2), mz = az + dz * (len / 2);
                for (int s = -1; s <= 1; s += 2) keep(mx + dx * 14 * s, mz + dz * 14 * s, 5, y0, wall + 12, true);
                piglin(mx, wall + 4, mz, dz, -dx);
            }
        }
    }

    /** A blackstone tower crowned with gold. */
    private void keep(int cx, int cz, double r, int y0, int top, boolean big) {
        Arch.prism(store, cx, cz, r, y0, top, (x, y, z) -> {
            int v = y - y0;
            double d = Arch.oct(x - cx, z - cz);
            if (d < r - 2.5) return B.BLACKSTONE;
            boolean slit = (Math.abs(x - cx) < 1 || Math.abs(z - cz) < 1) && v % 13 >= 5 && v % 13 <= 9;
            if (slit) return d > r - 1.2 ? B.OGLASS : B.SHROOM;
            return v % 13 == 12 ? B.GILDED : black(x, y, z);
        });
        for (int z = (int) Math.floor(cz - r); z <= cz + r; z++) for (int x = (int) Math.floor(cx - r); x <= cx + r; x++)
            if (Arch.oct(x - cx, z - cz) <= r) downs.add(new Down(x, y0 - 1, z, B.BLACKSTONE));
        Arch.prism(store, cx, cz, r + 1.5, top + 1, top + 3, (x, y, z) -> Arch.oct(x - cx, z - cz) > r + 0.5 ? y == top + 2 ? B.GOLD : y == top + 3 && (x + z & 1) == 0 ? B.AIR : B.POLBLACK : y < top + 3 ? B.PBRICK : B.AIR);
        if (big) {
            for (int k = 0; k < 4; k++) {
                double a = Math.PI / 4 + k * Math.PI / 2;
                tube(store, curve(new double[][]{{cx + (r + 0.4) * Math.cos(a), top + 2, cz + (r + 0.4) * Math.sin(a), 1.5}, {cx + (r + 2.4) * Math.cos(a), top + 10, cz + (r + 2.4) * Math.sin(a), 1.2}, {cx + (r - 1) * Math.cos(a), top + 17, cz + (r - 1) * Math.sin(a), 0.5}}), (x, y, z) -> y > top + 13 ? B.GOLD : B.BASALT);
            }
        }
        Arch.brazier(store, cx, top + 2, cz, 2, false, B.CHISEL);
    }

    /** A piglin's head, about 20 blocks wide, looking in the direction (fx, fz). */
    private void piglin(int cx, int y, int cz, int fx, int fz) {
        int sx = -fz, sz = fx;
        for (int u = -13; u <= 13; u++) for (int v = 0; v <= 19; v++) for (int d = -8; d <= 11; d++) {
            int au = Math.abs(u);
            B b = null;
            double round = Math.pow(au / 10.0, 4) + Math.pow((v - 9) / 10.0, 4) + Math.pow((d + 0.0) / 8.0, 4);
            if (round <= 1) b = rand(u, v, d, 6210) < 0.25 ? B.RAWGOLD : B.GOLD;
            if (au <= 5 && v >= 3 && v <= 9 && d >= 6 && d <= 10) b = d == 10 && au >= 2 && au <= 3 && v >= 5 && v <= 7 ? B.BLACK : B.ORANGETERRA;
            if (au >= 5 && au <= 8 && v >= 11 && v <= 13 && d >= 5) b = round > 1.0 ? null : d >= 7 ? B.SHROOM : B.BLACK;
            if (au >= 4 && au <= 9 && v == 14 + (au > 6 ? 0 : -0) && d >= 7 && d <= 8) b = B.BLACKSTONE;
            if (au >= 6 && au <= 7 && v >= 2 && v <= 8 && d >= 7 && d <= 9) b = B.QUARTZ;                       // tusks
            if (au >= 10 && au <= 13 && v >= 4 && v <= 14 - (au - 10) && Math.abs(d) <= 1) b = B.ORANGETERRA;     // ears
            if (v >= 16 && v <= 18 && round > 0.75 && round <= 1.25 && au <= 10 && Math.abs(d) <= 8) b = v == 17 && (u + d & 3) == 0 ? B.CRYING : B.GILDED;
            if (b != null) store.set(cx + sx * u + fx * d, y + v, cz + sz * u + fz * d, b);
        }
        for (int u = -8; u <= 8; u += 4) limb(store, cx + sx * u, y + 18, cz + sz * u, 1.6, cx + sx * u * 1.3, y + 26 - Math.abs(u) * 0.4, cz + sz * u * 1.3, 0.4, (a, b, c) -> B.GOLD);
    }
}
