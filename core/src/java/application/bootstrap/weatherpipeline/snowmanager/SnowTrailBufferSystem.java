package application.bootstrap.weatherpipeline.snowmanager;

import java.nio.ByteBuffer;

import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.snow.SnowInstance;
import application.bootstrap.weatherpipeline.snow.SnowTileStruct;
import application.bootstrap.weatherpipeline.snow.SnowTrailStruct;
import application.bootstrap.weatherpipeline.util.SnowUtility;
import application.bootstrap.worldpipeline.grid.GridInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector4;
import engine.util.memory.BufferUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SnowTrailBufferSystem extends SystemPackage {

    /*
     * Keeps each grid's trail texture showing the tiles of the trail about its
     * focal entity. The texture repeats over the world, so a block always
     * falls on the same tile of it and walking on uploads only the row or
     * column walked into, and those only where a trail was pressed or another
     * block's trail has to be wiped. Tiles pressed this frame follow at once.
     */

    // Internal
    private TextureManager textureManager;

    // Upload
    private ByteBuffer tileBuffer;
    private ByteBuffer untouchedBuffer;

    // Internal \\

    @Override
    protected void create() {

        // Upload
        this.tileBuffer = BufferUtility.newByteBuffer(WeatherSetting.SNOW_TRAIL_TILE_BYTES);
        this.untouchedBuffer = BufferUtility.newByteBuffer(WeatherSetting.SNOW_TRAIL_TILE_BYTES);
    }

    @Override
    protected void get() {
        this.textureManager = get(TextureManager.class);
    }

    // Follow \\

    boolean follow(
            GridInstance gridInstance,
            SnowInstance snowInstance,
            SnowTrailStruct snowTrailStruct,
            ObjectArrayList<SnowTileStruct> pressedSnowTileStructs) {

        long chunkCoordinate = gridInstance.getFocalEntity().getWorldPositionStruct().getChunkCoordinate();
        Vector3 position = gridInstance.getFocalEntity().getWorldPositionStruct().getPosition();
        int blockX = Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE
                + (int) Math.floor(position.x);
        int blockZ = Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE
                + (int) Math.floor(position.z);

        if (!snowInstance.isTrailOpen()) {
            snowInstance.openTrail(textureManager.createTexture2D(
                    WeatherSetting.SNOW_TRAIL_SIDE, WeatherSetting.SNOW_TRAIL_SIDE,
                    EngineSetting.GL_REPEAT, EngineSetting.GL_NEAREST));
            showWindow(gridInstance, snowInstance, snowTrailStruct, blockX, blockZ, false);
        } else if (blockX != snowInstance.getTrailBlockX() || blockZ != snowInstance.getTrailBlockZ())
            showWindow(gridInstance, snowInstance, snowTrailStruct, blockX, blockZ, true);

        for (int i = 0; i < pressedSnowTileStructs.size(); i++)
            showPressed(snowInstance, pressedSnowTileStructs.get(i), snowTrailStruct);

        Vector4 trail = snowInstance.getTrail();
        int fallUnits = snowTrailStruct.getFallUnits();
        boolean moved = trail.x != fallUnits || trail.y != WeatherSetting.SNOW_TRAIL_REACH_BLOCKS;

        trail.set(fallUnits, WeatherSetting.SNOW_TRAIL_REACH_BLOCKS, 0f, 0f);

        return moved;
    }

    void close(SnowInstance snowInstance) {
        if (snowInstance.isTrailOpen()) {
            textureManager.deleteTexture2D(snowInstance.getTrailTexture());
            snowInstance.openTrail(EngineSetting.GL_HANDLE_NONE);
        }
    }

    // Window \\

    private void showWindow(
            GridInstance gridInstance,
            SnowInstance snowInstance,
            SnowTrailStruct snowTrailStruct,
            int blockX,
            int blockZ,
            boolean held) {

        int half = WeatherSetting.SNOW_TRAIL_WINDOW_HALF_TILES;
        int heldX = snowInstance.getTrailBlockX();
        int heldZ = snowInstance.getTrailBlockZ();

        snowInstance.centerTrail(blockX, blockZ);

        for (int z = blockZ - half; z < blockZ + half; z++)
            for (int x = blockX - half; x < blockX + half; x++)
                if (!held || !isWithin(x - heldX) || !isWithin(z - heldZ))
                    showTile(
                            snowInstance, snowTrailStruct,
                            snowTrailStruct.getTile(SnowUtility.resolveBlockCoordinate(
                            gridInstance.getWorldHandle(), 0L, x, z)), x, z);
    }

    // Tiles \\

    private void showPressed(
            SnowInstance snowInstance,
            SnowTileStruct snowTileStruct,
            SnowTrailStruct snowTrailStruct) {

        long blockCoordinate = snowTileStruct.getBlockCoordinate();

        if (snowTrailStruct.getTile(blockCoordinate) != snowTileStruct)
            return;

        int x = Coordinate2Long.unpackX(blockCoordinate);
        int z = Coordinate2Long.unpackY(blockCoordinate);

        if (isWithin(x - snowInstance.getTrailBlockX()) && isWithin(z - snowInstance.getTrailBlockZ()))
            showTile(snowInstance, snowTrailStruct, snowTileStruct, x, z);
    }

    private void showTile(
            SnowInstance snowInstance,
            SnowTrailStruct snowTrailStruct,
            SnowTileStruct snowTileStruct,
            int x,
            int z) {

        int tileX = x & WeatherSetting.SNOW_TRAIL_WINDOW_MASK;
        int tileZ = z & WeatherSetting.SNOW_TRAIL_WINDOW_MASK;
        int tile = tileZ * WeatherSetting.SNOW_TRAIL_WINDOW_TILES + tileX;
        boolean shown = snowTileStruct != null && !snowTrailStruct.isFilled(snowTileStruct);

        if (!shown && !snowInstance.isTrailTileShown(tile))
            return;

        if (shown)
            tileBuffer.clear().put(snowTileStruct.getTexels());

        textureManager.updateTexture2D(
                snowInstance.getTrailTexture(),
                tileX * WeatherSetting.SNOW_TRAIL_TILE_SIDE, tileZ * WeatherSetting.SNOW_TRAIL_TILE_SIDE,
                WeatherSetting.SNOW_TRAIL_TILE_SIDE, WeatherSetting.SNOW_TRAIL_TILE_SIDE,
                shown ? tileBuffer : untouchedBuffer);
        snowInstance.setTrailTileShown(tile, shown);
    }

    private boolean isWithin(int away) {
        return away >= -WeatherSetting.SNOW_TRAIL_WINDOW_HALF_TILES
                && away < WeatherSetting.SNOW_TRAIL_WINDOW_HALF_TILES;
    }
}
