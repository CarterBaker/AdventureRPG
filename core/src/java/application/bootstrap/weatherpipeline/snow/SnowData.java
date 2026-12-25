package application.bootstrap.weatherpipeline.snow;

import application.bootstrap.soundpipeline.soundcue.SoundSurfaceStruct;
import engine.graphics.color.Color;
import engine.root.DataPackage;

public class SnowData extends DataPackage {

    /*
     * One kind of snow a planet's cold air drops: its color, the temperature
     * it freezes at and how wide a band about it falls as both rain and snow,
     * how deep a day of the hardest fall lies, how it settles and melts, the
     * deepest it ever lies, how much of its depth is left under a foot, the
     * block a shovel lifts it as and the item a bare hand takes, and how it
     * sounds underfoot. Owned by SnowHandle for the engine lifetime.
     */

    // Identity
    private final String snowName;
    private final short snowID;

    // Look
    private final Color color;

    // Freezing
    private final float freezingTemperature;
    private final float freezingRange;

    // Lying
    private final float fallMetersPerDay;
    private final float settleSharePerDay;
    private final float meltMetersPerDegreeDay;
    private final float maxDepth;
    private final float troddenShare;

    // Taking
    private final String blockName;
    private final String ballItemName;

    // Sound
    private final SoundSurfaceStruct soundSurfaceStruct;

    // Constructor \\

    public SnowData(
            String snowName,
            short snowID,
            Color color,
            float freezingTemperature,
            float freezingRange,
            float fallMetersPerDay,
            float settleSharePerDay,
            float meltMetersPerDegreeDay,
            float maxDepth,
            float troddenShare,
            String blockName,
            String ballItemName,
            SoundSurfaceStruct soundSurfaceStruct) {

        // Identity
        this.snowName = snowName;
        this.snowID = snowID;

        // Look
        this.color = color;

        // Freezing
        this.freezingTemperature = freezingTemperature;
        this.freezingRange = freezingRange;

        // Lying
        this.fallMetersPerDay = fallMetersPerDay;
        this.settleSharePerDay = settleSharePerDay;
        this.meltMetersPerDegreeDay = meltMetersPerDegreeDay;
        this.maxDepth = maxDepth;
        this.troddenShare = troddenShare;

        // Taking
        this.blockName = blockName;
        this.ballItemName = ballItemName;

        // Sound
        this.soundSurfaceStruct = soundSurfaceStruct;
    }

    // Accessible \\

    public String getSnowName() {
        return snowName;
    }

    public short getSnowID() {
        return snowID;
    }

    public Color getColor() {
        return color;
    }

    public float getFreezingTemperature() {
        return freezingTemperature;
    }

    public float getFreezingRange() {
        return freezingRange;
    }

    public float getFallMetersPerDay() {
        return fallMetersPerDay;
    }

    public float getSettleSharePerDay() {
        return settleSharePerDay;
    }

    public float getMeltMetersPerDegreeDay() {
        return meltMetersPerDegreeDay;
    }

    public float getMaxDepth() {
        return maxDepth;
    }

    public float getTroddenShare() {
        return troddenShare;
    }

    public String getBlockName() {
        return blockName;
    }

    public String getBallItemName() {
        return ballItemName;
    }

    public SoundSurfaceStruct getSoundSurface() {
        return soundSurfaceStruct;
    }
}
