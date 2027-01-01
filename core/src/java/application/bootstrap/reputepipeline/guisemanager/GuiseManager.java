package application.bootstrap.reputepipeline.guisemanager;

import application.bootstrap.reputepipeline.ReputeSetting;
import application.bootstrap.reputepipeline.guise.GuiseHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class GuiseManager extends ManagerPackage {

    /*
     * Owns the guise palette for the engine lifetime: every kind of person somebody may be taken for by what they wear,
     * loaded in awake(). Guise IDs are assigned in registration order.
     */

    // Palette
    private Object2IntOpenHashMap<String> guiseName2GuiseID;
    private ObjectArrayList<GuiseHandle> guiseID2GuiseHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.guiseName2GuiseID = RegistryUtility.createNameIndex();
        this.guiseID2GuiseHandle = RegistryUtility.createPalette();
        create(GuiseLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerGuiseName(String guiseName) {
        return (short) RegistryUtility.registerID(
                guiseName2GuiseID, guiseID2GuiseHandle, guiseName, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addGuiseHandle(GuiseHandle guiseHandle) {
        guiseID2GuiseHandle.set(guiseHandle.getGuiseID(), guiseHandle);
    }

    // Accessible \\

    public short getGuiseIDFromGuiseName(String guiseName) {

        int guiseID = guiseName2GuiseID.getInt(guiseName);

        if (RegistryUtility.getHandle(guiseID2GuiseHandle, guiseID) == null)
            throwException("No guise is called \"" + guiseName + "\" — check the name against its file's path below "
                    + "the guises folder");

        return (short) guiseID;
    }

    public GuiseHandle getGuiseHandleFromGuiseID(short guiseID) {
        return RegistryUtility.getHandle(guiseID2GuiseHandle, guiseID);
    }

    public int getGuiseIDCount() {
        return guiseID2GuiseHandle.size();
    }
}
