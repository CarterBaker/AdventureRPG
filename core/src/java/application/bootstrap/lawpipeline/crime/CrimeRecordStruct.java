package application.bootstrap.lawpipeline.crime;

import application.bootstrap.lawpipeline.LawSetting;
import engine.root.StructPackage;

public class CrimeRecordStruct extends StructPackage {

    /*
     * One wrong that somebody knows of, as the world's saves keep it: who did it and to whom, what it was, where and on
     * which day it came to light, the worth of whatever was taken, whether anybody saw it done or it is only suspected,
     * the outfit that hid the face of whoever did it when one did,
     * and whether the one who did it refused to make it good and is banished for it. Who has heard of it by now is
     * never kept: it follows from the place, the day and how far word travels.
     */

    // Identity
    private final long offenderIdentity;
    private final long wrongedIdentity;
    private final short crimeID;

    // Place
    private final double worldX;
    private final double worldZ;
    private final double day;

    // Charge
    private float worth;
    private boolean certain;
    private boolean banished;
    private long outfit;

    // Constructor \\

    public CrimeRecordStruct(
            long offenderIdentity,
            long wrongedIdentity,
            short crimeID,
            double worldX,
            double worldZ,
            double day,
            float worth,
            boolean certain,
            boolean banished,
            long outfit) {

        // Identity
        this.offenderIdentity = offenderIdentity;
        this.wrongedIdentity = wrongedIdentity;
        this.crimeID = crimeID;

        // Place
        this.worldX = worldX;
        this.worldZ = worldZ;
        this.day = day;

        // Charge
        this.worth = worth;
        this.certain = certain;
        this.banished = banished;
        this.outfit = outfit;
    }

    // Management \\

    public void addWorth(float worth) {
        this.worth = Math.max(0f, this.worth + worth);
    }

    public void see(long outfit) {
        if (this.outfit != LawSetting.LAW_OUTFIT_NONE)
            this.outfit = outfit;
    }

    public void confirm() {
        this.certain = true;
    }

    public void banish() {
        this.banished = true;
    }

    public void join(CrimeRecordStruct sameCrimeRecordStruct) {

        addWorth(sameCrimeRecordStruct.worth);

        see(sameCrimeRecordStruct.outfit);
        this.certain |= sameCrimeRecordStruct.certain;
        this.banished |= sameCrimeRecordStruct.banished;
    }

    // Accessible \\

    public boolean isOf(long offenderIdentity, long wrongedIdentity, short crimeID) {
        return this.offenderIdentity == offenderIdentity
                && this.wrongedIdentity == wrongedIdentity
                && this.crimeID == crimeID;
    }

    public long getOffenderIdentity() {
        return offenderIdentity;
    }

    public long getWrongedIdentity() {
        return wrongedIdentity;
    }

    public short getCrimeID() {
        return crimeID;
    }

    public double getWorldX() {
        return worldX;
    }

    public double getWorldZ() {
        return worldZ;
    }

    public double getDay() {
        return day;
    }

    public float getWorth() {
        return worth;
    }

    public boolean isCovered() {
        return outfit != LawSetting.LAW_OUTFIT_NONE;
    }

    public long getOutfit() {
        return outfit;
    }

    public boolean isCertain() {
        return certain;
    }

    public boolean isBanished() {
        return banished;
    }
}
