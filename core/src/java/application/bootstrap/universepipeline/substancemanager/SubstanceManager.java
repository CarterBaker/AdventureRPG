package application.bootstrap.universepipeline.substancemanager;

import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.substance.SubstanceHandle;
import application.bootstrap.universepipeline.util.MakeupUtility;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SubstanceManager extends ManagerPackage {

    /*
     * Owns the substance palette, what everything solid is made of: metals,
     * minerals, woods, hides and cloth, each mixed from the same particles the
     * air is. The one place a thing's makeup is read (parseMakeup), opened
     * into atoms (resolveAtoms) and weighed (resolveDensity). IDs are assigned
     * in registration order, and a name declared twice is rejected.
     */

    // Palette
    private Object2IntOpenHashMap<String> substanceName2SubstanceID;
    private ObjectArrayList<SubstanceHandle> substanceID2SubstanceHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.substanceName2SubstanceID = RegistryUtility.createNameIndex();
        this.substanceID2SubstanceHandle = RegistryUtility.createPalette();
        create(SubstanceLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerSubstanceName(String substanceName) {
        return (short) RegistryUtility.registerID(
                substanceName2SubstanceID, substanceID2SubstanceHandle, substanceName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addSubstanceHandle(SubstanceHandle substanceHandle) {

        short substanceID = substanceHandle.getSubstanceID();

        if (substanceID2SubstanceHandle.get(substanceID) != null)
            throwException("Duplicate substance name: '" + substanceHandle.getSubstanceName()
                    + "' is declared more than once — every substance name must be unique");

        substanceID2SubstanceHandle.set(substanceID, substanceHandle);
    }

    // Makeup \\

    public ValueMapStruct parseMakeup(ArpgObjectStruct ownerArpg, String owner) {
        return MakeupUtility.parseMakeup(
                ownerArpg, UniverseSetting.MAKEUP_KEY_MADE_OF, this::getSubstanceIDFromSubstanceName, owner);
    }

    public ValueMapStruct resolveAtoms(ValueMapStruct makeupValueMapStruct) {
        return MakeupUtility.mix(makeupValueMapStruct, this::getAtoms);
    }

    public float resolveDensity(ValueMapStruct makeupValueMapStruct) {

        float volume = 0f;

        for (int i = 0; i < makeupValueMapStruct.size(); i++)
            volume += makeupValueMapStruct.getValue(i)
                    / getSubstanceHandleFromSubstanceID(makeupValueMapStruct.getID(i)).getDensity();

        return 1f / volume;
    }

    private ValueMapStruct getAtoms(int substanceID) {
        return getSubstanceHandleFromSubstanceID((short) substanceID).getAtoms();
    }

    // Accessible \\

    public boolean hasSubstance(String substanceName) {
        return RegistryUtility.getHandle(
                substanceName2SubstanceID, substanceID2SubstanceHandle, substanceName) != null;
    }

    public short getSubstanceIDFromSubstanceName(String substanceName) {

        if (!hasSubstance(substanceName) && internalLoader != null)
            ((SubstanceLoader) internalLoader).request(substanceName);

        if (!hasSubstance(substanceName))
            throwException("Substance not found after load: \"" + substanceName + "\"");

        return (short) substanceName2SubstanceID.getInt(substanceName);
    }

    public SubstanceHandle getSubstanceHandleFromSubstanceID(short substanceID) {

        SubstanceHandle substanceHandle = RegistryUtility.getHandle(substanceID2SubstanceHandle, substanceID);

        if (substanceHandle == null)
            throwException("Substance ID not found: " + substanceID);

        return substanceHandle;
    }
}
