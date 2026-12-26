package dev.netherascended.design;

import java.util.HashMap;
import java.util.Map;

/** Sparse block storage for the big sculpted pieces. Drawn once, then each chunk copies its part out. */
public final class Store {
    public static final int HEIGHT = 256;
    private final Map<Long, byte[][]> chunks = new HashMap<>();
    private long lastKey = Long.MIN_VALUE;
    private byte[][] last;

    public static long key(int cx, int cz) {
        return ((long) cx << 32) ^ (cz & 0xffffffffL);
    }

    /** Sections (16 per chunk, bottom to top) or null. A section may be null too. Index: y*256 + z*16 + x. */
    public byte[][] chunk(int cx, int cz) {
        return chunks.get(key(cx, cz));
    }

    public void set(int x, int y, int z, B b) {
        if (y < 1 || y >= HEIGHT) return;
        long k = key(x >> 4, z >> 4);
        if (k != lastKey || last == null) {
            last = chunks.computeIfAbsent(k, q -> new byte[16][]);
            lastKey = k;
        }
        byte[] s = last[y >> 4];
        if (s == null) {
            if (b == B.NONE) return;
            s = last[y >> 4] = new byte[4096];
        }
        s[((y & 15) << 8) | ((z & 15) << 4) | (x & 15)] = (byte) b.ordinal();
    }

    public B get(int x, int y, int z) {
        if (y < 0 || y >= HEIGHT) return B.NONE;
        byte[][] c = chunks.get(key(x >> 4, z >> 4));
        if (c == null || c[y >> 4] == null) return B.NONE;
        return B.ALL[c[y >> 4][((y & 15) << 8) | ((z & 15) << 4) | (x & 15)]];
    }

    public boolean solid(int x, int y, int z) {
        B b = get(x, y, z);
        return b != B.NONE && b != B.AIR;
    }

    /** Sections made of one block share their memory; call when the drawing is finished. */
    public void pack() {
        byte[][] same = new byte[B.ALL.length][];
        for (byte[][] c : chunks.values()) {
            for (int i = 0; i < c.length; i++) {
                byte[] s = c[i];
                if (s == null) continue;
                byte v = s[0];
                boolean one = true;
                for (int k = 1; k < 4096 && one; k++) one = s[k] == v;
                if (!one) continue;
                if (same[v] == null) same[v] = s;
                c[i] = v == 0 ? null : same[v];
            }
        }
        last = null;
        lastKey = Long.MIN_VALUE;
    }

    public int count() {
        int n = 0;
        for (byte[][] c : chunks.values()) for (byte[] s : c) if (s != null) for (byte v : s) if (v != 0) n++;
        return n;
    }
}
