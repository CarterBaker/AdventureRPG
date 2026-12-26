package application.bootstrap.questpipeline.need;

import engine.root.DataPackage;

public class NeedData extends DataPackage {

    /*
     * Immutable kind of need loaded from ARPG: where it comes from, the chance that one who could have it does in any
     * stretch of so many days, which is also how long whoever asked waits before somebody else sees to it, how far away
     * whatever it is about may be, how much whoever asks must think of a stranger to ask at all, the things it may be
     * about, and what is given for it: silver, a share of the thing's worth on top, and regard.
     */

    // Identity
    private final String needName;
    private final short needID;
    private final int seed;
    private final NeedSource source;

    // Asking
    private final float chance;
    private final float days;
    private final double reachBlocks;
    private final float regardMin;
    private final String subjectCalled;
    private final NeedThingStruct[] things;

    // Reward
    private final int pay;
    private final float worthShare;
    private final float regard;

    // Constructor \\

    public NeedData(
            String needName,
            short needID,
            int seed,
            NeedSource source,
            float chance,
            float days,
            double reachBlocks,
            float regardMin,
            String subjectCalled,
            NeedThingStruct[] things,
            int pay,
            float worthShare,
            float regard) {

        // Identity
        this.needName = needName;
        this.needID = needID;
        this.seed = seed;
        this.source = source;

        // Asking
        this.chance = chance;
        this.days = days;
        this.reachBlocks = reachBlocks;
        this.regardMin = regardMin;
        this.subjectCalled = subjectCalled;
        this.things = things;

        // Reward
        this.pay = pay;
        this.worthShare = worthShare;
        this.regard = regard;
    }

    // Accessible \\

    public String getNeedName() {
        return needName;
    }

    public short getNeedID() {
        return needID;
    }

    public int getSeed() {
        return seed;
    }

    public NeedSource getSource() {
        return source;
    }

    public float getChance() {
        return chance;
    }

    public float getDays() {
        return days;
    }

    public double getReachBlocks() {
        return reachBlocks;
    }

    public float getRegardMin() {
        return regardMin;
    }

    public String getSubjectCalled() {
        return subjectCalled;
    }

    public NeedThingStruct[] getThings() {
        return things;
    }

    public int getPay() {
        return pay;
    }

    public float getWorthShare() {
        return worthShare;
    }

    public float getRegard() {
        return regard;
    }
}
