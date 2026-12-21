package application.bootstrap.brushpipeline.brushmanager;

import application.bootstrap.brushpipeline.BrushSetting;
import application.bootstrap.brushpipeline.brush.BrushData;
import application.bootstrap.brushpipeline.brush.BrushHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class BrushManager extends ManagerPackage {

    /*
     * Owns every brush and the one in use, shared by every stroking tool and
     * window the way a paint program's brush is. A brush is only a tip: its
     * shape and how hard, dense and widely spaced it stamps; what a stroke
     * does, and how strongly and widely, is the tool's. Brushes load from
     * ARPG, one to a file, and are listed by their display names; the game's
     * design table strokes with them as the editor's painting tools do. A
     * brush edited while the game runs is built again in place under its ID
     * (rebuildBrush), so a stroke under way takes the edit at once, and one
     * deleted leaves the list (retireBrush); the editor hands both over from
     * the Hierarchy. Every brush has a thumbnail of its stroke, kept through
     * BrushThumbnailBranch. The brush in use falls back to the default when
     * it is deleted.
     */

    // Internal
    private BrushThumbnailBranch brushThumbnailBranch;

    // Palette
    private Object2IntOpenHashMap<String> brushName2BrushID;
    private ObjectArrayList<BrushHandle> brushID2BrushHandle;
    private ObjectArrayList<BrushHandle> brushes;

    // Active
    private BrushHandle activeBrushHandle;

    // Status
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.brushName2BrushID = RegistryUtility.createNameIndex();
        this.brushID2BrushHandle = RegistryUtility.createPalette();
        this.brushes = new ObjectArrayList<>();
        this.brushThumbnailBranch = create(BrushThumbnailBranch.class);
        create(BrushLoader.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();
        this.activeBrushHandle = getBrushHandleFromBrushName(BrushSetting.BRUSH_DEFAULT);
    }

    // Management \\

    int registerBrushName(String brushName) {
        return RegistryUtility.registerID(
                brushName2BrushID, brushID2BrushHandle, brushName, EngineSetting.REGISTRY_INT_ID_COUNT);
    }

    void addBrushData(BrushData brushData) {

        BrushHandle brushHandle = RegistryUtility.getHandle(brushID2BrushHandle, brushData.getBrushID());

        if (brushHandle == null) {
            brushHandle = create(BrushHandle.class);
            brushID2BrushHandle.set(brushData.getBrushID(), brushHandle);
        }

        brushHandle.constructor(brushData);
        brushThumbnailBranch.invalidate(brushData.getBrushID());

        if (!brushes.contains(brushHandle))
            brushes.add(brushHandle);

        brushes.sort((a, b) -> String.CASE_INSENSITIVE_ORDER.compare(a.getDisplayName(), b.getDisplayName()));
        notifyChanged();
    }

    // Live Edit \\

    // InternalException naming why
    public void rebuildBrush(String brushName, ArpgObjectStruct brushArpg) {
        ((BrushLoader) internalLoader).build(brushName, brushArpg);
    }

    public void retireBrush(String brushName) {

        BrushHandle brushHandle = RegistryUtility.getHandle(brushName2BrushID, brushID2BrushHandle, brushName);

        if (brushHandle == null || !brushes.remove(brushHandle))
            return;

        brushThumbnailBranch.release(brushHandle.getBrushID());

        if (brushHandle == activeBrushHandle)
            this.activeBrushHandle = getBrushHandleFromBrushName(BrushSetting.BRUSH_DEFAULT);

        notifyChanged();
    }

    // Selection \\

    public void selectBrush(String brushName) {

        if (!hasBrush(brushName))
            return;

        BrushHandle brushHandle = getBrushHandleFromBrushName(brushName);

        if (brushHandle == activeBrushHandle)
            return;

        this.activeBrushHandle = brushHandle;
        notifyChanged();
    }

    public void cycleBrush(int step) {

        int index = brushes.indexOf(activeBrushHandle);

        if (!brushes.isEmpty())
            selectBrush(brushes.get(Math.floorMod(index + step, brushes.size())).getBrushName());
    }

    // Status \\

    private void notifyChanged() {
        revision++;
    }

    // Accessible \\

    public BrushHandle getBrushHandleFromBrushName(String brushName) {

        BrushHandle brushHandle = RegistryUtility.getHandle(brushName2BrushID, brushID2BrushHandle, brushName);

        if (brushHandle == null)
            throwException("Brush not found: \"" + brushName + "\"");

        return brushHandle;
    }

    public boolean hasBrush(String brushName) {

        BrushHandle brushHandle = RegistryUtility.getHandle(brushName2BrushID, brushID2BrushHandle, brushName);

        return brushHandle != null && brushes.contains(brushHandle);
    }

    public int getThumbnail(BrushHandle brushHandle) {
        return brushThumbnailBranch.getThumbnail(brushHandle);
    }

    public ObjectArrayList<BrushHandle> getBrushes() {
        return brushes;
    }

    public BrushHandle getActiveBrush() {
        return activeBrushHandle;
    }

    public int getRevision() {
        return revision;
    }
}
