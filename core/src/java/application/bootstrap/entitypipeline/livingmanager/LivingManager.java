package application.bootstrap.entitypipeline.livingmanager;

import application.bootstrap.entitypipeline.living.LivingHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LivingManager extends ManagerPackage {

    /*
     * Owns the living palette: every way a being that has left the home it
     * was born in may live for a while — lodging with another family, a room
     * at an inn, sleeping rough at a commons, squatting in a home standing
     * empty, the road — each open to the beings its conditions admit and as
     * likely as its weight against the others open to it. Every living is
     * resolved in awake(), before any resident comes into the world. Living
     * IDs are assigned in registration order.
     */

    // Palette
    private Object2IntOpenHashMap<String> livingName2LivingID;
    private ObjectArrayList<LivingHandle> livingID2LivingHandle;

    // Base \\

    @Override
    protected void create() {

        // Palette
        this.livingName2LivingID = RegistryUtility.createNameIndex();
        this.livingID2LivingHandle = RegistryUtility.createPalette();

        create(LivingLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerLivingName(String livingName) {
        return (short) RegistryUtility.registerID(
                livingName2LivingID, livingID2LivingHandle, livingName, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addLivingHandle(LivingHandle livingHandle) {

        short livingID = livingHandle.getLivingID();

        if (livingID2LivingHandle.get(livingID) != null)
            throwException("Duplicate living name: '" + livingHandle.getLivingName()
                    + "' was registered more than once");

        livingID2LivingHandle.set(livingID, livingHandle);
    }

    // On-Demand \\

    public void request(String livingName) {
        ((LivingLoader) internalLoader).request(livingName);
    }

    // Accessible \\

    public boolean hasLiving(String livingName) {
        return RegistryUtility.getHandle(livingName2LivingID, livingID2LivingHandle, livingName) != null;
    }

    // How many livings there are, counting the reserved slot, so every ID is below it
    public int getLivingIDCount() {
        return livingID2LivingHandle.size();
    }

    // The living of an ID, null for the reserved slot
    public LivingHandle getLivingHandleFromLivingID(short livingID) {
        return livingID2LivingHandle.get(livingID);
    }

    public LivingHandle getLivingHandleFromLivingName(String livingName) {

        LivingHandle handle = RegistryUtility.getHandle(livingName2LivingID, livingID2LivingHandle, livingName);

        if (handle == null) {
            request(livingName);
            handle = RegistryUtility.getHandle(livingName2LivingID, livingID2LivingHandle, livingName);
        }

        if (handle == null)
            throwException("Living \"" + livingName + "\" was not registered after its on-demand load "
                    + "completed — check for a resource-name/path mismatch in the living directory.");

        return handle;
    }
}
