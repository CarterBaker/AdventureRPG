package application.bootstrap.shaderpipeline.passmanager;

import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.pass.PassData;
import application.bootstrap.shaderpipeline.pass.PassHandle;
import application.bootstrap.shaderpipeline.pass.PassInstance;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class PassManager extends ManagerPackage {

    /*
     * Owns the full-screen pass palette, with IDs assigned in registration
     * order. Each pass pairs a quad model with its material, loaded on demand
     * on a miss.
     */

    private MaterialManager materialManager;

    private Object2IntOpenHashMap<String> passName2PassID;
    private ObjectArrayList<PassHandle> passID2PassHandle;

    // Internal \\

    @Override
    protected void create() {

        this.passName2PassID = RegistryUtility.createNameIndex();
        this.passID2PassHandle = RegistryUtility.createPalette();

        create(PassLoader.class);
    }

    @Override
    protected void get() {
        this.materialManager = get(MaterialManager.class);
    }

    int registerPassName(String passName) {
        return RegistryUtility.registerID(
                passName2PassID, passID2PassHandle, passName, EngineSetting.REGISTRY_INT_ID_COUNT);
    }

    void addPassHandle(PassHandle passHandle) {
        passID2PassHandle.set(passHandle.getPassID(), passHandle);
    }

    public void request(String passName) {
        ((PassLoader) internalLoader).request(passName);
    }

    public boolean hasPass(String passName) {
        return RegistryUtility.getHandle(passName2PassID, passID2PassHandle, passName) != null;
    }

    public int getPassIDFromPassName(String passName) {

        if (!hasPass(passName))
            request(passName);

        return passName2PassID.getInt(passName);
    }

    public PassHandle getPassHandleFromPassID(int passID) {

        PassHandle passHandle = RegistryUtility.getHandle(passID2PassHandle, passID);

        if (passHandle == null)
            throwException("Pass ID not found: " + passID);

        return passHandle;
    }

    public PassHandle getPassHandleFromPassName(String passName) {
        return getPassHandleFromPassID(getPassIDFromPassName(passName));
    }

    public PassInstance clonePass(int passID) {

        PassHandle passHandle = getPassHandleFromPassID(passID);
        MaterialInstance materialInstance = materialManager.cloneMaterial(
                passHandle.getMaterial().getMaterialID());

        ModelInstance modelInstance = create(ModelInstance.class);

        modelInstance.constructor(passHandle.getMeshHandle().getMeshData(), materialInstance);

        PassData passData = new PassData(
                passHandle.getPassName(),
                passHandle.getPassID(),
                passHandle.getMeshHandle(),
                materialInstance,
                modelInstance);

        PassInstance passInstance = create(PassInstance.class);

        passInstance.constructor(passData);

        return passInstance;
    }

    public PassInstance clonePass(String passName) {
        return clonePass(getPassIDFromPassName(passName));
    }
}
