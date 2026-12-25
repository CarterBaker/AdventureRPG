package application.bootstrap.weatherpipeline.snow;

import application.bootstrap.soundpipeline.soundcue.SoundSurfaceStruct;
import engine.graphics.color.Color;
import engine.root.HandlePackage;

public class SnowHandle extends HandlePackage {

    /*
     * Wrapper over a kind of snow's data. Registered and owned by SnowManager
     * for the engine lifetime.
     */

    // Internal
    private SnowData snowData;

    // Constructor \\

    public void constructor(SnowData snowData) {
        this.snowData = snowData;
    }

    // Accessible \\

    public String getSnowName() {
        return snowData.getSnowName();
    }

    public short getSnowID() {
        return snowData.getSnowID();
    }

    public Color getColor() {
        return snowData.getColor();
    }

    public float getFreezingTemperature() {
        return snowData.getFreezingTemperature();
    }

    public float getFreezingRange() {
        return snowData.getFreezingRange();
    }

    public float getFallMetersPerDay() {
        return snowData.getFallMetersPerDay();
    }

    public float getSettleSharePerDay() {
        return snowData.getSettleSharePerDay();
    }

    public float getMeltMetersPerDegreeDay() {
        return snowData.getMeltMetersPerDegreeDay();
    }

    public float getMaxDepth() {
        return snowData.getMaxDepth();
    }

    public float getTroddenShare() {
        return snowData.getTroddenShare();
    }

    public String getBlockName() {
        return snowData.getBlockName();
    }

    public String getBallItemName() {
        return snowData.getBallItemName();
    }

    public SoundSurfaceStruct getSoundSurface() {
        return snowData.getSoundSurface();
    }
}
