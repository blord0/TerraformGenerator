package org.terraformnether.decor;

import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.ChunkGenerator.ChunkData;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The blocks of one large feature. They're worked out once and then every chunk the feature
 * reaches places its own share.
 */
public final class Stamp {

    /**
     * What a block of the feature may replace.
     */
    public enum Mode {
        /** Only air. */
        AIR,
        /** Air and lava, for things that stand in the lava sea. */
        OPEN,
        /** Anything, for things that dig into the ground. */
        ANY
    }

    /**
     * When the feature is placed. Of two that overlap, the later one wins.
     */
    public enum Phase {
        /** Dug into the ground, before anything is built on it. */
        DIG,
        BUILD,
        /** Lava falls, so nothing can end up between the lava and where it comes from. */
        POUR
    }

    private record Entry(BlockData data, Mode mode) {
    }

    interface BlockAction {
        void accept(int x, int y, int z);
    }

    private final Phase phase;
    private final Map<Long, Entry> blocks = new HashMap<>();
    private final List<int[]> trunk = new ArrayList<>();

    public Stamp() {
        this(Phase.BUILD);
    }

    public Stamp(@NotNull Phase phase) {
        this.phase = phase;
    }

    public @NotNull Phase phase() {
        return phase;
    }

    public void set(int x, int y, int z, @NotNull BlockData data, @NotNull Mode mode) {
        if (y >= 0 && y <= 0xFF) {
            blocks.put(pack(x, y, z), new Entry(data, mode));
        }
    }

    public void remove(int x, int y, int z) {
        if (y >= 0 && y <= 0xFF) {
            blocks.remove(pack(x, y, z));
        }
    }

    /**
     * Marks a block in the middle of the trunk, or the ground under it. Without it, the rest has
     * nothing to stand on.
     */
    void addTrunk(int x, int y, int z) {
        trunk.add(new int[] {x, y, z});
    }

    /**
     * Removes everything that isn't joined to this block.
     */
    void keepJoined(int x, int y, int z) {
        Set<Long> joined = new HashSet<>();
        Deque<Long> open = new ArrayDeque<>();
        open.add(pack(x, y, z));
        while (!open.isEmpty()) {
            long pos = open.remove();
            if (!blocks.containsKey(pos) || !joined.add(pos)) {
                continue;
            }
            int atX = unpackX(pos);
            int atY = (int) (pos & 0xFF);
            int atZ = unpackZ(pos);
            open.add(pack(atX + 1, atY, atZ));
            open.add(pack(atX - 1, atY, atZ));
            open.add(pack(atX, atY, atZ + 1));
            open.add(pack(atX, atY, atZ - 1));
            if (atY < 0xFF) {
                open.add(pack(atX, atY + 1, atZ));
            }
            if (atY > 0) {
                open.add(pack(atX, atY - 1, atZ));
            }
        }
        blocks.keySet().retainAll(joined);
    }

    public boolean has(int x, int y, int z) {
        return blocks.containsKey(pack(x, y, z));
    }

    public @NotNull Material type(int x, int y, int z) {
        Entry entry = blocks.get(pack(x, y, z));
        return entry == null ? Material.AIR : entry.data().getMaterial();
    }

    public boolean isEmpty() {
        return blocks.isEmpty();
    }

    /**
     * @return the same blocks in a form that's much smaller, but can't be changed
     */
    public @NotNull Finished finish() {
        return new Finished(this);
    }

    /**
     * A feature that's ready to be placed.
     */
    public static final class Finished {

        private final Phase phase;
        private final long[] positions;
        private final short[] kinds;
        private final Entry[] palette;
        private final List<int[]> trunk;
        private final int minX;
        private final int minZ;
        private final int maxX;
        private final int maxZ;

        private Finished(Stamp stamp) {
            this.phase = stamp.phase;
            this.trunk = List.copyOf(stamp.trunk);
            this.positions = new long[stamp.blocks.size()];
            this.kinds = new short[positions.length];
            Map<Entry, Short> known = new LinkedHashMap<>();
            int lowX = Integer.MAX_VALUE;
            int lowZ = Integer.MAX_VALUE;
            int highX = Integer.MIN_VALUE;
            int highZ = Integer.MIN_VALUE;
            int i = 0;
            for (Map.Entry<Long, Entry> block : stamp.blocks.entrySet()) {
                long pos = block.getKey();
                Short kind = known.get(block.getValue());
                if (kind == null) {
                    kind = (short) known.size();
                    known.put(block.getValue(), kind);
                }
                positions[i] = pos;
                kinds[i++] = kind;
                lowX = Math.min(lowX, unpackX(pos));
                lowZ = Math.min(lowZ, unpackZ(pos));
                highX = Math.max(highX, unpackX(pos));
                highZ = Math.max(highZ, unpackZ(pos));
            }
            this.palette = known.keySet().toArray(new Entry[0]);
            this.minX = lowX;
            this.minZ = lowZ;
            this.maxX = highX;
            this.maxZ = highZ;
        }

        public @NotNull Phase phase() {
            return phase;
        }

        public boolean reaches(int chunkX, int chunkZ) {
            return maxX >> 4 >= chunkX && minX >> 4 <= chunkX && maxZ >> 4 >= chunkZ && minZ >> 4 <= chunkZ;
        }

        /**
         * @return x, y and z of the ground and every block in the middle of the trunk, or nothing if it
         * doesn't have one
         */
        @NotNull List<int[]> trunk() {
            return trunk;
        }

        void forEachBlock(@NotNull BlockAction action) {
            for (long pos : positions) {
                action.accept(unpackX(pos), (int) (pos & 0xFF), unpackZ(pos));
            }
        }

        /**
         * @return x, y and z of the highest block in each column
         */
        public @NotNull Collection<int[]> columnTops() {
            Map<Long, int[]> tops = new LinkedHashMap<>();
            for (long pos : positions) {
                int y = (int) (pos & 0xFF);
                int[] top = tops.computeIfAbsent(pos >> 8, column -> new int[] {unpackX(pos), y, unpackZ(pos)});
                top[1] = Math.max(top[1], y);
            }
            return tops.values();
        }

        public void place(@NotNull ChunkData chunk, int chunkX, int chunkZ, int topY) {
            int baseX = chunkX << 4;
            int baseZ = chunkZ << 4;
            if (!reaches(chunkX, chunkZ)) {
                return;
            }
            for (int i = 0; i < positions.length; i++) {
                int x = unpackX(positions[i]) - baseX;
                int z = unpackZ(positions[i]) - baseZ;
                int y = (int) (positions[i] & 0xFF);
                if ((x & ~15) != 0 || (z & ~15) != 0 || y < 1 || y >= topY - 1) {
                    continue;
                }
                Entry entry = palette[kinds[i]];
                Material current = chunk.getType(x, y, z);
                boolean replace = switch (entry.mode()) {
                    case AIR -> current.isAir();
                    case OPEN -> current.isAir() || current == Material.LAVA;
                    case ANY -> true;
                };
                if (replace) {
                    chunk.setBlock(x, y, z, entry.data());
                }
            }
        }
    }

    // 28 bits for x, 28 for z and 8 for y
    private static long pack(int x, int y, int z) {
        return (long) x << 36 | (z & 0xFFFFFFFL) << 8 | (y & 0xFFL);
    }

    private static int unpackX(long pos) {
        return (int) (pos >> 36);
    }

    private static int unpackZ(long pos) {
        return (int) (pos << 28 >> 36);
    }
}
