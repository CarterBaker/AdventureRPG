package application.bootstrap.weatherpipeline.util;

import application.bootstrap.universepipeline.planet.PlanetAtmosphereStruct;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.PeriodUtility;
import engine.util.mathematics.vectors.Vector2Double;
import engine.util.mathematics.vectors.Vector3Double;

public class ClimateUtility extends EngineUtility {

    /*
     * Where a place stands to the planet's air, and how that air cools with
     * height. A place on a globe is its direction from the centre; a flat
     * world is taken as a globe unrolled, its width one lap and its height
     * from the equator to one pole, back through it to the other and home, so
     * its air wraps as the world does. The air cools by the same degrees for
     * every scale height of the planet's own air, so a mountain on a small
     * world freezes as a mountain does and the air of every planet cools as
     * its own thins, up to the top of its weather, above which it is no
     * colder. Below sea level it stays as it is at the shore, and a world with
     * no air has none to cool.
     */

    // Place \\

    public static void resolveDirection(WorldHandle worldHandle, double blockX, double blockZ, Vector3Double out) {

        if (worldHandle.isGlobe()) {
            GlobeUtility.resolveDirection(worldHandle, blockX, blockZ, out);
            return;
        }

        double longitude = -blockX / worldHandle.getWorldScale().x * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        double latitude = Math.sin(blockZ / worldHandle.getWorldScale().y * EngineSetting.FULL_TURN_RADIANS_DOUBLE)
                * EngineSetting.QUARTER_TURN_RADIANS_DOUBLE;

        setDirection(longitude, latitude, out);
    }

    public static void setDirection(double longitude, double latitude, Vector3Double out) {

        double reach = Math.cos(latitude);

        out.set(Math.sin(longitude) * reach, Math.sin(latitude), Math.cos(longitude) * reach);
    }

    public static void resolveFlatPlace(WorldHandle worldHandle, double longitude, double latitude, Vector2Double out) {
        out.set(
                PeriodUtility.wrapFraction(-longitude / EngineSetting.FULL_TURN_RADIANS_DOUBLE)
                * worldHandle.getWorldScale().x,
                PeriodUtility.wrapFraction(Math.asin(latitude / EngineSetting.QUARTER_TURN_RADIANS_DOUBLE)
                        / EngineSetting.FULL_TURN_RADIANS_DOUBLE) * worldHandle.getWorldScale().y);
    }

    public static double resolveRadiusChunks(WorldHandle worldHandle) {
        return WorldWrapUtility.getCircumferenceBlocks(worldHandle)
                / (EngineSetting.FULL_TURN_RADIANS_DOUBLE * EngineSetting.CHUNK_SIZE);
    }

    // Lapse \\

    public static float resolveLapse(WorldHandle worldHandle, float altitude) {

        PlanetAtmosphereStruct planetAtmosphereStruct = worldHandle.getAtmosphere();

        if (planetAtmosphereStruct.getPressure() <= 0f)
            return 0f;

        float scaleHeights = Math.max(0f, altitude) / planetAtmosphereStruct.getScaleHeight();

        return Math.min(scaleHeights, WeatherSetting.TEMPERATURE_LAPSE_TOP_SCALE_HEIGHTS)
                * WeatherSetting.TEMPERATURE_LAPSE_PER_SCALE_HEIGHT;
    }
}
