package application.bootstrap.entitypipeline.species;

import engine.root.HandlePackage;
import engine.util.mathematics.vectors.Vector2;

public class SpeciesHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded species. Registered and owned by
     * SpeciesManager and shared by every race of its kind. Delegates all
     * accessors through SpeciesData.
     */

    // Internal
    private SpeciesData speciesData;

    // Constructor \\

    public void constructor(SpeciesData speciesData) {

        // Internal
        this.speciesData = speciesData;
    }

    // Accessible \\

    public String getSpeciesName() {
        return speciesData.getSpeciesName();
    }

    public short getSpeciesID() {
        return speciesData.getSpeciesID();
    }

    public SpeciesTraceStruct getBreathSpeciesTraceStruct() {
        return speciesData.getBreathSpeciesTraceStruct();
    }

    public boolean breathesWater() {
        return speciesData.breathesWater();
    }

    public SpeciesTraceStruct[] getPoisonSpeciesTraceStructs() {
        return speciesData.getPoisonSpeciesTraceStructs();
    }

    public Vector2 getTemperatureRange() {
        return speciesData.getTemperatureRange();
    }

    public Vector2 getUndressedRange() {
        return speciesData.getUndressedRange();
    }

    public Vector2 getPressureRange() {
        return speciesData.getPressureRange();
    }
}
