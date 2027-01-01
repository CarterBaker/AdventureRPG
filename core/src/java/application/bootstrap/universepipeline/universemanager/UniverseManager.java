package application.bootstrap.universepipeline.universemanager;

import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.universe.StarSystemStruct;
import application.bootstrap.universepipeline.universe.UniverseHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class UniverseManager extends ManagerPackage {

    /*
     * Owns the universe palette for the engine lifetime and the universe being
     * played, the starting one loaded at bootstrap and any other on request.
     * All of it keeps time by one calendar, and every planet of it circles one
     * of its stars, whose light, with the planet's own orbit, says how warm
     * the planet is.
     */

    // Palette
    private Object2IntOpenHashMap<String> universeName2UniverseID;
    private ObjectArrayList<UniverseHandle> universeID2UniverseHandle;

    // Active
    private UniverseHandle activeUniverseHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.universeName2UniverseID = RegistryUtility.createNameIndex();
        this.universeID2UniverseHandle = RegistryUtility.createPalette();
        create(UniverseLoader.class);
    }

    @Override
    protected void awake() {

        // Active
        this.activeUniverseHandle = getUniverseHandleFromUniverseName(UniverseSetting.STARTING_UNIVERSE);
    }

    // Management \\

    void addUniverseHandle(UniverseHandle universeHandle) {
        RegistryUtility.registerHandle(
                universeName2UniverseID, universeID2UniverseHandle,
                universeHandle.getUniverseName(), universeHandle,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    // Active \\

    public String getUniverseName() {
        return activeUniverseHandle.getUniverseName();
    }

    public String getDisplayName() {
        return activeUniverseHandle.getDisplayName();
    }

    public String getCalendarName() {
        return activeUniverseHandle.getCalendarName();
    }

    public float getScale() {
        return activeUniverseHandle.getScale();
    }

    public long getWorldSeed() {
        return activeUniverseHandle.getWorldSeed();
    }

    public long getPersonalitySeed() {
        return activeUniverseHandle.getPersonalitySeed();
    }

    public ObjectArrayList<StarSystemStruct> getStarSystems() {
        return activeUniverseHandle.getStarSystems();
    }

    public boolean hasPlanet(String planetName) {
        return activeUniverseHandle.getStarSystem(planetName) != null;
    }

    public ObjectArrayList<String> getPlanetNames() {
        return activeUniverseHandle.getPlanetNames();
    }

    public StarSystemStruct getStarSystemFromPlanetName(String planetName) {

        StarSystemStruct starSystemStruct = activeUniverseHandle.getStarSystem(planetName);

        if (starSystemStruct == null)
            throwException("Universe \"" + activeUniverseHandle.getUniverseName() + "\" has no planet \""
                    + planetName + "\" — list it under one of its star systems");

        return starSystemStruct;
    }

    // Accessible \\

    public boolean hasUniverse(String universeName) {
        return RegistryUtility.getHandle(universeName2UniverseID, universeID2UniverseHandle, universeName) != null;
    }

    public short getUniverseIDFromUniverseName(String universeName) {

        if (!hasUniverse(universeName))
            ((UniverseLoader) internalLoader).request(universeName);

        if (!hasUniverse(universeName))
            throwException("Universe could not be loaded: \"" + universeName + "\"");

        return (short) universeName2UniverseID.getInt(universeName);
    }

    public UniverseHandle getUniverseHandleFromUniverseID(short universeID) {
        return RegistryUtility.getHandle(universeID2UniverseHandle, universeID);
    }

    public UniverseHandle getUniverseHandleFromUniverseName(String universeName) {
        return getUniverseHandleFromUniverseID(getUniverseIDFromUniverseName(universeName));
    }
}
