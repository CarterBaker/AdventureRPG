package application.bootstrap.worldpipeline.constructmanager;

import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate3Long;
import engine.util.mathematics.extras.Direction2Vector;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

class ConstructWalkwayBranch extends BranchPackage {

    /*
     * Finds which floor cells of a dwelling its household may stand things on without blocking the way about it. From
     * the cells beside a door, a stair or another dwelling's floor it walks over every cell it can reach, each cell
     * reached from one before it; a cell nothing was reached from is at the end of its way, so a thing there shuts
     * nobody out. ConstructBuilder puts those spare cells first in the dwelling's run.
     */

    // Floor
    private Long2IntOpenHashMap cell2Index;
    private IntArrayList queue;
    private boolean[] reached;
    private boolean[] kept;

    // Internal \\

    @Override
    protected void create() {

        // Floor
        this.cell2Index = new Long2IntOpenHashMap();
        this.cell2Index.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.queue = new IntArrayList();
    }

    // Walkway \\

    int sortSpareCells(
            IntArrayList cellX,
            IntArrayList cellY,
            IntArrayList cellZ,
            int first,
            int end,
            LongOpenHashSet passages) {

        begin(cellX, cellY, cellZ, end - first);

        for (int i = first; i < end; i++)
            if (!reached[i - first] && isBesidePassage(cellX.getInt(i), cellY.getInt(i), cellZ.getInt(i), first, end,
                    passages))
                walk(cellX, cellY, cellZ, i, first, end, passages);

        for (int i = first; i < end; i++)
            if (!reached[i - first])
                walk(cellX, cellY, cellZ, i, first, end, passages);

        int spare = first;

        for (int i = first; i < end; i++)
            if (!kept[i - first]) {
                swap(cellX, i, spare);
                swap(cellY, i, spare);
                swap(cellZ, i, spare);
                kept[i - first] = kept[spare - first];
                spare++;
            }

        return spare - first;
    }

    private void begin(IntArrayList cellX, IntArrayList cellY, IntArrayList cellZ, int count) {

        cell2Index.clear();

        for (int i = 0; i < cellX.size(); i++)
            cell2Index.put(Coordinate3Long.pack(cellX.getInt(i), cellY.getInt(i), cellZ.getInt(i)), i);

        this.reached = new boolean[count];
        this.kept = new boolean[count];
    }

    private void walk(
            IntArrayList cellX,
            IntArrayList cellY,
            IntArrayList cellZ,
            int start,
            int first,
            int end,
            LongOpenHashSet passages) {

        queue.clear();
        queue.add(start);
        reached[start - first] = true;
        kept[start - first] = true;

        for (int i = 0; i < queue.size(); i++) {

            int from = queue.getInt(i);

            for (Direction2Vector direction2Vector : Direction2Vector.CARDINALS) {

                int x = cellX.getInt(from) + direction2Vector.x;
                int z = cellZ.getInt(from) + direction2Vector.y;
                int to = findCell(x, cellY.getInt(from), z);

                if (to < first || to >= end || reached[to - first])
                    continue;

                reached[to - first] = true;
                kept[from - first] = true;
                kept[to - first] |= isBesidePassage(x, cellY.getInt(to), z, first, end, passages);
                queue.add(to);
            }
        }
    }

    private boolean isBesidePassage(int x, int y, int z, int first, int end, LongOpenHashSet passages) {

        for (Direction2Vector direction2Vector : Direction2Vector.CARDINALS) {

            int besideX = x + direction2Vector.x;
            int besideZ = z + direction2Vector.y;
            int beside = findCell(besideX, y, besideZ);

            if (beside != EngineSetting.INDEX_NOT_FOUND && (beside < first || beside >= end))
                return true;

            for (int step = -1; step <= 1; step++)
                if (passages.contains(Coordinate3Long.pack(besideX, y + step, besideZ)))
                    return true;
        }

        return false;
    }

    private int findCell(int x, int y, int z) {

        for (int step = -1; step <= 1; step++) {

            int index = cell2Index.get(Coordinate3Long.pack(x, y + step, z));

            if (index != EngineSetting.INDEX_NOT_FOUND)
                return index;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Utility \\

    private static void swap(IntArrayList values, int first, int second) {
        values.set(first, values.set(second, values.getInt(first)));
    }
}
