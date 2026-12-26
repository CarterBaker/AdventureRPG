package application.bootstrap.weatherpipeline.precipitation;

import application.bootstrap.weatherpipeline.WeatherSetting;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.mathematics.vectors.Vector4;
import engine.util.mathematics.vectors.Vector4Int;

public class PrecipitationInstance extends InstancePackage {

    /*
     * One grid's precipitation: intensity, snow share, drift wind, how far around the viewer a vehicle keeps it off,
     * and a ring buffer of column tops around the focal entity so rain and snow stop at the first block or item.
     * Heights are sub-voxels, PRECIPITATION_HEIGHTS_PER_BLOCK to a block, packed exactly as the PrecipitationData UBO
     * reads them, and unknown columns read as sheltered.
     */

    // Map
    private int[] columnKeyX;
    private int[] columnKeyZ;
    private Vector4Int[] packedColumns;
    private int refreshCursor;

    // Window
    private Vector4Int window;

    // State
    private Vector4 state;
    private float shelterReach;

    // Constructor \\

    public void constructor() {

        int mapSize = WeatherSetting.PRECIPITATION_MAP_SIZE;
        int columnCount = mapSize * mapSize;
        int vectorCount = WeatherSetting.PRECIPITATION_COLUMN_VECTORS;

        // Map
        this.columnKeyX = new int[columnCount];
        this.columnKeyZ = new int[columnCount];
        this.packedColumns = new Vector4Int[vectorCount];

        for (int i = 0; i < vectorCount; i++)
            packedColumns[i] = new Vector4Int();

        for (int slot = 0; slot < columnCount; slot++)
            clearColumn(slot);

        this.refreshCursor = 0;

        // Window
        this.window = new Vector4Int();

        // State
        this.state = new Vector4();
    }

    // Columns \\

    public boolean isColumnCurrent(int slot, int columnX, int columnZ) {
        return columnKeyX[slot] == columnX && columnKeyZ[slot] == columnZ;
    }

    public void setColumn(int slot, int columnX, int columnZ, int columnTop) {

        columnKeyX[slot] = columnX;
        columnKeyZ[slot] = columnZ;
        writeHeight(slot, Math.min(columnTop, WeatherSetting.PRECIPITATION_UNKNOWN_HEIGHT));
    }

    public void clearColumn(int slot) {

        columnKeyX[slot] = WeatherSetting.PRECIPITATION_UNASSIGNED_COLUMN;
        columnKeyZ[slot] = WeatherSetting.PRECIPITATION_UNASSIGNED_COLUMN;
        writeHeight(slot, WeatherSetting.PRECIPITATION_UNKNOWN_HEIGHT);
    }

    public int advanceRefreshCursor() {

        int slot = refreshCursor;

        refreshCursor = (refreshCursor + 1) % columnKeyX.length;

        return slot;
    }

    // Packing \\

    private void writeHeight(int slot, int height) {

        int intIndex = slot / WeatherSetting.PRECIPITATION_HEIGHTS_PER_INT;
        int shift = (slot % WeatherSetting.PRECIPITATION_HEIGHTS_PER_INT) * WeatherSetting.PRECIPITATION_HEIGHT_BITS;
        Vector4Int vector = packedColumns[intIndex / WeatherSetting.PRECIPITATION_INTS_PER_VECTOR];
        int component = intIndex % WeatherSetting.PRECIPITATION_INTS_PER_VECTOR;

        int packed = readComponent(vector, component);

        packed &= ~(WeatherSetting.PRECIPITATION_HEIGHT_MASK << shift);
        packed |= (height & WeatherSetting.PRECIPITATION_HEIGHT_MASK) << shift;

        writeComponent(vector, component, packed);
    }

    private int readComponent(Vector4Int vector, int component) {
        return switch (component) {
            case EngineSetting.AXIS_X -> vector.x;
            case EngineSetting.AXIS_Y -> vector.y;
            case EngineSetting.AXIS_Z -> vector.z;
            default -> vector.w;
        };
    }

    private void writeComponent(Vector4Int vector, int component, int value) {
        switch (component) {
            case EngineSetting.AXIS_X -> vector.x = value;
            case EngineSetting.AXIS_Y -> vector.y = value;
            case EngineSetting.AXIS_Z -> vector.z = value;
            default -> vector.w = value;
        }
    }

    // Window \\

    public void setWindow(int windowX, int windowZ, int frameX, int frameZ) {
        window.set(windowX, windowZ, frameX, frameZ);
    }

    // State \\

    public void setState(float intensity, float snow, float windX, float windZ) {
        state.set(intensity, snow, windX, windZ);
    }

    public void setShelterReach(float shelterReach) {
        this.shelterReach = shelterReach;
    }

    public boolean isFalling() {
        return state.x > 0f;
    }

    // Accessible \\

    public Vector4Int[] getPackedColumns() {
        return packedColumns;
    }

    public Vector4Int getWindow() {
        return window;
    }

    public Vector4 getState() {
        return state;
    }

    public float getShelterReach() {
        return shelterReach;
    }
}
