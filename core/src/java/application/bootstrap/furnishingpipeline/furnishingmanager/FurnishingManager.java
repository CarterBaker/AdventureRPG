package application.bootstrap.furnishingpipeline.furnishingmanager;

import application.bootstrap.furnishingpipeline.furnishing.FurnishingHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.WeightedTableUtility;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class FurnishingManager extends ManagerPackage {

    /*
     * Owns the furnishing palette, the shared tables of furniture every furnished place draws from, and is the one way
     * an item is drawn from one, or the piece an architecture has of its own for it. Every table is resolved in
     * awake(), before any vehicle enters the world or any chunk generates, so worker threads only ever read the
     * palette. Furnishing IDs are assigned in registration order.
     */

    // Palette
    private Object2IntOpenHashMap<String> furnishingName2FurnishingID;
    private ObjectArrayList<FurnishingHandle> furnishingID2FurnishingHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.furnishingName2FurnishingID = RegistryUtility.createNameIndex();
        this.furnishingID2FurnishingHandle = RegistryUtility.createPalette();

        create(FurnishingLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerFurnishingName(String furnishingName) {
        return (short) RegistryUtility.registerID(
                furnishingName2FurnishingID, furnishingID2FurnishingHandle, furnishingName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addFurnishingHandle(FurnishingHandle furnishingHandle) {

        short furnishingID = furnishingHandle.getFurnishingID();

        if (furnishingID2FurnishingHandle.get(furnishingID) != null)
            throwException("Duplicate furnishing name: '" + furnishingHandle.getFurnishingName()
                    + "' was registered more than once");

        furnishingID2FurnishingHandle.set(furnishingID, furnishingHandle);
    }

    // On-Demand \\

    public void request(String furnishingName) {
        ((FurnishingLoader) internalLoader).request(furnishingName);
    }

    // Draw \\

    public ItemDefinitionHandle drawItem(ArchitectureHandle architectureHandle, short furnishingID, float roll) {

        ItemDefinitionHandle itemDefinitionHandle =
                architectureHandle != null ? architectureHandle.getFurnitureItem(furnishingID) : null;

        return itemDefinitionHandle != null ? itemDefinitionHandle : drawItem(furnishingID, roll);
    }

    public ItemDefinitionHandle drawItem(short furnishingID, float roll) {

        FurnishingHandle furnishingHandle = getFurnishingHandleFromFurnishingID(furnishingID);

        return furnishingHandle.getItems()[WeightedTableUtility.pick(furnishingHandle.getCumulativeWeights(), roll)];
    }

    // Accessible \\

    public boolean hasFurnishing(String furnishingName) {
        return RegistryUtility.getHandle(
                furnishingName2FurnishingID, furnishingID2FurnishingHandle, furnishingName) != null;
    }

    public FurnishingHandle getFurnishingHandleFromFurnishingName(String furnishingName) {

        FurnishingHandle furnishingHandle = RegistryUtility.getHandle(
                furnishingName2FurnishingID, furnishingID2FurnishingHandle, furnishingName);

        if (furnishingHandle == null) {
            request(furnishingName);
            furnishingHandle = RegistryUtility.getHandle(
                    furnishingName2FurnishingID, furnishingID2FurnishingHandle, furnishingName);
        }

        if (furnishingHandle == null)
            throwException("Furnishing \"" + furnishingName + "\" was not registered after its on-demand load "
                    + "completed — check for a resource-name/path mismatch in the furnishing directory.");

        return furnishingHandle;
    }

    public void collectFurnishingNames(String folder, ObjectArrayList<String> out) {
        for (int furnishingID = 1; furnishingID < furnishingID2FurnishingHandle.size(); furnishingID++) {

            FurnishingHandle furnishingHandle = furnishingID2FurnishingHandle.get(furnishingID);

            if (furnishingHandle != null && furnishingHandle.getFurnishingName().startsWith(folder))
                out.add(furnishingHandle.getFurnishingName());
        }
    }

    public short getFurnishingIDFromFurnishingName(String furnishingName) {
        return getFurnishingHandleFromFurnishingName(furnishingName).getFurnishingID();
    }

    public FurnishingHandle getFurnishingHandleFromFurnishingID(short furnishingID) {

        FurnishingHandle furnishingHandle = RegistryUtility.getHandle(furnishingID2FurnishingHandle, furnishingID);

        if (furnishingHandle == null)
            throwException("No handle registered for furnishing ID: " + furnishingID);

        return furnishingHandle;
    }
}
