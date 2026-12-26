package dev.netherascended.design;

import static dev.netherascended.design.Noise.*;

/**
 * The rock of the new Nether: a 256 block tall cavern with a lava ocean, high
 * terraced land, floating islands, columns and natural bridges. A pure
 * function of the position; above 0 is rock.
 */
public final class Caverns {
    private Caverns() {}

    public static final int HEIGHT = 256;
    public static final int SEA = 32;

    /** Everything about a column that does not depend on the height. */
    private static final class Column {
        int x = Integer.MIN_VALUE, z, seed;
        double open;                        // 1 in the cleared space around a mega island
        double floor, ceil;
        double pillar;                      // radius left at mid height, or very negative
        double pillarD;
        final double[] top = new double[4], bottom = new double[4], side = new double[4];
        int isles;
    }

    private static final int CACHE = 1024;
    private static final ThreadLocal<Column[]> COLUMNS = ThreadLocal.withInitial(() -> new Column[CACHE]);

    private static Column column(int x, int z) {
        Column[] all = COLUMNS.get();
        int k = (x >> 2) * 31 + (z >> 2) * 17 + x + z * 3 & CACHE - 1;
        Column c = all[k];
        if (c == null) c = all[k] = new Column();
        if (c.x == x && c.z == z && c.seed == Sites.seed) return c;
        make(c, x, z);
        return c;
    }

    private static double terrace(double h, double step, double soft) {
        double q = Math.floor(h / step), f = h / step - q;
        return (q + smooth(1 - soft, 1, f)) * step;
    }

    private static void make(Column c, int x, int z) {
        int s = Sites.seed;
        c.x = x;
        c.z = z;
        c.seed = s;
        double far = Sites.distance(x, z);
        c.open = 1 - smooth(Sites.CLEAR, Sites.CLEAR_END, far + 14 * n2(x / 31.0, z / 31.0, s + 1));

        // land and lava ocean
        double cont = fbm2(x / 210.0, z / 210.0, s + 10, 4) + 0.09;
        double bed = 15 + 7 * fbm2(x / 40.0, z / 40.0, s + 11, 2);
        double rise = smooth(-0.06, 0.05, cont);
        double hill = ridged(x / 120.0, z / 120.0, s + 12, 3);
        double land = 40 + 56 * hill * smooth(-0.02, 0.30, cont) + 8 * fbm2(x / 45.0, z / 45.0, s + 13, 2);
        land = lerp(0.7, land, terrace(land, 13, 0.35));
        double f = lerp(rise, bed, land);
        c.floor = lerp(c.open, f, Math.min(f, 17 + 6 * n2(x / 30.0, z / 30.0, s + 14)));

        // the roof with hanging cones
        double roof = 224 + 20 * fbm2(x / 130.0, z / 130.0, s + 20, 3);
        double cones = 62 * cone(x, z, 74, s + 21) + 30 * cone(x, z, 29, s + 22);
        c.ceil = lerp(c.open, roof - cones, 238 + 4 * n2(x / 20.0, z / 20.0, s + 23) - 0.25 * cones);

        // columns from floor to roof
        c.pillar = -99;
        int cell = 148, gx = Math.floorDiv(x, cell), gz = Math.floorDiv(z, cell);
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            if (rand(gx + i, 3, gz + j, s + 30) > 0.5) continue;
            double px = (gx + i + 0.15 + 0.7 * rand(gx + i, 1, gz + j, s + 30)) * cell, pz = (gz + j + 0.15 + 0.7 * rand(gx + i, 2, gz + j, s + 30)) * cell;
            double r = 7 + 13 * rand(gx + i, 4, gz + j, s + 30);
            double q = r - Math.hypot(x - px, z - pz);
            if (q > c.pillar) c.pillar = q;
        }
        c.pillar -= 60 * c.open;

        // floating islands: large ones low, small ones all the way up
        c.isles = 0;
        isles(c, x, z, 236, 52, 60, 84, 116, 0.80, s + 40);
        isles(c, x, z, 104, 14, 22, 104, 188, 0.62, s + 50);
    }

    /** One island per grid cell. The best two for this column are kept. */
    private static void isles(Column c, int x, int z, int cell, double rMin, double rMore, double lo, double hi, double chance, int seed) {
        int gx = Math.floorDiv(x, cell), gz = Math.floorDiv(z, cell);
        double wx = x + 9 * n2(x / 26.0, z / 26.0, seed + 5), wz = z + 9 * n2(x / 26.0, z / 26.0, seed + 6);
        int kept = 0;
        for (int i = -1; i <= 1 && kept < 2; i++) for (int j = -1; j <= 1 && kept < 2; j++) {
            if (rand(gx + i, 3, gz + j, seed) > chance) continue;
            double r = rMin + rMore * rand(gx + i, 4, gz + j, seed);
            double px = (gx + i + 0.2 + 0.6 * rand(gx + i, 1, gz + j, seed)) * cell, pz = (gz + j + 0.2 + 0.6 * rand(gx + i, 2, gz + j, seed)) * cell;
            double dx = wx - px, dz = wz - pz, d = Math.sqrt(dx * dx + dz * dz);
            double e = r * (1 + 0.32 * fbm2(px + dx / (d + 1) * 1.6, pz + dz / (d + 1) * 1.6, seed + 7, 2));
            if (d > e + 8) continue;
            double n = Math.min(1, d / e), body = Math.pow(Math.max(0, 1 - n * n), 0.7);
            double y = lo + (hi - lo) * rand(gx + i, 5, gz + j, seed);
            double hills = ridged(x / 50.0, z / 50.0, seed + 8, 2) * r * 0.42 * smooth(1, 0.55, n);
            hills = lerp(0.6, hills, terrace(hills, 7, 0.4));
            c.top[c.isles] = y + hills + 2 * n2(x / 14.0, z / 14.0, seed + 9);
            c.bottom[c.isles] = y - 4 - body * r * 0.72 - 16 * cone(x, z, 21, seed + 10) * smooth(1, 0.7, n) - 5 * n2(x / 11.0, z / 11.0, seed + 11);
            c.side[c.isles] = e - d - 400 * c.open;
            c.isles++;
            kept++;
        }
    }

    /** 0..1, one pointed cone per grid cell */
    static double cone(int x, int z, int cell, int seed) {
        int gx = Math.floorDiv(x, cell), gz = Math.floorDiv(z, cell);
        double best = 0;
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            double px = (gx + i + rand(gx + i, 1, gz + j, seed)) * cell, pz = (gz + j + rand(gx + i, 2, gz + j, seed)) * cell;
            double size = 0.25 + 0.75 * rand(gx + i, 3, gz + j, seed);
            double d = Math.hypot(x - px, z - pz) / (cell * 0.55 * size);
            if (d < 1) best = Math.max(best, (1 - d) * (1 - d * 0.4) * size);
        }
        return best;
    }

    /** Roughly the distance in blocks to the nearest rock face; positive inside rock. */
    public static double blocks(int x, int y, int z) {
        Column c = column(x, z);
        int s = Sites.seed;
        double v = c.floor - y;
        v = Math.max(v, y - c.ceil);
        if (c.pillar > -40) {
            double t = Math.abs(y - 128) / 128.0;
            v = Math.max(v, c.pillar + 26 * t * t * t);
        }
        for (int i = 0; i < c.isles; i++) v = Math.max(v, Math.min(c.side[i], Math.min(c.top[i] - y, y - c.bottom[i])));
        if (y > 40 && y < 206 && c.open < 0.6) {
            // natural bridges: long ropes of rock where two noises are both near zero
            double a = n3(x / 104.0, y / 58.0, z / 104.0, s + 60), b = n3(x / 104.0, y / 58.0, z / 104.0, s + 61);
            double rope = 5.5 - Math.sqrt(a * a + b * b) * 78;
            v = Math.max(v, rope - 40 * c.open);
        }
        if (v > -9 && v < 14) v += 4.2 * n3(x / 17.0, y / 12.0, z / 17.0, s + 62) + 2.2 * n3(x / 7.0, y / 6.0, z / 7.0, s + 63);
        return v;
    }

    /** The value the game's terrain engine wants. */
    public static double density(int x, int y, int z) {
        return Math.max(-1, Math.min(1, blocks(x, y, z) / 14.0));
    }
}
