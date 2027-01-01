package application.bootstrap.worldpipeline.settlement;

import java.util.concurrent.atomic.AtomicLongArray;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.StructPackage;
import engine.util.mathematics.extras.Coordinate2Long;

public class SettlementSeatMapStruct extends StructPackage {

    /*
     * The settlement cell each province of one globe is ruled from, filled as provinces are asked about, by whichever
     * thread asks. Every thread works out the same cell, so it does not matter whose answer is kept.
     */

    // World
    private final WorldHandle worldHandle;
    private final long revision;
    private final int provincesPerRow;

    // Seats
    private final AtomicLongArray seatCells;

    // Constructor \\

    public SettlementSeatMapStruct(WorldHandle worldHandle, long revision, int provincesPerFace) {

        // World
        this.worldHandle = worldHandle;
        this.revision = revision;
        this.provincesPerRow = provincesPerFace * WorldSetting.GLOBE_FACE_COUNT;

        // Seats
        this.seatCells = new AtomicLongArray(provincesPerRow * provincesPerFace);

        for (int i = 0; i < seatCells.length(); i++)
            seatCells.setPlain(i, WorldSetting.SETTLEMENT_SEAT_UNSETTLED);
    }

    // Accessible \\

    public boolean isOf(WorldHandle worldHandle, long revision) {
        return this.worldHandle == worldHandle && this.revision == revision;
    }

    public long getSeatCell(long provinceID) {
        return seatCells.get(toIndex(provinceID));
    }

    public void setSeatCell(long provinceID, long seatCell) {
        seatCells.set(toIndex(provinceID), seatCell);
    }

    private int toIndex(long provinceID) {
        return Coordinate2Long.unpackY(provinceID) * provincesPerRow + Coordinate2Long.unpackX(provinceID);
    }
}
