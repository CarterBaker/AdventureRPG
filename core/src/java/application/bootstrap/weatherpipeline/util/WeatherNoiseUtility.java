package application.bootstrap.weatherpipeline.util;

import application.bootstrap.weatherpipeline.WeatherSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.NoiseUtility;
import engine.util.mathematics.extras.RandomUtility;

public final class WeatherNoiseUtility extends EngineUtility {

    /*
     * The local weather inside the big systems: showers, gaps and cloud banks
     * a few thousand metres across, a function of the direction from the
     * planet's centre so it runs unbroken round the whole planet. Each belt
     * carries it along with its own wind. Belts slide past one another, which
     * would draw one image out into threads, so two images take turns: each
     * is carried for a while, fades out as the other fades in, and comes back
     * fresh.
     */

    // Sample \\

    public static float sample(
            double x,
            double y,
            double z,
            double radiusChunks,
            double calendarDay,
            double driftRadiansPerDay) {

        double turns = calendarDay / WeatherSetting.WEATHER_NOISE_LIFE_DAYS;
        float first = resolveWeight(turns);
        float second = 1f - first;
        float value = first * sampleImage(x, y, z, radiusChunks, turns, 0L, driftRadiansPerDay)
                + second * sampleImage(
                x, y, z, radiusChunks, turns + EngineSetting.HALF_DOUBLE, WeatherSetting.WEATHER_HASH_SALT_SECONDARY,
                driftRadiansPerDay);

        return value / (float) Math.sqrt(first * first + second * second);
    }

    private static float resolveWeight(double turns) {
        return 1f - Math.abs(EngineSetting.HALVES_PER_WHOLE_FLOAT * (float) (turns - Math.floor(turns)) - 1f);
    }

    private static float sampleImage(
            double x,
            double y,
            double z,
            double radiusChunks,
            double turns,
            long salt,
            double driftRadiansPerDay) {

        double image = Math.floor(turns);
        double angle = (turns - image - EngineSetting.HALF_DOUBLE) * WeatherSetting.WEATHER_NOISE_LIFE_DAYS
                * driftRadiansPerDay;
        double cosAngle = Math.cos(angle);
        double sinAngle = Math.sin(angle);
        double cycles = Math.clamp(
                radiusChunks / WeatherSetting.WEATHER_NOISE_CELL_SIZE,
                WeatherSetting.WEATHER_NOISE_MIN_CYCLES_AROUND_WORLD / EngineSetting.FULL_TURN_RADIANS_DOUBLE,
                WeatherSetting.WEATHER_NOISE_MAX_CYCLES_AROUND_WORLD / EngineSetting.FULL_TURN_RADIANS_DOUBLE);

        return layeredNoise(
                RandomUtility.mix64(WeatherSetting.WEATHER_NOISE_SEED + (long) image) ^ salt,
                (x * cosAngle - z * sinAngle) * cycles,
                (x * sinAngle + z * cosAngle) * cycles,
                y * cycles * WeatherSetting.WEATHER_NOISE_CROSS_STREAM_COMPRESSION);
    }

    // Utility \\

    private static float layeredNoise(long seed, double x, double y, double z) {

        float broad = NoiseUtility.noise3_ImproveXY(
                seed ^ WeatherSetting.WEATHER_HASH_SALT_PRIMARY,
                x * WeatherSetting.WEATHER_NOISE_MACRO_FREQUENCY,
                y * WeatherSetting.WEATHER_NOISE_MACRO_FREQUENCY,
                z * WeatherSetting.WEATHER_NOISE_MACRO_FREQUENCY);
        float fine = NoiseUtility.noise3_ImproveXY(seed, x, y, z);

        return (fine + broad * WeatherSetting.WEATHER_NOISE_MACRO_WEIGHT)
                / (1f + WeatherSetting.WEATHER_NOISE_MACRO_WEIGHT);
    }
}
