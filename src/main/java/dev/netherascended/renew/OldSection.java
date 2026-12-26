package dev.netherascended.renew;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;

/** The blocks of one 16 x 16 x 16 section as they are written in a save file. */
final class OldSection {
    final int y;
    final NbtList palette;
    private final long[] data;
    private final int bits, perLong;

    private OldSection(int y, NbtList palette, long[] data) {
        this.y = y;
        this.palette = palette;
        this.data = data;
        this.bits = Math.max(4, 32 - Integer.numberOfLeadingZeros(Math.max(1, palette.size() - 1)));
        this.perLong = 64 / bits;
    }

    static OldSection read(NbtCompound section) {
        NbtCompound states = section.getCompoundOrEmpty("block_states");
        NbtList palette = states.getListOrEmpty("palette");
        if (palette.isEmpty()) return null;
        return new OldSection(section.getByte("Y", (byte) 0), palette, states.getLongArray("data").orElse(null));
    }

    String name(int i) {
        return palette.getCompoundOrEmpty(i).getString("Name", "minecraft:air");
    }

    int index(int x, int y, int z) {
        if (data == null || data.length == 0 || palette.size() == 1) return 0;
        int i = (y << 4 | z) << 4 | x;
        int v = (int) (data[i / perLong] >>> (i % perLong) * bits & (1L << bits) - 1);
        return v < palette.size() ? v : 0;
    }
}
