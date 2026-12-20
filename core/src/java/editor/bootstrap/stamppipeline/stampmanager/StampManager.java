package editor.bootstrap.stamppipeline.stampmanager;

import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.stamppipeline.StampSetting;
import editor.bootstrap.stamppipeline.stamp.StampData;
import editor.bootstrap.stamppipeline.stamp.StampHandle;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import engine.assets.image.Pixmap;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.root.UtilityPackage.InternalException;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class StampManager extends ManagerPackage {

    /*
     * Owns every stamp and the one in use, the part the Sculpt Brush places
     * in place of a stroke, the way a creature kit holds its parts. A stamp
     * is a body part with its own bones, weights, morphs, UVs and layers, and
     * the loops it joins by. Stamps load from ARPG, one to a file, and are
     * listed by kind and then display name. The game's stamps are fixed: the
     * Hierarchy and Info Panel edit and delete them but make none, and every
     * change reaches here live, rebuilding the stamp in place under its ID. A
     * stamp picked in the Hierarchy becomes the stamp in use, and one chosen
     * in the Stamps tab is shown in the Info Panel. Every stamp has an emblem,
     * kept through StampThumbnailBranch. No stamp is in use until one is
     * chosen; placing it, Escape, or deleting it puts it down again. While
     * the Image Editor is the canvas worked last, the stamps shown are
     * pictures instead, read from the workspace through StampImageBranch,
     * one of them in use for the Image Editor's Brush to press the same way.
     */

    // Internal
    private InfoManager infoManager;
    private StampThumbnailBranch stampThumbnailBranch;
    private StampImageBranch stampImageBranch;
    private ToolManager toolManager;

    // Palette
    private Object2IntOpenHashMap<String> stampName2StampID;
    private ObjectArrayList<StampHandle> stampID2StampHandle;
    private ObjectArrayList<StampHandle> stamps;

    // Active
    private StampHandle activeStampHandle;
    private String activeImageStamp;

    // Status
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.stampName2StampID = RegistryUtility.createNameIndex();
        this.stampID2StampHandle = RegistryUtility.createPalette();
        this.stamps = new ObjectArrayList<>();
        this.stampThumbnailBranch = create(StampThumbnailBranch.class);
        this.stampImageBranch = create(StampImageBranch.class);
        create(StampLoader.class);
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.toolManager = get(ToolManager.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();

        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_STAMPS, this::rebuildStamp);
        infoManager.addDeleteListener(InfoSetting.INFO_SCHEMA_STAMPS, this::retireStamp);
        infoManager.addSelectionListener(InfoSetting.INFO_SCHEMA_STAMPS, entry -> selectStamp(entry.getEntryName()));
    }

    // Management \\

    int registerStampName(String stampName) {
        return RegistryUtility.registerID(
                stampName2StampID, stampID2StampHandle, stampName, EngineSetting.REGISTRY_INT_ID_COUNT);
    }

    void addStampData(StampData stampData) {

        StampHandle stampHandle = RegistryUtility.getHandle(stampID2StampHandle, stampData.getStampID());

        if (stampHandle == null) {
            stampHandle = create(StampHandle.class);
            stampID2StampHandle.set(stampData.getStampID(), stampHandle);
        }

        stampHandle.constructor(stampData);
        stampThumbnailBranch.invalidate(stampData.getStampID());

        if (!stamps.contains(stampHandle))
            stamps.add(stampHandle);

        stamps.sort((a, b) -> a.getCategory() != b.getCategory()
                ? a.getCategory().compareTo(b.getCategory())
                : String.CASE_INSENSITIVE_ORDER.compare(a.getDisplayName(), b.getDisplayName()));

        notifyChanged();
    }

    // Live Edit \\

    private void rebuildStamp(InfoEntryStruct infoEntryStruct) {
        try {
            ((StampLoader) internalLoader).build(infoEntryStruct.getEntryName(), infoEntryStruct.getArpg());
        } catch (InternalException e) {
            errorLog(StampSetting.STAMP_MESSAGE_REFUSED + e.getMessage());
        }
    }

    private void retireStamp(InfoEntryStruct infoEntryStruct) {

        StampHandle stampHandle = RegistryUtility.getHandle(
                stampName2StampID, stampID2StampHandle, infoEntryStruct.getEntryName());

        if (stampHandle == null || !stamps.remove(stampHandle))
            return;

        stampThumbnailBranch.release(stampHandle.getStampID());

        if (stampHandle == activeStampHandle)
            this.activeStampHandle = null;

        notifyChanged();
    }

    // Selection \\

    public void selectStamp(String stampName) {

        if (!hasStamp(stampName))
            return;

        StampHandle stampHandle = getStampHandleFromStampName(stampName);

        if (stampHandle == activeStampHandle)
            return;

        this.activeStampHandle = stampHandle;
        notifyChanged();
    }

    public void clearActiveStamp() {

        if (activeStampHandle == null)
            return;

        this.activeStampHandle = null;
        notifyChanged();
    }

    // Pictures \\

    public boolean showsImages() {
        return toolManager.getCanvas() == ToolCanvas.IMAGE_EDITOR;
    }

    public void refreshImages() {

        if (!stampImageBranch.scan())
            return;

        if (activeImageStamp != null && !stampImageBranch.hasName(activeImageStamp))
            this.activeImageStamp = null;

        notifyChanged();
    }

    public void selectImageStamp(String name) {

        if (!stampImageBranch.hasName(name) || name.equals(activeImageStamp))
            return;

        this.activeImageStamp = name;
        notifyChanged();
    }

    public void clearActiveImageStamp() {

        if (activeImageStamp == null)
            return;

        this.activeImageStamp = null;
        notifyChanged();
    }

    public void chooseStamp(String name) {

        if (showsImages()) {
            selectImageStamp(name);
            return;
        }

        selectStamp(name);
        showActiveStamp();
    }

    public void stepStamp(int step) {

        if (!showsImages()) {
            cycleStamp(step);
            showActiveStamp();
            return;
        }

        ObjectArrayList<String> names = stampImageBranch.getNames();
        int index = activeImageStamp != null ? names.indexOf(activeImageStamp) : step > 0 ? -1 : names.size();

        if (!names.isEmpty())
            selectImageStamp(names.get(Math.floorMod(index + step, names.size())));
    }

    public void cycleStamp(int step) {

        int index = activeStampHandle != null ? stamps.indexOf(activeStampHandle) : step > 0 ? -1 : stamps.size();

        if (!stamps.isEmpty())
            selectStamp(stamps.get(Math.floorMod(index + step, stamps.size())).getStampName());
    }

    public void showActiveStamp() {

        if (activeStampHandle == null)
            return;

        String stampName = activeStampHandle.getStampName();

        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_STAMPS, stampName, stampName);
    }

    // Status \\

    private void notifyChanged() {
        revision++;
    }

    // Accessible \\

    public StampHandle getStampHandleFromStampName(String stampName) {

        StampHandle stampHandle = RegistryUtility.getHandle(stampName2StampID, stampID2StampHandle, stampName);

        if (stampHandle == null)
            throwException("Stamp not found: \"" + stampName + "\"");

        return stampHandle;
    }

    public boolean hasStamp(String stampName) {

        StampHandle stampHandle = RegistryUtility.getHandle(stampName2StampID, stampID2StampHandle, stampName);

        return stampHandle != null && stamps.contains(stampHandle);
    }

    public int getThumbnail(StampHandle stampHandle) {
        return stampThumbnailBranch.getThumbnail(stampHandle);
    }

    public ObjectArrayList<StampHandle> getStamps() {
        return stamps;
    }

    public ObjectArrayList<String> getImageStamps() {
        return stampImageBranch.getNames();
    }

    public String getActiveImageStamp() {
        return activeImageStamp;
    }

    public int getImageThumbnail(String name) {
        return stampImageBranch.getThumbnail(name);
    }

    public Pixmap getImagePixmap(String name) {
        return stampImageBranch.getPixmap(name);
    }

    public StampHandle getActiveStamp() {
        return activeStampHandle;
    }

    public int getRevision() {
        return revision;
    }
}
