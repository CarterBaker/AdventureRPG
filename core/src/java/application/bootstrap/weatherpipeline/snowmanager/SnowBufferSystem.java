package application.bootstrap.weatherpipeline.snowmanager;

import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.snow.SnowHandle;
import application.bootstrap.weatherpipeline.snow.SnowInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector4Int;

class SnowBufferSystem extends SystemPackage {

    /*
     * Pushes one grid's snow to its SnowData UBO: every depth packed into a
     * byte, four to an int, where the window of nodes stands, the snow's own
     * color and scale and how much has fallen by the trail's clock. The window's origin is kept on the side of the
     * world's seam its focal entity stands on, and is all zero while no snow
     * is known, which the shaders read as bare ground.
     */

    // Internal
    private UBOManager uboManager;

    // Internal \\

    @Override
    protected void get() {
        this.uboManager = get(UBOManager.class);
    }

    // Window \\

    boolean resolveWindow(GridInstance gridInstance, SnowInstance snowInstance) {

        Vector4Int window = snowInstance.getWindow();
        long chunkCoordinate = gridInstance.getActiveChunkCoordinate();
        int originChunkX = window.x;
        int originChunkZ = window.y;
        int active = window.z;

        if (snowInstance.isLying())
            window.set(
                    nearSeam(snowInstance.getShownPack().getOriginChunkX(), Coordinate2Long.unpackX(chunkCoordinate),
                    gridInstance.getWorldHandle().getWorldScale().x),
                    nearSeam(snowInstance.getShownPack().getOriginChunkZ(), Coordinate2Long.unpackY(chunkCoordinate),
                    gridInstance.getWorldHandle().getWorldScale().y),
                    1, 0);
        else
            window.set(0, 0, 0, 0);

        return originChunkX != window.x || originChunkZ != window.y || active != window.z;
    }

    private int nearSeam(int originChunk, int chunk, int spanBlocks) {

        int span = spanBlocks / EngineSetting.CHUNK_SIZE;
        int centerChunk = originChunk + WeatherSetting.SNOW_NODE_HALF_SIDE * WeatherSetting.SNOW_NODE_CHUNKS;

        return originChunk + Math.round((chunk - centerChunk) / (float) span) * span;
    }

    // Push \\

    void pushData(GridInstance gridInstance, SnowInstance snowInstance) {

        UBOInstance uboInstance = gridInstance.getSnowDataUBO();

        if (snowInstance.isLying())
            packLevels(snowInstance);

        uboInstance.updateUniform(WeatherSetting.UNIFORM_SNOW_PACK, snowInstance.getPackedLevels());
        uboInstance.updateUniform(WeatherSetting.UNIFORM_SNOW_WINDOW, snowInstance.getWindow());
        uboInstance.updateUniform(WeatherSetting.UNIFORM_SNOW_SURFACE, snowInstance.getSurface());
        uboInstance.updateUniform(WeatherSetting.UNIFORM_SNOW_TRAIL, snowInstance.getTrail());

        uboManager.push(uboInstance);
        snowInstance.markPushed();
    }

    private void packLevels(SnowInstance snowInstance) {

        SnowHandle snowHandle = snowInstance.getSnowHandle();
        Color color = snowHandle.getColor();
        Vector4Int[] packedLevels = snowInstance.getPackedLevels();

        snowInstance.getSurface().set(color.r, color.g, color.b, snowHandle.getTroddenShare());

        for (int i = 0; i < packedLevels.length; i++) {

            int level = i * WeatherSetting.SNOW_VECTOR_LEVELS;

            packedLevels[i].set(
                    packInt(snowInstance, level),
                    packInt(snowInstance, level + WeatherSetting.SNOW_LEVELS_PER_INT),
                    packInt(snowInstance, level + WeatherSetting.SNOW_LEVELS_PER_INT * EngineSetting.AXIS_Z),
                    packInt(snowInstance, level + WeatherSetting.SNOW_LEVELS_PER_INT * EngineSetting.AXIS_COUNT));
        }
    }

    private int packInt(SnowInstance snowInstance, int firstLevel) {

        int packed = 0;

        for (int i = 0; i < WeatherSetting.SNOW_LEVELS_PER_INT; i++)
            packed |= Math.round(snowInstance.getLevelDepth(firstLevel + i) / WeatherSetting.SNOW_DEPTH_LIMIT_METERS
                    * WeatherSetting.SNOW_LEVEL_MASK) << (i * WeatherSetting.SNOW_LEVEL_BITS);

        return packed;
    }
}
