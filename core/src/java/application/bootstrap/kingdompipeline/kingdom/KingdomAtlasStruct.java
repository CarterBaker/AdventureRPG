package application.bootstrap.kingdompipeline.kingdom;

import java.util.concurrent.atomic.AtomicLongArray;
import java.util.concurrent.atomic.AtomicReferenceArray;

import application.bootstrap.kingdompipeline.KingdomSetting;
import application.bootstrap.kingdompipeline.economy.LandMeasure;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.StructPackage;
import engine.util.mathematics.extras.Coordinate2Long;

public class KingdomAtlasStruct extends StructPackage {

    /*
     * The ground kingdoms are fought over on one globe, which no day changes: every province in rows across the faces,
     * what the land of each is worth and measures, the seats kingdoms rise from, and for every province the seats that
     * could reach it, none for a province of the sea, each with what the way from there costs its claim. Beside them
     * stands what was last worked out from it, the holder of each province with the day it was asked for, the kingdom
     * of each seat and how people live in each province, so nothing is worked out twice in one day whichever thread
     * asks.
     */

    // World
    private final WorldHandle worldHandle;
    private final long revision;
    private final int provincesPerFace;
    private final int provincesPerRow;

    // Worth
    private final float[] worths;
    private final float[] measures;

    // Seats
    private final int[] seatProvinces;
    private final int[] provinceSeats;

    // Ways
    private final int[] wayStarts;
    private final short[] waySeats;
    private final float[] wayCosts;

    // Settled
    private final AtomicLongArray provinceHolders;
    private final AtomicReferenceArray<KingdomStruct> seatKingdoms;
    private final AtomicReferenceArray<ProvinceLifeStruct> provinceLives;

    // Constructor \\

    public KingdomAtlasStruct(
            WorldHandle worldHandle,
            long revision,
            int provincesPerFace,
            int provincesPerRow,
            float[] worths,
            float[] measures,
            int[] seatProvinces,
            int[] provinceSeats,
            int[] wayStarts,
            short[] waySeats,
            float[] wayCosts) {

        // World
        this.worldHandle = worldHandle;
        this.revision = revision;
        this.provincesPerFace = provincesPerFace;
        this.provincesPerRow = provincesPerRow;

        // Worth
        this.worths = worths;
        this.measures = measures;

        // Seats
        this.seatProvinces = seatProvinces;
        this.provinceSeats = provinceSeats;

        // Ways
        this.wayStarts = wayStarts;
        this.waySeats = waySeats;
        this.wayCosts = wayCosts;

        // Settled
        this.provinceHolders = new AtomicLongArray(provinceSeats.length);
        this.seatKingdoms = new AtomicReferenceArray<>(seatProvinces.length);
        this.provinceLives = new AtomicReferenceArray<>(provinceSeats.length * KingdomSetting.LIFE_TURNS_KEPT);
    }

    // Provinces \\

    public int toProvince(long provinceID) {
        return Coordinate2Long.unpackY(provinceID) * provincesPerRow + Coordinate2Long.unpackX(provinceID);
    }

    public long toProvinceID(int province) {
        return Coordinate2Long.pack(province % provincesPerRow, province / provincesPerRow);
    }

    // Accessible \\

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public long getRevision() {
        return revision;
    }

    public int getProvincesPerFace() {
        return provincesPerFace;
    }

    public int getProvincesPerRow() {
        return provincesPerRow;
    }

    public float getWorth(int province) {
        return worths[province];
    }

    public float getMeasure(int province, int measure) {
        return measures[province * LandMeasure.VALUES.length + measure];
    }

    public int getSeatCount() {
        return seatProvinces.length;
    }

    public int getSeatProvince(int seat) {
        return seatProvinces[seat];
    }

    public int getProvinceSeat(int province) {
        return provinceSeats[province];
    }

    public int getWayStart(int province) {
        return wayStarts[province];
    }

    public int getWayEnd(int province) {
        return wayStarts[province + 1];
    }

    public int getWaySeat(int way) {
        return waySeats[way];
    }

    public float getWayCost(int way) {
        return wayCosts[way];
    }

    public AtomicLongArray getProvinceHolders() {
        return provinceHolders;
    }

    public AtomicReferenceArray<KingdomStruct> getSeatKingdoms() {
        return seatKingdoms;
    }

    public AtomicReferenceArray<ProvinceLifeStruct> getProvinceLives() {
        return provinceLives;
    }
}
