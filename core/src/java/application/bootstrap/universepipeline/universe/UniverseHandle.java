package application.bootstrap.universepipeline.universe;

import engine.root.HandlePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class UniverseHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded universe definition. Registered and
     * owned by UniverseManager. Delegates all accessors through UniverseData.
     */

    // Internal
    private UniverseData universeData;

    // Constructor \\

    public void constructor(UniverseData universeData) {

        // Internal
        this.universeData = universeData;
    }

    // Accessible \\

    public String getUniverseName() {
        return universeData.getUniverseName();
    }

    public String getDisplayName() {
        return universeData.getDisplayName();
    }

    public String getCalendarName() {
        return universeData.getCalendarName();
    }

    public float getScale() {
        return universeData.getScale();
    }

    public long getWorldSeed() {
        return universeData.getWorldSeed();
    }

    public long getPersonalitySeed() {
        return universeData.getPersonalitySeed();
    }

    public ObjectArrayList<StarSystemStruct> getStarSystems() {
        return universeData.getStarSystems();
    }

    public ObjectArrayList<String> getPlanetNames() {
        return universeData.getPlanetNames();
    }

    public StarSystemStruct getStarSystem(String planetName) {
        return universeData.getStarSystem(planetName);
    }
}
