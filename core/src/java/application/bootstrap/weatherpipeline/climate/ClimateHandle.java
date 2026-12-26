package application.bootstrap.weatherpipeline.climate;

import application.bootstrap.weatherpipeline.WeatherSetting;
import engine.root.EngineSetting;
import engine.root.HandlePackage;

public class ClimateHandle extends HandlePackage {

    /*
     * Reads one planet's climate: how wet a place is, and what share of all
     * the planet's air rises less than the air of a place, or blows less than
     * it among air that rises alike. Nothing changes it once it is handed out,
     * so any thread may read it.
     */

    // Internal
    private ClimateData climateData;

    // Constructor \\

    public void constructor(ClimateData climateData) {
        this.climateData = climateData;
    }

    // Wetness \\

    public float sampleWetness(double longitude, double latitude) {

        byte[] wetness = climateData.getWetness();
        int columns = WeatherSetting.CLIMATE_COLUMNS;
        double x = longitude / EngineSetting.FULL_TURN_RADIANS_DOUBLE * columns
                - EngineSetting.CELL_CENTER_OFFSET_DOUBLE;
        double y = (latitude / Math.PI + EngineSetting.HALF_DOUBLE) * WeatherSetting.CLIMATE_ROWS
                - EngineSetting.CELL_CENTER_OFFSET_DOUBLE;
        int column = (int) Math.floor(x);
        int row = (int) Math.floor(y);
        float shareX = (float) (x - column);
        float shareY = (float) (y - row);
        int left = Math.floorMod(column, columns);
        int right = Math.floorMod(column + 1, columns);
        int lower = Math.clamp(row, 0, WeatherSetting.CLIMATE_ROWS - 1) * columns;
        int upper = Math.clamp(row + 1, 0, WeatherSetting.CLIMATE_ROWS - 1) * columns;
        float below = wetness[lower + left] + (wetness[lower + right] - wetness[lower + left]) * shareX;
        float above = wetness[upper + left] + (wetness[upper + right] - wetness[upper + left]) * shareX;

        return (below + (above - below) * shareY) / Byte.MAX_VALUE;
    }

    // Distribution \\

    public float resolveSeverity(float lift) {

        float[] liftQuantiles = climateData.getLiftQuantiles();

        return resolveShare(liftQuantiles, 0, liftQuantiles.length, lift);
    }

    public float resolveBreeze(float severity, float speed) {

        float[] breezeQuantiles = climateData.getBreezeQuantiles();
        int quantiles = WeatherSetting.CLIMATE_BREEZE_QUANTILES;
        float bin = Math.clamp(
                severity * WeatherSetting.CLIMATE_BREEZE_BINS - EngineSetting.CELL_CENTER_OFFSET, 0f,
                WeatherSetting.CLIMATE_BREEZE_BINS - 1f);
        int calmer = (int) bin;
        int rougher = Math.min(calmer + 1, WeatherSetting.CLIMATE_BREEZE_BINS - 1);
        float below = resolveShare(breezeQuantiles, calmer * quantiles, quantiles, speed);
        float above = resolveShare(breezeQuantiles, rougher * quantiles, quantiles, speed);

        return below + (above - below) * (bin - calmer);
    }

    private float resolveShare(float[] quantiles, int offset, int count, float value) {

        int low = 0;
        int high = count - 1;

        if (value <= quantiles[offset])
            return 0f;

        if (value >= quantiles[offset + high])
            return 1f;

        while (high - low > 1) {

            int middle = (low + high) >>> 1;

            if (quantiles[offset + middle] <= value)
                low = middle;
            else
                high = middle;
        }

        float from = quantiles[offset + low];
        float to = quantiles[offset + high];

        return (low + (value - from) / (to - from)) / (count - 1f);
    }

    // Accessible \\

    public int getBeltCount() {
        return climateData.getBeltCount();
    }

    public int getLandRevision() {
        return climateData.getLandRevision();
    }
}
