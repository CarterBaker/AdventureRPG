package application.bootstrap.entitypipeline.speciesmanager;

import application.bootstrap.entitypipeline.species.SpeciesHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SpeciesManager extends ManagerPackage {

    /*
     * Owns the species palette: what each kind of body breathes, what poisons
     * it and what heat, cold and pressure it bears. Every race names one. IDs
     * are assigned in registration order, and a name declared twice is
     * rejected.
     */

    // Palette
    private Object2IntOpenHashMap<String> speciesName2SpeciesID;
    private ObjectArrayList<SpeciesHandle> speciesID2SpeciesHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.speciesName2SpeciesID = RegistryUtility.createNameIndex();
        this.speciesID2SpeciesHandle = RegistryUtility.createPalette();
        create(SpeciesLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerSpeciesName(String speciesName) {
        return (short) RegistryUtility.registerID(
                speciesName2SpeciesID, speciesID2SpeciesHandle, speciesName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addSpeciesHandle(SpeciesHandle speciesHandle) {

        short speciesID = speciesHandle.getSpeciesID();

        if (speciesID2SpeciesHandle.get(speciesID) != null)
            throwException("Duplicate species name: '" + speciesHandle.getSpeciesName()
                    + "' is declared more than once — every species name must be unique");

        speciesID2SpeciesHandle.set(speciesID, speciesHandle);
    }

    // Accessible \\

    public boolean hasSpecies(String speciesName) {
        return RegistryUtility.getHandle(
                speciesName2SpeciesID, speciesID2SpeciesHandle, speciesName) != null;
    }

    public ObjectArrayList<String> getSpeciesNames() {

        ObjectArrayList<String> speciesNames = new ObjectArrayList<>(speciesName2SpeciesID.keySet());

        speciesNames.sort(null);

        return speciesNames;
    }

    public short getSpeciesIDFromSpeciesName(String speciesName) {

        if (!hasSpecies(speciesName) && internalLoader != null)
            ((SpeciesLoader) internalLoader).request(speciesName);

        if (!hasSpecies(speciesName))
            throwException("Species not found after load: \"" + speciesName + "\"");

        return (short) speciesName2SpeciesID.getInt(speciesName);
    }

    public SpeciesHandle getSpeciesHandleFromSpeciesID(short speciesID) {

        SpeciesHandle speciesHandle = RegistryUtility.getHandle(speciesID2SpeciesHandle, speciesID);

        if (speciesHandle == null)
            throwException("Species ID not found: " + speciesID);

        return speciesHandle;
    }
}
