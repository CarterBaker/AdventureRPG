package application.bootstrap.weatherpipeline.weather;

import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;

public class WeatherGasStruct extends StructPackage {

    /*
     * The gas one weather fills the air with: its color, how much of what lies
     * behind each metre of it is hidden at sea level, how unevenly it gathers
     * into banks from 0 to 1, and the height in metres it thins to a third
     * over. A weather with clear air has a density of 0.
     */

    // Internal
    private final Vector3 color;
    private final float density;
    private final float swirl;
    private final float height;

    // Constructor \\

    public WeatherGasStruct(Vector3 color, float density, float swirl, float height) {

        // Internal
        this.color = color;
        this.density = density;
        this.swirl = swirl;
        this.height = height;
    }

    // Accessible \\

    public Vector3 getColor() {
        return color;
    }

    public float getDensity() {
        return density;
    }

    public float getSwirl() {
        return swirl;
    }

    public float getHeight() {
        return height;
    }
}
