package application.bootstrap.furnishingpipeline.fillingmanager;

import application.bootstrap.furnishingpipeline.FurnishingSetting;
import application.bootstrap.furnishingpipeline.filling.FillingHandle;
import application.bootstrap.furnishingpipeline.filling.FillingLayoutStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class FillingManager extends ManagerPackage {

    /*
     * Owns the filling palette: what the generated world lays on the furniture of a place marked with one. Furniture is
     * empty by itself, whoever made, bought or set it down; only what stands in a marked place of a construct the world
     * generated asks here what lies on it. layOut() is the one answer, worked out from the seed of the
     * place, the day and the furniture alone, so nothing of it is ever saved. Every filling is resolved in awake(), so
     * worker threads only ever read the palette.
     */

    // Palette
    private Object2IntOpenHashMap<String> fillingName2FillingID;
    private ObjectArrayList<FillingHandle> fillingID2FillingHandle;

    // Branches
    private FillingLayoutBranch fillingLayoutBranch;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.fillingName2FillingID = RegistryUtility.createNameIndex();
        this.fillingID2FillingHandle = RegistryUtility.createPalette();

        // Branches
        this.fillingLayoutBranch = create(FillingLayoutBranch.class);

        create(FillingLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerFillingName(String fillingName) {
        return (short) RegistryUtility.registerID(
                fillingName2FillingID, fillingID2FillingHandle, fillingName, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addFillingHandle(FillingHandle fillingHandle) {

        if (fillingID2FillingHandle.get(fillingHandle.getFillingID()) != null)
            throwException("Duplicate filling name: '" + fillingHandle.getFillingName()
                    + "' was registered more than once");

        fillingID2FillingHandle.set(fillingHandle.getFillingID(), fillingHandle);
    }

    // On-Demand \\

    private void request(String fillingName) {
        ((FillingLoader) internalLoader).request(fillingName);
    }

    // Lay Out \\

    public void layOut(
            short fillingID,
            ItemDefinitionHandle hostItemDefinitionHandle,
            ArchitectureHandle architectureHandle,
            int orientation,
            int cornerX,
            int cornerY,
            int cornerZ,
            long seed,
            double day,
            FillingLayoutStruct fillingLayoutStruct) {

        fillingLayoutStruct.clear();

        if (fillingID != FurnishingSetting.FILLING_NONE && hostItemDefinitionHandle.hasSurfaces())
            fillingLayoutBranch.layOut(
                    fillingID2FillingHandle.get(fillingID), hostItemDefinitionHandle, architectureHandle, orientation,
                    cornerX, cornerY, cornerZ, seed, day, fillingLayoutStruct);
    }

    // Accessible \\

    public boolean hasFilling(String fillingName) {
        return RegistryUtility.getHandle(fillingName2FillingID, fillingID2FillingHandle, fillingName) != null;
    }

    public void collectFillingNames(ObjectArrayList<String> out) {
        for (int fillingID = 1; fillingID < fillingID2FillingHandle.size(); fillingID++)
            if (fillingID2FillingHandle.get(fillingID) != null)
                out.add(fillingID2FillingHandle.get(fillingID).getFillingName());
    }

    public short getFillingIDFromFillingName(String fillingName) {

        if (fillingName.equals(FurnishingSetting.FILLING_NAME_NONE))
            return FurnishingSetting.FILLING_NONE;

        if (!hasFilling(fillingName))
            request(fillingName);

        if (!hasFilling(fillingName))
            throwException("Filling could not be loaded: \"" + fillingName + "\"");

        return (short) fillingName2FillingID.getInt(fillingName);
    }
}
