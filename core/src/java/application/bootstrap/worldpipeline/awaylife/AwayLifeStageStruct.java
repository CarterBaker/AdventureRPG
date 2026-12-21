package application.bootstrap.worldpipeline.awaylife;

import engine.root.StructPackage;

public class AwayLifeStageStruct extends StructPackage {

    /*
     * One stage of a life made while away: how many game days spent away it
     * takes to reach, the constructs one of which is stood once it is reached,
     * each as likely as its weight, and whether it takes the place of what the
     * stage before it stood or stands beside it.
     */

    // Days
    private final float days;
    private final String[] constructNames;
    private final float[] cumulativeWeights;
    private final boolean replaces;

    // Constructor \\

    public AwayLifeStageStruct(float days, String[] constructNames, float[] cumulativeWeights, boolean replaces) {

        this.days = days;
        this.constructNames = constructNames;
        this.cumulativeWeights = cumulativeWeights;
        this.replaces = replaces;
    }

    // Accessible \\

    public float getDays() {
        return days;
    }

    public String[] getConstructNames() {
        return constructNames;
    }

    public float[] getCumulativeWeights() {
        return cumulativeWeights;
    }

    public boolean isReplacing() {
        return replaces;
    }
}
