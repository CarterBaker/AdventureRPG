package application.bootstrap.weatherpipeline.snow;

import java.util.Arrays;

import application.bootstrap.weatherpipeline.WeatherSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class SnowTileStruct extends StructPackage {

    /*
     * The trail pressed into the snow over one block of ground, a texel to a
     * sub-voxel column exactly as the trail texture holds it: the snow left
     * standing there, how much had fallen by then, and the height of the
     * ground it was pressed on. A texel of zero is snow nobody has touched.
     */

    // Identity
    private long blockCoordinate;
    private boolean pressed;
    private double pressedFall;

    // Texels
    private final byte[] texels;

    // Constructor \\

    public SnowTileStruct() {
        this.texels = new byte[WeatherSetting.SNOW_TRAIL_TILE_BYTES];
    }

    // Management \\

    public void place(long blockCoordinate) {

        this.blockCoordinate = blockCoordinate;
        clear();
    }

    public void clear() {

        this.pressed = false;
        Arrays.fill(texels, (byte) 0);
    }

    public void press(double fallen) {

        this.pressed = true;
        this.pressedFall = fallen;
    }

    public void setTexel(int texel, int left, int fall, int level) {

        texels[texel] = (byte) left;
        texels[texel + 1] = (byte) fall;
        texels[texel + EngineSetting.AXIS_Z] = (byte) level;
    }

    public void setLevel(int texel, int level) {
        texels[texel + EngineSetting.AXIS_Z] = (byte) level;
    }

    // Accessible \\

    public long getBlockCoordinate() {
        return blockCoordinate;
    }

    public boolean isPressed() {
        return pressed;
    }

    public double getPressedFall() {
        return pressedFall;
    }

    public int getLeft(int texel) {
        return texels[texel] & EngineSetting.PACKED_COLOR_CHANNEL_MASK;
    }

    public int getFall(int texel) {
        return texels[texel + 1] & EngineSetting.PACKED_COLOR_CHANNEL_MASK;
    }

    public int getLevel(int texel) {
        return texels[texel + EngineSetting.AXIS_Z] & EngineSetting.PACKED_COLOR_CHANNEL_MASK;
    }

    public byte[] getTexels() {
        return texels;
    }
}
