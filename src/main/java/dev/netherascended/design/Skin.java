package dev.netherascended.design;

import static dev.netherascended.design.Noise.*;

/**
 * Colours the bare rock of the new Nether: striped canyon walls, glowing
 * cracks, lights hanging from the roof and lava falls. Only touches the outer
 * layer, so ores and digging stay the same.
 */
public final class Skin {
    private Skin() {}

    public static final int WASTES = 0, CRIMSON = 1, WARPED = 2, SOUL = 3, BASALT = 4;
    public static final int EMPTY = 0, ROCK = 1, LAVA = 2, OTHER = 3;

    public interface Grid {
        /** EMPTY, ROCK, LAVA or OTHER; asked for this chunk and one block around it */
        int kind(int x, int y, int z);

        /** only called for blocks of this chunk */
        void set(int x, int y, int z, B b);

        int biome(int x, int z);
    }

    private static final B[][] BANDS = {
            {B.REDTERRA, B.NETHERRACK, B.BROWNTERRA, B.NETHERRACK, B.NETHERRACK, B.ORANGETERRA, B.REDTERRA, B.NETHERRACK, B.BLACKSTONE, B.NETHERRACK, B.REDTERRA, B.NETHERRACK},
            {B.WART, B.NETHERRACK, B.NETHERRACK, B.CSTEM, B.REDTERRA, B.NETHERRACK, B.WART, B.WART, B.NETHERRACK, B.BLACKSTONE, B.NETHERRACK, B.REDTERRA},
            {B.CYANTERRA, B.WWART, B.NETHERRACK, B.NETHERRACK, B.WSTEM, B.CYANTERRA, B.NETHERRACK, B.WWART, B.BLACKSTONE, B.NETHERRACK, B.CYANTERRA, B.NETHERRACK},
            {B.SOULSOIL, B.BROWNTERRA, B.SOULSOIL, B.BONE, B.GRAYTERRA, B.SOULSOIL, B.TUFF, B.BROWNTERRA, B.SOULSOIL, B.GRAYTERRA, B.BONE, B.SOULSOIL},
            {B.BASALT, B.BLACKSTONE, B.SBASALT, B.BASALT, B.BLACKSTONE, B.TUFF, B.SBASALT, B.BLACKSTONE, B.BASALT, B.BLACK, B.BLACKSTONE, B.SBASALT}};

    public static void chunk(int cx, int cz, Grid g) {
        int s = Sites.seed, x0 = cx << 4, z0 = cz << 4;
        for (int z = z0; z < z0 + 16; z++) for (int x = x0; x < x0 + 16; x++) {
            int biome = g.biome(x, z);
            double vein = Math.abs(fbm2(x / 52.0, z / 52.0, s + 70, 3));
            double bend = 6 * fbm2(x / 60.0, z / 60.0, s + 71, 2);
            int above = g.kind(x, 251, z);
            for (int y = 250; y >= 6; y--) {
                int here = g.kind(x, y, z);
                int up = above;
                above = here;
                if (here != ROCK) continue;
                if (up == EMPTY) {
                    ground(g, x, y, z, biome, vein, s);
                    continue;
                }
                int down = g.kind(x, y - 1, z);
                if (down == EMPTY && y > 44) {
                    if (hang(g, x, y, z, biome, s)) continue;
                }
                boolean open = down == EMPTY || g.kind(x + 1, y, z) == EMPTY || g.kind(x - 1, y, z) == EMPTY || g.kind(x, y, z + 1) == EMPTY || g.kind(x, y, z - 1) == EMPTY;
                if (!open || y < 30) continue;
                double crack = Math.abs(n3(x / 24.0, y / 30.0, z / 24.0, s + 72));
                if (crack < 0.016) {
                    g.set(x, y, z, biome == WARPED || biome == SOUL ? B.CRYING : rand(x, y, z, s + 73) < 0.3 ? B.SHROOM : B.MAGMA);
                    continue;
                }
                int band = Math.floorMod((int) Math.floor((y + bend + 1.4 * rand(x, y, z, s + 74)) / 2.6), 12);
                B b = BANDS[biome][band];
                if (b != B.NETHERRACK) g.set(x, y, z, b);
            }
        }
        falls(cx, cz, g, s);
    }

    /** Thin glowing lines across the ground. */
    private static void ground(Grid g, int x, int y, int z, int biome, double vein, int s) {
        if (y < 34 || vein > 0.009) return;
        double p = rand(x, y, z, s + 75);
        switch (biome) {
            case WASTES -> g.set(x, y, z, p < 0.25 ? B.SHROOM : B.MAGMA);
            case CRIMSON -> g.set(x, y, z, p < 0.5 ? B.SHROOM : B.WART);
            case WARPED -> g.set(x, y, z, p < 0.3 ? B.SHROOM : B.CRYING);
            case SOUL -> {
                g.set(x, y, z, B.SOULSOIL);
                if (p < 0.35) g.set(x, y + 1, z, B.SOULFIRE);
            }
            default -> g.set(x, y, z, p < 0.15 ? B.SHROOM : B.MAGMA);
        }
    }

    /** Lights and spikes hanging from the roof and from under the islands. */
    private static boolean hang(Grid g, int x, int y, int z, int biome, int s) {
        double p = rand(x, y, z, s + 76);
        if (p > 0.0065) return false;
        int free = 0;
        while (free < 26 && g.kind(x, y - 1 - free, z) == EMPTY) free++;
        int len = Math.min(free - 5, 2 + (int) (rand(x, y, z, s + 77) * 13));
        if (len < 2) return false;
        boolean light = p < 0.004;
        B stem = switch (biome) {
            case CRIMSON -> B.WEEP;
            case WARPED, WASTES -> B.CHAIN;
            case SOUL -> B.BONE;
            default -> B.BASALT;
        };
        B end = switch (biome) {
            case CRIMSON -> light ? B.SHROOM : B.WEEPTIP;
            case WARPED -> light ? B.SHROOM : B.SLANTERN;
            case SOUL -> light ? B.SEA : B.BONE;
            case WASTES -> light ? B.GLOW : B.LANTERN;
            default -> light ? B.SHROOM : B.BASALT;
        };
        for (int q = 1; q <= len; q++) g.set(x, y - q, z, stem);
        g.set(x, y - len - 1, z, end);
        return true;
    }

    /** Sheets of lava that pour out of the roof or an island into the ocean. */
    private static void falls(int cx, int cz, Grid g, int s) {
        if (rand(cx, 1, cz, s + 80) > 0.06) return;
        int x = (cx << 4) + 5 + (int) (6 * rand(cx, 2, cz, s + 80)), z = (cz << 4) + 5 + (int) (6 * rand(cx, 3, cz, s + 80));
        if (Sites.distance(x, z) < Sites.REACH + 14) return;
        double r = 1.2 + 3 * rand(cx, 4, cz, s + 80), a = 3.1416 * rand(cx, 5, cz, s + 80);
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            double u = dx * Math.cos(a) + dz * Math.sin(a), v = dz * Math.cos(a) - dx * Math.sin(a);
            if (Math.abs(u) > r || Math.abs(v) > 0.75) continue;
            // the lowest rock over open lava
            int y = Caverns.SEA;
            if (g.kind(x + dx, y - 1, z + dz) != LAVA) continue;
            while (y < 240 && g.kind(x + dx, y, z + dz) == EMPTY) y++;
            if (y < 62 || y >= 240 || g.kind(x + dx, y, z + dz) != ROCK) continue;
            g.set(x + dx, y, z + dz, B.LAVA);
            for (int q = y - 1; q >= Caverns.SEA; q--) g.set(x + dx, q, z + dz, B.LAVAFALL);
        }
    }
}
