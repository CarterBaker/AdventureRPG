package application.bootstrap.weatherpipeline.util;

import application.bootstrap.weatherpipeline.WeatherSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.NoiseUtility;

public final class SkyNoiseUtility extends EngineUtility {

    /*
     * Bakes the sky's soft gradient noise once, so the sky pass reads it
     * instead of summing octaves of noise for every pixel. The map holds a
     * few octaves of the engine's simplex noise over the square the sky's
     * horizontal directions span, which the shader turns with the time of day
     * before it reads; the curve holds the same noise along one line, the
     * second pass the shader runs the first value and the day's variation
     * through. Each is normalised to the mean and spread of the noise it
     * replaced, so the sky's colour shifts by as much as it always did.
     */

    // Bake \\

    public static float[] bakeSkyNoise() {

        int mapSize = WeatherSetting.SKY_NOISE_MAP_SIZE;
        float[] skyNoiseMap = new float[mapSize * mapSize];

        for (int z = 0; z < mapSize; z++) {

            double coordinateZ = resolveMapCoordinate(z, mapSize);

            for (int x = 0; x < mapSize; x++)
                skyNoiseMap[z * mapSize + x] = sampleFractal(
                        WeatherSetting.SKY_NOISE_SEED, resolveMapCoordinate(x, mapSize), coordinateZ);
        }

        normalise(skyNoiseMap, WeatherSetting.SKY_NOISE_MEAN, WeatherSetting.SKY_NOISE_SPREAD);

        return skyNoiseMap;
    }

    public static float[] bakeSkyNoiseCurve() {

        int curveSize = WeatherSetting.SKY_NOISE_CURVE_SIZE;
        float span = WeatherSetting.SKY_NOISE_CURVE_MAX - WeatherSetting.SKY_NOISE_CURVE_MIN;
        float[] skyNoiseCurve = new float[curveSize];

        for (int i = 0; i < curveSize; i++) {

            double along = WeatherSetting.SKY_NOISE_CURVE_MIN
                    + (i + EngineSetting.TEXEL_CENTER_OFFSET) / curveSize * span;

            skyNoiseCurve[i] = sampleFractal(WeatherSetting.SKY_NOISE_CURVE_SEED, along, along);
        }

        normalise(skyNoiseCurve, WeatherSetting.SKY_NOISE_CURVE_MEAN, WeatherSetting.SKY_NOISE_CURVE_SPREAD);

        return skyNoiseCurve;
    }

    // Utility \\

    private static double resolveMapCoordinate(int texel, int mapSize) {
        return ((texel + EngineSetting.TEXEL_CENTER_OFFSET) / mapSize * EngineSetting.HALVES_PER_WHOLE_DOUBLE - 1.0)
                * WeatherSetting.SKY_NOISE_SCALE;
    }

    private static float sampleFractal(long seed, double x, double z) {

        float sum = 0f;
        float amplitude = WeatherSetting.SKY_NOISE_FIRST_AMPLITUDE;
        double frequency = 1.0;

        for (int octave = 0; octave < WeatherSetting.SKY_NOISE_OCTAVES; octave++) {
            sum += amplitude * NoiseUtility.noise2(seed + octave, x * frequency, z * frequency);
            frequency *= WeatherSetting.SKY_NOISE_LACUNARITY;
            amplitude *= WeatherSetting.SKY_NOISE_GAIN;
        }

        return sum;
    }

    private static void normalise(float[] values, float mean, float spread) {

        double sum = 0.0;
        double sumOfSquares = 0.0;

        for (int i = 0; i < values.length; i++) {
            sum += values[i];
            sumOfSquares += (double) values[i] * values[i];
        }

        double valuesMean = sum / values.length;
        double valuesSpread = Math.sqrt(Math.max(sumOfSquares / values.length - valuesMean * valuesMean, 0.0));
        double scale = valuesSpread > 0.0 ? spread / valuesSpread : 0.0;

        for (int i = 0; i < values.length; i++)
            values[i] = (float) (mean + (values[i] - valuesMean) * scale);
    }
}
