package application.bootstrap.entitypipeline.species;

import engine.root.DataPackage;
import engine.util.mathematics.vectors.Vector2;

public class SpeciesData extends DataPackage {

    /*
     * Immutable definition of what one kind of body lives through: the
     * particle its lungs need, none for a body without lungs, whether it
     * breathes water, the particles that poison it, and the least and most
     * temperature, in degrees Celsius, and pressure, in pascals, it bears.
     * Temperature is borne two ways: as one dressed for where it lives does,
     * and undressed, which is where what a body wears starts counting from.
     * Owned by SpeciesHandle for the engine lifetime.
     */

    // Identity
    private final String speciesName;
    private final short speciesID;

    // Breath
    private final SpeciesTraceStruct breathSpeciesTraceStruct;
    private final boolean breathesWater;
    private final SpeciesTraceStruct[] poisonSpeciesTraceStructs;

    // Climate
    private final Vector2 temperatureRange;
    private final Vector2 undressedRange;
    private final Vector2 pressureRange;

    // Constructor \\

    public SpeciesData(
            String speciesName,
            short speciesID,
            SpeciesTraceStruct breathSpeciesTraceStruct,
            boolean breathesWater,
            SpeciesTraceStruct[] poisonSpeciesTraceStructs,
            Vector2 temperatureRange,
            Vector2 undressedRange,
            Vector2 pressureRange) {

        // Identity
        this.speciesName = speciesName;
        this.speciesID = speciesID;

        // Breath
        this.breathSpeciesTraceStruct = breathSpeciesTraceStruct;
        this.breathesWater = breathesWater;
        this.poisonSpeciesTraceStructs = poisonSpeciesTraceStructs;

        // Climate
        this.temperatureRange = temperatureRange;
        this.undressedRange = undressedRange;
        this.pressureRange = pressureRange;
    }

    // Accessible \\

    public String getSpeciesName() {
        return speciesName;
    }

    public short getSpeciesID() {
        return speciesID;
    }

    public SpeciesTraceStruct getBreathSpeciesTraceStruct() {
        return breathSpeciesTraceStruct;
    }

    public boolean breathesWater() {
        return breathesWater;
    }

    public SpeciesTraceStruct[] getPoisonSpeciesTraceStructs() {
        return poisonSpeciesTraceStructs;
    }

    public Vector2 getTemperatureRange() {
        return temperatureRange;
    }

    public Vector2 getUndressedRange() {
        return undressedRange;
    }

    public Vector2 getPressureRange() {
        return pressureRange;
    }
}
