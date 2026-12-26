package dev.netherascended.design;

/** The mega islands: every kind is drawn once, then copied into the world in one of four directions. */
public final class Mega {
    private Mega() {}

    public static final int KINDS = 5;
    public static final String[] NAMES = {"The Ashen King", "Soulfire Cathedral", "The Heartwood", "The Worldforge", "The Bone Wyrm"};

    private static final Store[] MADE = new Store[KINDS];

    public static Store get(int kind) {
        synchronized (MADE) {
            if (MADE[kind] == null) {
                Store s = new Store();
                switch (kind) {
                    case 0 -> King.build(s);
                    case 1 -> Cathedral.build(s);
                    case 2 -> Heartwood.build(s);
                    case 3 -> Forge.build(s);
                    default -> Wyrm.build(s);
                }
                s.pack();
                MADE[kind] = s;
            }
            return MADE[kind];
        }
    }
}
