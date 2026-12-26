package application.bootstrap.questpipeline.needmanager;

import application.bootstrap.questpipeline.need.NeedHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NeedManager extends ManagerPackage {

    /*
     * Owns the need palette for the engine lifetime: every kind of thing people ask others for. Drives NeedLoader at
     * bootstrap. Need IDs are assigned in registration order, the order their file lists them in, which is the order a
     * being with more than one need speaks of them.
     */

    // Palette
    private Object2IntOpenHashMap<String> needName2NeedID;
    private ObjectArrayList<NeedHandle> needID2NeedHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.needName2NeedID = RegistryUtility.createNameIndex();
        this.needID2NeedHandle = RegistryUtility.createPalette();
        create(NeedLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerNeedName(String needName) {
        return (short) RegistryUtility.registerID(
                needName2NeedID, needID2NeedHandle, needName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addNeedHandle(NeedHandle needHandle) {

        short needID = needHandle.getNeedID();

        if (needID2NeedHandle.get(needID) != null)
            throwException("Duplicate need name: '" + needHandle.getNeedName()
                    + "' is declared more than once — every need name must be unique");

        needID2NeedHandle.set(needID, needHandle);
    }

    // Accessible \\

    public boolean hasNeed(String needName) {
        return RegistryUtility.getHandle(needName2NeedID, needID2NeedHandle, needName) != null;
    }

    public short getNeedIDFromNeedName(String needName) {

        if (!hasNeed(needName))
            throwException("Need not found: \"" + needName + "\"");

        return (short) needName2NeedID.getInt(needName);
    }

    public NeedHandle getNeedHandleFromNeedID(short needID) {

        NeedHandle needHandle = RegistryUtility.getHandle(needID2NeedHandle, needID);

        if (needHandle == null)
            throwException("No handle registered for need ID: " + needID);

        return needHandle;
    }

    public int getNeedIDCount() {
        return needID2NeedHandle.size();
    }
}
