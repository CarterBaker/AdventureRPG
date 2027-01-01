package application.bootstrap.kingdompipeline.heraldrymanager;

import application.bootstrap.kingdompipeline.heraldry.HeraldryHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class HeraldryManager extends ManagerPackage {

    /*
     * Owns the heraldry palette for the engine lifetime: every list coats of arms are drawn from. HeraldryLoader fills
     * it at bootstrap.
     */

    // Palette
    private Object2IntOpenHashMap<String> heraldryName2HeraldryID;
    private ObjectArrayList<HeraldryHandle> heraldryID2HeraldryHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.heraldryName2HeraldryID = RegistryUtility.createNameIndex();
        this.heraldryID2HeraldryHandle = RegistryUtility.createPalette();
        create(HeraldryLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    void addHeraldryHandle(HeraldryHandle heraldryHandle) {
        RegistryUtility.registerHandle(
                heraldryName2HeraldryID, heraldryID2HeraldryHandle, heraldryHandle.getHeraldryName(), heraldryHandle,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    // Accessible \\

    public HeraldryHandle getHeraldryHandleFromHeraldryName(String heraldryName) {

        HeraldryHandle heraldryHandle = RegistryUtility.getHandle(
                heraldryName2HeraldryID, heraldryID2HeraldryHandle, heraldryName);

        if (heraldryHandle == null)
            throwException("Heraldry not found: \"" + heraldryName + "\"");

        return heraldryHandle;
    }
}
