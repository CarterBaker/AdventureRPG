package application.bootstrap.weatherpipeline.snow;

import application.bootstrap.weatherpipeline.WeatherSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;

public class SnowTrailStruct extends StructPackage {

    /*
     * Every trail pressed into one world's snow, a tile to a block, and the
     * snow that has fallen there by the trail's own clock. The tiles are kept
     * in the order they were last pressed; past the limit the oldest is given
     * up and its storage pressed again, so a trail walked far away is still
     * there on the way back and the store never grows.
     */

    // Tiles
    private final Long2ObjectLinkedOpenHashMap<SnowTileStruct> blockCoordinate2SnowTileStruct;

    // Fall
    private double fallen;
    private double fallDay;

    // Constructor \\

    public SnowTrailStruct() {
        this.blockCoordinate2SnowTileStruct = new Long2ObjectLinkedOpenHashMap<>(WeatherSetting.SNOW_TRAIL_TILE_LIMIT);
    }

    // Fall \\

    public void advanceFall(double calendarDay, float fallMetersPerDay) {

        double days = calendarDay - fallDay;

        this.fallDay = calendarDay;

        if (days > 0.0)
            this.fallen += Math.min(days * fallMetersPerDay, WeatherSetting.SNOW_TRAIL_FALL_SPAN_METERS);
    }

    // Tiles \\

    public SnowTileStruct getTile(long blockCoordinate) {
        return blockCoordinate2SnowTileStruct.get(blockCoordinate);
    }

    public SnowTileStruct pressTile(long blockCoordinate) {

        SnowTileStruct snowTileStruct = blockCoordinate2SnowTileStruct.getAndMoveToLast(blockCoordinate);

        if (snowTileStruct == null) {

            snowTileStruct = blockCoordinate2SnowTileStruct.size() >= WeatherSetting.SNOW_TRAIL_TILE_LIMIT
                    ? blockCoordinate2SnowTileStruct.removeFirst()
                    : new SnowTileStruct();
            snowTileStruct.place(blockCoordinate);
            blockCoordinate2SnowTileStruct.putAndMoveToLast(blockCoordinate, snowTileStruct);
        }

        if (isFilled(snowTileStruct))
            snowTileStruct.clear();

        snowTileStruct.press(fallen);

        return snowTileStruct;
    }

    public boolean isFilled(SnowTileStruct snowTileStruct) {
        return fallen - snowTileStruct.getPressedFall() > WeatherSetting.SNOW_TRAIL_FALL_SPAN_METERS;
    }

    // Accessible \\

    public int getFallUnits() {
        return (int) (long) (fallen / WeatherSetting.SNOW_TRAIL_FALL_METERS)
                & WeatherSetting.SNOW_TRAIL_FALL_MASK;
    }
}
