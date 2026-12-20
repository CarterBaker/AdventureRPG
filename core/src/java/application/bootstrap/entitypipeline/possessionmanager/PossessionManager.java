package application.bootstrap.entitypipeline.possessionmanager;

import application.bootstrap.entitypipeline.possession.PossessionHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class PossessionManager extends ManagerPackage {

    /*
     * Owns the possession palette: every kind of thing a household keeps and
     * the need for it, which NpcManager derives each home's ledger from. Also
     * owns the tags activities ask for a possession by, registered by name
     * from both sides. A home's construct leaves the furnishing tables its
     * household's possessions are drawn from to the household rather than
     * furnishing them itself. Every possession is resolved in awake(), before
     * any construct is stood or any resident comes into the world. IDs are
     * assigned in registration order.
     */

    // Palette
    private Object2IntOpenHashMap<String> possessionName2PossessionID;
    private ObjectArrayList<PossessionHandle> possessionID2PossessionHandle;

    // Tags
    private Object2IntOpenHashMap<String> tagName2TagID;
    private ObjectArrayList<String> tagID2TagName;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.possessionName2PossessionID = RegistryUtility.createNameIndex();
        this.possessionID2PossessionHandle = RegistryUtility.createPalette();

        // Tags
        this.tagName2TagID = RegistryUtility.createNameIndex();
        this.tagID2TagName = RegistryUtility.createPalette();

        create(PossessionLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerPossessionName(String possessionName) {
        return (short) RegistryUtility.registerID(
                possessionName2PossessionID, possessionID2PossessionHandle, possessionName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addPossessionHandle(PossessionHandle possessionHandle) {

        short possessionID = possessionHandle.getPossessionID();

        if (possessionID2PossessionHandle.get(possessionID) != null)
            throwException("Duplicate possession name: '" + possessionHandle.getPossessionName()
                    + "' was registered more than once");

        possessionID2PossessionHandle.set(possessionID, possessionHandle);
    }

    public short registerTagName(String tagName) {
        return (short) RegistryUtility.registerHandle(
                tagName2TagID, tagID2TagName, tagName, tagName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    // On-Demand \\

    public void request(String possessionName) {
        ((PossessionLoader) internalLoader).request(possessionName);
    }

    // Accessible \\

    public boolean hasPossession(String possessionName) {
        return RegistryUtility.getHandle(
                possessionName2PossessionID, possessionID2PossessionHandle, possessionName) != null;
    }

    public boolean isKept(short[] possessionIDs, short furnishingID) {

        for (int i = 0; i < possessionIDs.length; i++)
            if (possessionID2PossessionHandle.get(possessionIDs[i]).getFurnishingID() == furnishingID)
                return true;

        return false;
    }

    public String getTagName(short tagID) {
        return tagID2TagName.get(tagID);
    }

    public PossessionHandle getPossessionHandleFromPossessionID(short possessionID) {
        return possessionID2PossessionHandle.get(possessionID);
    }

    public PossessionHandle getPossessionHandleFromPossessionName(String possessionName) {

        PossessionHandle possessionHandle = RegistryUtility.getHandle(
                possessionName2PossessionID, possessionID2PossessionHandle, possessionName);

        if (possessionHandle == null) {
            request(possessionName);
            possessionHandle = RegistryUtility.getHandle(
                    possessionName2PossessionID, possessionID2PossessionHandle, possessionName);
        }

        if (possessionHandle == null)
            throwException("Possession \"" + possessionName + "\" was not registered after its on-demand load "
                    + "completed — check for a resource-name/path mismatch in the possession directory.");

        return possessionHandle;
    }

    public short getPossessionIDFromPossessionName(String possessionName) {
        return getPossessionHandleFromPossessionName(possessionName).getPossessionID();
    }
}
