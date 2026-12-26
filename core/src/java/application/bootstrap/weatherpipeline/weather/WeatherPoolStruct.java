package application.bootstrap.weatherpipeline.weather;

import application.bootstrap.weatherpipeline.WeatherSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WeatherPoolStruct extends StructPackage {

    /*
     * The weathers one biome has in one season, each with its chance, and the
     * pick among them for the air over a place. They stand in three tiers,
     * fair, dull and falling, each as wide as the chances in it, and how
     * unsettled the air is names the tier. A fair or a dull tier runs from
     * its stillest weather to its windiest and is picked by the wind, so fog
     * and heat lie in still air and windy days round the lows; a falling tier
     * runs from its lightest to its heaviest, so rain hardens toward the
     * heart of a front. Both shares are even over the planet, so every
     * weather keeps the chance it was given.
     */

    // Pool
    private final ObjectArrayList<WeatherHandle> weatherHandles;
    private final FloatArrayList chances;

    // Tiers
    private final int[] tierEnds;
    private final float[] tierChances;
    private float totalChance;

    // Constructor \\

    public WeatherPoolStruct() {

        // Pool
        this.weatherHandles = new ObjectArrayList<>();
        this.chances = new FloatArrayList();

        // Tiers
        this.tierEnds = new int[WeatherSetting.WEATHER_TIER_COUNT];
        this.tierChances = new float[WeatherSetting.WEATHER_TIER_COUNT];
    }

    // Management \\

    public void add(WeatherHandle weatherHandle, float chance) {

        float weight = Math.max(0f, chance);
        int tier = resolveTier(weatherHandle);
        int first = tier == 0 ? 0 : tierEnds[tier - 1];
        int index = tierEnds[tier];

        while (index > first && resolveOrder(weatherHandles.get(index - 1), tier) > resolveOrder(weatherHandle, tier))
            index--;

        weatherHandles.add(index, weatherHandle);
        chances.add(index, weight);
        tierChances[tier] += weight;
        totalChance += weight;

        for (int i = tier; i < WeatherSetting.WEATHER_TIER_COUNT; i++)
            tierEnds[i]++;
    }

    private int resolveTier(WeatherHandle weatherHandle) {

        if (weatherHandle.getPrecipitationIntensity() > 0f)
            return WeatherSetting.WEATHER_TIER_FALLING;

        return weatherHandle.getSeverity() < WeatherSetting.WEATHER_DULL_SEVERITY
                ? WeatherSetting.WEATHER_TIER_FAIR
                : WeatherSetting.WEATHER_TIER_DULL;
    }

    private float resolveOrder(WeatherHandle weatherHandle, int tier) {
        return tier == WeatherSetting.WEATHER_TIER_FALLING
                ? weatherHandle.getSeverity()
                : weatherHandle.getWindSpeedScale();
    }

    // Pick \\

    public WeatherHandle pick(float severity, float breeze) {

        float target = severity * totalChance;
        int tier = 0;

        while (tier < WeatherSetting.WEATHER_TIER_COUNT - 1 && target >= tierChances[tier]) {
            target -= tierChances[tier];
            tier++;
        }

        while (tier > 0 && tierChances[tier] <= 0f)
            tier--;

        if (tier != WeatherSetting.WEATHER_TIER_FALLING)
            target = breeze * tierChances[tier];

        int last = tierEnds[tier] - 1;
        int index = tier == 0 ? 0 : tierEnds[tier - 1];

        while (index < last && target > chances.getFloat(index)) {
            target -= chances.getFloat(index);
            index++;
        }

        return weatherHandles.get(index);
    }

    // Accessible \\

    public int size() {
        return weatherHandles.size();
    }

    public WeatherHandle getWeatherHandle(int index) {
        return weatherHandles.get(index);
    }

    public float getChance(int index) {
        return chances.getFloat(index);
    }

    public float getTotalChance() {
        return totalChance;
    }
}
