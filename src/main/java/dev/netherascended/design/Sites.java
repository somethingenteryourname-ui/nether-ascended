package dev.netherascended.design;

import static dev.netherascended.design.Noise.*;

/** Where the mega islands are: one in every cell of a wide grid, never two of the same kind next to each other. */
public final class Sites {
    private Sites() {}

    /** Distance between neighbours, in blocks. A multiple of 16. */
    public static final int CELL = 560;
    /** Nothing of a mega island is further from its centre than this. */
    public static final int REACH = 152;
    /** Inside this distance the cavern around it is wide open. */
    public static final double CLEAR = 178;
    public static final double CLEAR_END = 226;

    public static volatile int seed = 1;

    public static void useSeed(long world) {
        seed = (int) (world ^ world >>> 32) * 31 + 7;
    }

    public record Site(int x, int z, int type, int turn) {}

    /** The mega island of one grid cell. Its centre is always on a chunk corner. */
    public static Site cell(int i, int j) {
        int s = seed;
        int jx = (int) Math.floor((rand(i, 1, j, s) - 0.5) * 9.99), jz = (int) Math.floor((rand(i, 2, j, s) - 0.5) * 9.99);
        int x = i * CELL + CELL / 2, z = j * CELL + CELL / 2;
        int qx = Math.floorMod(hash(1, 2, 3, s), 2) - 1, qz = Math.floorMod(hash(4, 5, 6, s), 2) - 1;
        if (i == qx && j == qz) {                 // one is always close to the middle of the map
            jx = qx == 0 ? -6 : 6;
            jz = qz == 0 ? -6 : 6;
        }
        int n = Mega.KINDS;
        int type = Math.floorMod(i + 2 * j + hash(7, 8, 9, s) % n, n);
        return new Site(x + (jx << 4), z + (jz << 4), type, hash(i, 3, j, s) >>> 8 & 3);
    }

    public static Site nearest(double x, double z) {
        int i = Math.floorDiv((int) Math.floor(x), CELL), j = Math.floorDiv((int) Math.floor(z), CELL);
        Site best = null;
        double bd = Double.MAX_VALUE;
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            Site q = cell(i + a, j + b);
            double d = (x - q.x) * (x - q.x) + (z - q.z) * (z - q.z);
            if (d < bd) {
                bd = d;
                best = q;
            }
        }
        return best;
    }

    public static double distance(double x, double z) {
        Site s = nearest(x, z);
        return Math.hypot(x - s.x, z - s.z);
    }
}
