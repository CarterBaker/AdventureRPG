package application.bootstrap.lawpipeline.crimemanager;

import application.bootstrap.lawpipeline.LawSetting;
import application.bootstrap.lawpipeline.crime.CrimeHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CrimeManager extends ManagerPackage {

    /*
     * Owns the crime palette for the engine lifetime: every kind of wrong a being can be charged with. Drives
     * CrimeLoader at bootstrap and holds the crimes the engine itself charges, resolved once. Crime IDs are assigned
     * in registration order.
     */

    // Palette
    private Object2IntOpenHashMap<String> crimeName2CrimeID;
    private ObjectArrayList<CrimeHandle> crimeID2CrimeHandle;

    // Engine Crimes
    private short theftCrimeID;
    private short assaultCrimeID;
    private short murderCrimeID;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.crimeName2CrimeID = RegistryUtility.createNameIndex();
        this.crimeID2CrimeHandle = RegistryUtility.createPalette();
        create(CrimeLoader.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();

        // Engine Crimes
        this.theftCrimeID = getCrimeIDFromCrimeName(LawSetting.CRIME_THEFT);
        this.assaultCrimeID = getCrimeIDFromCrimeName(LawSetting.CRIME_ASSAULT);
        this.murderCrimeID = getCrimeIDFromCrimeName(LawSetting.CRIME_MURDER);
    }

    // Management \\

    short registerCrimeName(String crimeName) {
        return (short) RegistryUtility.registerID(
                crimeName2CrimeID, crimeID2CrimeHandle, crimeName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addCrimeHandle(CrimeHandle crimeHandle) {

        short crimeID = crimeHandle.getCrimeID();

        if (crimeID2CrimeHandle.get(crimeID) != null)
            throwException("Duplicate crime name: '" + crimeHandle.getCrimeName()
                    + "' is declared more than once — every crime name must be unique");

        crimeID2CrimeHandle.set(crimeID, crimeHandle);
    }

    // Engine Crimes \\

    public short getTheftCrimeID() {
        return theftCrimeID;
    }

    public short getAssaultCrimeID() {
        return assaultCrimeID;
    }

    public short getMurderCrimeID() {
        return murderCrimeID;
    }

    // Accessible \\

    public boolean hasCrime(String crimeName) {
        return RegistryUtility.getHandle(crimeName2CrimeID, crimeID2CrimeHandle, crimeName) != null;
    }

    public short getCrimeIDFromCrimeName(String crimeName) {

        if (!hasCrime(crimeName))
            ((CrimeLoader) internalLoader).request(crimeName);

        if (!hasCrime(crimeName))
            throwException("Crime not found after load: \"" + crimeName + "\"");

        return (short) crimeName2CrimeID.getInt(crimeName);
    }

    public CrimeHandle getCrimeHandleFromCrimeID(short crimeID) {

        CrimeHandle crimeHandle = RegistryUtility.getHandle(crimeID2CrimeHandle, crimeID);

        if (crimeHandle == null)
            throwException("No handle registered for crime ID: " + crimeID);

        return crimeHandle;
    }
}
