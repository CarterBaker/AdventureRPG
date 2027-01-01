package application.bootstrap.universepipeline.universe;

import engine.root.DataPackage;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class UniverseData extends DataPackage {

    /*
     * Immutable definition of a universe loaded from ARPG: the name it is
     * shown by, the calendar all of its planets keep time by, how large it is
     * against the real one, the world seed its stars and all its natural
     * ground are drawn from, the personality seed the natures and doings of
     * its people are drawn from, its star systems, its planets in the order
     * they are listed, and the star system each belongs to, by the planet's
     * name. Owned by UniverseHandle for the engine lifetime.
     */

    // Internal
    private final String universeName;
    private final String displayName;
    private final String calendarName;
    private final float scale;
    private final long worldSeed;
    private final long personalitySeed;
    private final ObjectArrayList<StarSystemStruct> starSystemStructs;
    private final ObjectArrayList<String> planetNames;
    private final Object2ObjectOpenHashMap<String, StarSystemStruct> planetName2StarSystem;

    // Constructor \\

    public UniverseData(
            String universeName,
            String displayName,
            String calendarName,
            float scale,
            long worldSeed,
            long personalitySeed,
            ObjectArrayList<StarSystemStruct> starSystemStructs,
            ObjectArrayList<String> planetNames,
            Object2ObjectOpenHashMap<String, StarSystemStruct> planetName2StarSystem) {

        // Internal
        this.universeName = universeName;
        this.displayName = displayName;
        this.calendarName = calendarName;
        this.scale = scale;
        this.worldSeed = worldSeed;
        this.personalitySeed = personalitySeed;
        this.starSystemStructs = starSystemStructs;
        this.planetNames = planetNames;
        this.planetName2StarSystem = planetName2StarSystem;
    }

    // Accessible \\

    public String getUniverseName() {
        return universeName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getCalendarName() {
        return calendarName;
    }

    public float getScale() {
        return scale;
    }

    public long getWorldSeed() {
        return worldSeed;
    }

    public long getPersonalitySeed() {
        return personalitySeed;
    }

    public ObjectArrayList<StarSystemStruct> getStarSystems() {
        return starSystemStructs;
    }

    public ObjectArrayList<String> getPlanetNames() {
        return planetNames;
    }

    public StarSystemStruct getStarSystem(String planetName) {
        return planetName2StarSystem.get(planetName);
    }
}
