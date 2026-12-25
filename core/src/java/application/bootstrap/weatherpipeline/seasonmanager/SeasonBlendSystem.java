package application.bootstrap.weatherpipeline.seasonmanager;

import application.bootstrap.calendarpipeline.calendar.SeasonCycleStruct;
import application.bootstrap.calendarpipeline.calendar.SeasonKeyframeStruct;
import application.bootstrap.calendarpipeline.calendar.SeasonRangeStruct;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.weatherpipeline.season.SeasonHandle;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SeasonBlendSystem extends SystemPackage {

    /*
     * Resolves where the year sits between the active calendar's season
     * keyframes once per frame, from the clock's continuous visual year
     * progress, and exposes the two surrounding seasons and the eased blend
     * between them. Every season-driven value — temperature, sky palette,
     * anything else — blends through this one result, so nothing steps at a
     * season boundary. Rebuilds itself whenever the clock takes on another
     * planet's seasons, so moving there needs no extra call.
     */

    // Internal
    private ClockManager clockManager;
    private SeasonManager seasonManager;

    // Calendar
    private SeasonCycleStruct seasonCycleStruct;
    private SeasonKeyframeStruct seasonKeyframeStruct;
    private SeasonHandle[] keyframeSeasons;

    // Blend
    private int[] blendIndexScratch;
    private SeasonHandle previousSeasonHandle;
    private SeasonHandle nextSeasonHandle;
    private float blendFactor;

    // Sampling
    private int[] sampleIndexScratch;

    // Internal \\

    @Override
    protected void create() {

        // Blend
        this.blendIndexScratch = new int[EngineSetting.RANGE_ENDS];

        // Sampling
        this.sampleIndexScratch = new int[EngineSetting.RANGE_ENDS];
    }

    @Override
    protected void get() {

        this.clockManager = get(ClockManager.class);
        this.seasonManager = get(SeasonManager.class);
    }

    @Override
    protected void awake() {
        resolveBlend();
    }

    @Override
    protected void update() {
        resolveBlend();
    }

    // Cycle \\

    private void assignSeasonCycle(SeasonCycleStruct seasonCycleStruct) {

        this.seasonCycleStruct = seasonCycleStruct;
        this.seasonKeyframeStruct = seasonCycleStruct.getSeasonKeyframes();

        ObjectArrayList<SeasonRangeStruct> seasons = seasonCycleStruct.getSeasons();
        int[] order = seasonKeyframeStruct.getOrder();
        int count = seasonKeyframeStruct.getCount();

        this.keyframeSeasons = new SeasonHandle[count];

        for (int i = 0; i < count; i++)
            keyframeSeasons[i] = seasonManager.getSeasonHandleFromSeasonName(seasons.get(order[i]).getName());
    }

    // Blend \\

    private void resolveBlend() {

        SeasonCycleStruct activeSeasonCycleStruct = clockManager.getClockHandle().getSeasonCycle();

        if (activeSeasonCycleStruct != seasonCycleStruct)
            assignSeasonCycle(activeSeasonCycleStruct);

        double yearProgress = clockManager.getClockHandle().getVisualYearProgress();
        double eased = seasonKeyframeStruct.resolveEasedT(yearProgress, blendIndexScratch);

        this.previousSeasonHandle = keyframeSeasons[blendIndexScratch[0]];
        this.nextSeasonHandle = keyframeSeasons[blendIndexScratch[1]];
        this.blendFactor = (float) eased;
    }

    // Sampling \\

    void sampleClimate(double yearProgress, int index, float[] baseTemperatures, float[] temperatureVariances) {

        float share = (float) seasonKeyframeStruct.resolveEasedT(yearProgress, sampleIndexScratch);
        SeasonHandle fromSeasonHandle = keyframeSeasons[sampleIndexScratch[0]];
        SeasonHandle toSeasonHandle = keyframeSeasons[sampleIndexScratch[1]];

        baseTemperatures[index] = fromSeasonHandle.getBaseTemperature()
                + (toSeasonHandle.getBaseTemperature() - fromSeasonHandle.getBaseTemperature()) * share;
        temperatureVariances[index] = fromSeasonHandle.getTemperatureVariance()
                + (toSeasonHandle.getTemperatureVariance() - fromSeasonHandle.getTemperatureVariance()) * share;
    }

    // Utility \\

    private float lerp(float from, float to) {
        return from + (to - from) * blendFactor;
    }

    // Accessible \\

    SeasonHandle getPreviousSeason() {
        return previousSeasonHandle;
    }

    SeasonHandle getNextSeason() {
        return nextSeasonHandle;
    }

    float getBlendFactor() {
        return blendFactor;
    }

    float getBaseTemperature() {
        return lerp(previousSeasonHandle.getBaseTemperature(), nextSeasonHandle.getBaseTemperature());
    }

    float getTemperatureVariance() {
        return lerp(previousSeasonHandle.getTemperatureVariance(), nextSeasonHandle.getTemperatureVariance());
    }
}
