package application.bootstrap.weatherpipeline.seasonmanager;

import application.bootstrap.calendarpipeline.calendar.SeasonCycleStruct;
import application.bootstrap.calendarpipeline.calendar.SeasonKeyframeStruct;
import application.bootstrap.weatherpipeline.season.SeasonHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

public class SeasonManager extends ManagerPackage {

    /*
     * Owns the season climate palette, keyed by the names the active calendar
     * defines and loaded on demand like clouds and weathers. SeasonBlendSystem
     * resolves where the year sits between those seasons every frame, so
     * season-driven values blend instead of stepping.
     */

    // Systems
    private SeasonBlendSystem seasonBlendSystem;

    // Palette
    private Object2ObjectOpenHashMap<String, SeasonHandle> seasonName2SeasonHandle;

    // Scratch
    private int[] keyframeIndexScratch;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.seasonName2SeasonHandle = new Object2ObjectOpenHashMap<>();

        // Scratch
        this.keyframeIndexScratch = new int[EngineSetting.RANGE_ENDS];

        // Systems
        this.seasonBlendSystem = create(SeasonBlendSystem.class);

        create(SeasonLoader.class);
    }

    // Management \\

    void addSeason(SeasonHandle seasonHandle) {
        seasonName2SeasonHandle.put(seasonHandle.getSeasonName(), seasonHandle);
    }

    // On-Demand \\

    public void request(String seasonName) {
        ((SeasonLoader) internalLoader).request(seasonName);
    }

    // Season Blend \\

    public SeasonHandle getPreviousSeason() {
        return seasonBlendSystem.getPreviousSeason();
    }

    public SeasonHandle getNextSeason() {
        return seasonBlendSystem.getNextSeason();
    }

    public float getSeasonBlendFactor() {
        return seasonBlendSystem.getBlendFactor();
    }

    public float getBlendedBaseTemperature() {
        return seasonBlendSystem.getBaseTemperature();
    }

    public float getBlendedTemperatureVariance() {
        return seasonBlendSystem.getTemperatureVariance();
    }

    public void sampleClimate(
            double yearProgress,
            int index,
            float[] baseTemperatures,
            float[] temperatureVariances) {
        seasonBlendSystem.sampleClimate(yearProgress, index, baseTemperatures, temperatureVariances);
    }

    public float resolveBaseTemperature(SeasonCycleStruct seasonCycleStruct, double yearProgress) {

        SeasonKeyframeStruct seasonKeyframeStruct = seasonCycleStruct.getSeasonKeyframes();
        float share = (float) seasonKeyframeStruct.resolveEasedT(yearProgress, keyframeIndexScratch);
        float fromTemperature = getKeyframeTemperature(seasonCycleStruct, keyframeIndexScratch[0]);
        float toTemperature = getKeyframeTemperature(seasonCycleStruct, keyframeIndexScratch[1]);

        return fromTemperature + (toTemperature - fromTemperature) * share;
    }

    private float getKeyframeTemperature(SeasonCycleStruct seasonCycleStruct, int keyframe) {
        return getSeasonHandleFromSeasonName(seasonCycleStruct.getSeasons().get(
                seasonCycleStruct.getSeasonKeyframes().getOrder()[keyframe]).getName()).getBaseTemperature();
    }

    // Accessible \\

    public boolean hasSeason(String seasonName) {
        return seasonName2SeasonHandle.containsKey(seasonName);
    }

    public SeasonHandle getSeasonHandleFromSeasonName(String seasonName) {

        SeasonHandle seasonHandle = seasonName2SeasonHandle.get(seasonName);

        if (seasonHandle == null) {
            request(seasonName);
            seasonHandle = seasonName2SeasonHandle.get(seasonName);
        }

        if (seasonHandle == null)
            throwException("No handle registered for season: \"" + seasonName + "\"");

        return seasonHandle;
    }
}
