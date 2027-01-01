package application.bootstrap.worldpipeline.construct;

import engine.root.EngineSetting;
import engine.root.StructPackage;

public class ConstructDamageStruct extends StructPackage {

    /*
     * What the weather and the years have brought down of one settlement building about one day of the place it stands
     * at, as ConstructWeatheringBranch works it out, never changed once made. Each entry is a block of its construct,
     * the calendar day it comes down, the one its piece is picked up from the ground and the one it is set back, the
     * day of the place's own calendar it is mended on and which of the hands at work that day mends it. Entries stand
     * in the order they are mended: by day, then by hand, then one after another. One whose day of mending cannot be
     * told yet, storms still to come standing in the way, stays down for as long as this record holds.
     */

    // Identity
    private final ConstructHandle constructHandle;
    private final int revision;
    private final long localDay;

    // Entries
    private final int[] blocks;
    private final double[] fallenDays;
    private final double[] clearedDays;
    private final double[] mendedDays;
    private final long[] workDays;
    private final int[] hands;

    // Constructor \\

    public ConstructDamageStruct(ConstructHandle constructHandle, int revision, long localDay, int count) {

        // Identity
        this.constructHandle = constructHandle;
        this.revision = revision;
        this.localDay = localDay;

        // Entries
        this.blocks = new int[count];
        this.fallenDays = new double[count];
        this.clearedDays = new double[count];
        this.mendedDays = new double[count];
        this.workDays = new long[count];
        this.hands = new int[count];
    }

    // Management \\

    public void set(
            int entry,
            int block,
            double fallenDay,
            double clearedDay,
            double mendedDay,
            long workDay,
            int hand) {

        blocks[entry] = block;
        fallenDays[entry] = fallenDay;
        clearedDays[entry] = clearedDay;
        mendedDays[entry] = mendedDay;
        workDays[entry] = workDay;
        hands[entry] = hand;
    }

    // Work \\

    public int findFirst(long workDay, int hand) {

        for (int entry = 0; entry < blocks.length; entry++)
            if (workDays[entry] == workDay && hands[entry] == hand)
                return entry;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public int findLast(int first) {

        int last = first;

        while (last + 1 < blocks.length && workDays[last + 1] == workDays[first] && hands[last + 1] == hands[first])
            last++;

        return last;
    }

    // State \\

    public boolean isDown(int entry, double day) {
        return day >= fallenDays[entry] && day < mendedDays[entry];
    }

    public boolean isLittered(int entry, double day) {
        return day >= fallenDays[entry] && day < clearedDays[entry];
    }

    public boolean isBlockDown(int block, double day) {

        for (int entry = 0; entry < blocks.length; entry++)
            if (blocks[entry] == block && isDown(entry, day))
                return true;

        return false;
    }

    public boolean isBlockLittered(int block, double day) {

        for (int entry = 0; entry < blocks.length; entry++)
            if (blocks[entry] == block && isLittered(entry, day))
                return true;

        return false;
    }

    // Accessible \\

    public boolean holds(ConstructHandle constructHandle, int revision, long localDay) {
        return this.constructHandle == constructHandle && this.revision == revision && this.localDay == localDay;
    }

    public int getCount() {
        return blocks.length;
    }

    public int getBlock(int entry) {
        return blocks[entry];
    }

    public double getMendedDay(int entry) {
        return mendedDays[entry];
    }
}
