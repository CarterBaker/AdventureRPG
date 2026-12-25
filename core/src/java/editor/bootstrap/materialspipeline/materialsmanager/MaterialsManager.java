package editor.bootstrap.materialspipeline.materialsmanager;

import java.io.File;

import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.filemenupipeline.util.WorkspaceUtility;
import editor.bootstrap.imageeditorpipeline.ImageEditorSetting;
import editor.bootstrap.imageeditorpipeline.imageeditormanager.ImageEditorManager;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.materialspipeline.MaterialsSetting;
import editor.bootstrap.materialspipeline.materials.MaterialDocumentInstance;
import editor.bootstrap.materialspipeline.materials.MaterialDropProvider;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import editor.runtime.EditorSetting;
import editor.runtime.materials.MaterialsContext;
import editor.runtime.palette.PaletteContext;
import engine.assets.image.Pixmap;
import engine.root.ContextPackage;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MaterialsManager extends ManagerPackage {

    /*
     * Owns the editor's materials: every texture of every baked pack, pack by
     * pack in name order, the one chosen, which every window that lays a
     * material reads, as the Brushes tab holds the one brush every canvas
     * strokes with, and the material of the workspace open, made from a
     * texture with maps and parameters of its own, as a texturing tool makes
     * one. Choosing the open material makes it the one laid: the Material
     * Viewer shows it and the Paint tab lays its maps, while
     * the hair and items, which take only the game's textures, take its base
     * until it is imported. Every edit of the open material is a step of its
     * undo history. A material pressed in the Materials tab is chosen
     * and picked up; held, it is carried over the windows, and once let go it
     * is dropped on the window under the pointer when that window takes
     * materials. A release is seen on the first frame no drag is reported,
     * whichever runs first in a frame, the tab's drag or this update. The
     * revision moves whenever the list or what is chosen changes, the value
     * revision whenever only a value of the open material does. Painting
     * lays the material chosen instead of the colour while the Materials tab
     * was worked in after the Palette, as a texturing tool's fill swaps
     * between a colour and a material; working in the Palette again paints
     * the colour. Content selected in the Hierarchy that names a texture
     * makes it the material chosen, so the Material Viewer shows it.
     */

    // Internal
    private InfoManager infoManager;
    private TextureManager textureManager;
    private WindowManager windowManager;
    private ImageEditorManager imageEditorManager;
    private ActiveWindowManager activeWindowManager;
    private MaterialDocumentBranch materialDocumentBranch;
    private MaterialSampleBranch materialSampleBranch;
    private MaterialThumbnailBranch materialThumbnailBranch;
    private MaterialRowBranch materialRowBranch;
    private MaterialHistoryBranch materialHistoryBranch;
    private EditorMessageManager editorMessageManager;

    // Palette
    private ObjectArrayList<String> packNames;
    private Object2ObjectOpenHashMap<String, ObjectArrayList<String>> packName2MaterialNames;
    private ObjectArrayList<String> materialNames;

    // Selection
    private String selectedMaterial;
    private MaterialDocumentInstance materialDocumentInstance;
    private boolean documentChosen;

    // Drag
    private String draggedMaterial;
    private boolean dragReported;

    // Directory
    private File exportRoot;

    // Status
    private int revision;
    private int valueRevision;
    private String statusMessage;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.materialDocumentBranch = create(MaterialDocumentBranch.class);
        this.materialSampleBranch = create(MaterialSampleBranch.class);
        this.materialThumbnailBranch = create(MaterialThumbnailBranch.class);
        this.materialRowBranch = create(MaterialRowBranch.class);
        this.materialHistoryBranch = create(MaterialHistoryBranch.class);

        // Palette
        this.packName2MaterialNames = new Object2ObjectOpenHashMap<>();
        this.materialNames = new ObjectArrayList<>();

        // Selection
        this.selectedMaterial = MaterialsSetting.MATERIALS_DEFAULT_MATERIAL;

        // Directory
        this.exportRoot = new File(
                WorkspaceUtility.resolveFolder(internal.path, ImageEditorSetting.IMAGE_EXPORT_DIRECTORY),
                MaterialsSetting.MATERIALS_EXPORT_DIRECTORY);

        // Status
        this.statusMessage = "";
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.textureManager = get(TextureManager.class);
        this.windowManager = get(WindowManager.class);
        this.imageEditorManager = get(ImageEditorManager.class);
        this.activeWindowManager = get(ActiveWindowManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    @Override
    protected void awake() {
        infoManager.addSelectionListener(this::followSelection);
    }

    // Update \\

    @Override
    protected void update() {

        if (draggedMaterial == null)
            return;

        if (dragReported) {
            dragReported = false;
            return;
        }

        String material = draggedMaterial;

        draggedMaterial = null;
        drop(material);
    }

    // Palette \\

    private void resolvePalette() {

        if (packNames != null)
            return;

        this.packNames = textureManager.getPackNames();

        for (int i = 0; i < packNames.size(); i++) {

            ObjectArrayList<String> names = textureManager.getTextureNamesInArray(packNames.get(i));

            packName2MaterialNames.put(packNames.get(i), names);
            materialNames.addAll(names);
        }
    }

    public String stepMaterialName(String materialName, int direction) {

        resolvePalette();

        if (materialNames.isEmpty())
            return materialName;

        int index = materialNames.indexOf(materialName);

        if (index == EngineSetting.INDEX_NOT_FOUND)
            return materialNames.get(direction > 0 ? 0 : materialNames.size() - 1);

        return materialNames.get(Math.floorMod(index + direction, materialNames.size()));
    }

    // Selection \\

    public void selectMaterial(String materialName) {

        if (!hasMaterial(materialName) || materialName.equals(selectedMaterial) && !documentChosen)
            return;

        this.selectedMaterial = materialName;
        this.documentChosen = false;
        changeSource();
    }

    private void followSelection(InfoEntryStruct infoEntryStruct) {

        String textureName = infoManager.findResourceName(infoEntryStruct, EngineSetting.BLOCK_TEXTURE_PATH);

        if (textureName != null)
            selectMaterial(textureName);
    }

    public void cycleMaterial(int direction) {
        selectMaterial(stepMaterialName(selectedMaterial, direction));
    }

    public void chooseDocument() {

        if (materialDocumentInstance == null || documentChosen)
            return;

        this.documentChosen = true;
        this.selectedMaterial = materialDocumentInstance.getBaseTexture();
        changeSource();
    }

    private void changeSource() {

        this.statusMessage = "";
        materialSampleBranch.retain(getChosenDocument(), selectedMaterial);
        revision++;
    }

    // Drag \\

    public void dragMaterial(String materialName) {

        selectMaterial(materialName);
        this.draggedMaterial = materialName;
        this.dragReported = true;
    }

    private void drop(String materialName) {

        WindowInstance windowInstance = windowManager.getHoveredWindow();
        ContextPackage context =
                windowInstance != null && windowInstance.hasContext() ? windowInstance.getContext() : null;

        if (context instanceof MaterialDropProvider provider)
            provider.dropMaterial(materialName);
    }

    // Edit \\

    void setBaseTexture(String textureName) {

        if (materialDocumentInstance == null || !hasMaterial(textureName))
            return;

        materialHistoryBranch.record(materialDocumentInstance, null);
        materialDocumentInstance.setBaseTexture(textureName);

        if (documentChosen)
            this.selectedMaterial = textureName;

        changeSource();
    }

    void setMapTexture(int map, String textureName) {

        if (materialDocumentInstance == null || !textureName.isEmpty() && !hasMaterial(textureName))
            return;

        materialHistoryBranch.record(materialDocumentInstance, null);
        materialDocumentInstance.setMapTexture(map, textureName);
        changeSource();
    }

    void setMapImage(int map, File imageFile) {

        if (materialDocumentInstance == null)
            return;

        Pixmap image = materialSampleBranch.readImage(imageFile);

        if (image == null) {
            setStatusMessage(MaterialsSetting.MATERIALS_MESSAGE_NOT_IMAGE + imageFile.getPath());
            return;
        }

        String imagePath = materialDocumentBranch.toImagePath(imageFile);

        image.dispose();
        materialHistoryBranch.record(materialDocumentInstance, null);
        materialSampleBranch.forgetImage(imagePath);
        materialDocumentInstance.setMapImage(map, imagePath);
        changeSource();
        setStatusMessage(MaterialsSetting.MATERIALS_MESSAGE_IMAGE + imagePath);
    }

    void setParameter(int parameter, float value, String rowKey) {

        if (materialDocumentInstance == null)
            return;

        boolean wasDirty = materialDocumentInstance.isDirty();

        materialHistoryBranch.record(materialDocumentInstance, rowKey);
        materialDocumentInstance.setParameter(parameter, value);
        valueRevision++;

        if (!wasDirty)
            revision++;
    }

    // Sample \\

    public int sampleMap(int map, float u, float v) {

        float tiling = getParameter(MaterialsSetting.MATERIALS_PARAMETER_TILING);

        return materialSampleBranch.sample(getChosenDocument(), selectedMaterial, map, u * tiling, v * tiling);
    }

    public boolean hasThumbnail(String materialName) {
        return materialThumbnailBranch.hasThumbnail(materialName);
    }

    public int resolveThumbnail(String materialName) {
        return materialThumbnailBranch.resolveThumbnail(materialName);
    }

    public int usePreviewTexture(int map) {
        return materialSampleBranch.usePreviewTexture(getChosenDocument(), selectedMaterial, map);
    }

    // Rows \\

    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        materialRowBranch.buildRows(rows);
    }

    public void stepRow(String key, int steps) {
        materialRowBranch.step(key, steps);
    }

    public void cycleRow(String key, int direction) {
        materialRowBranch.cycle(key, direction);
    }

    public String getRowValueText(String key) {
        return materialRowBranch.getValueText(key);
    }

    public boolean isRowValueValid(String key, String text) {
        return materialRowBranch.isValueValid(key, text);
    }

    public void setRowValue(String key, String text) {
        materialRowBranch.setValue(key, text);
    }

    public void setRowImage(String key, File imageFile) {
        materialRowBranch.setImage(key, imageFile);
    }

    public File getImageFolder() {
        return materialDocumentBranch.getImageFolder();
    }

    // History \\

    public void undoMaterial() {
        if (requireDocument() && materialHistoryBranch.undo(materialDocumentInstance))
            restore();
    }

    public void redoMaterial() {
        if (requireDocument() && materialHistoryBranch.redo(materialDocumentInstance))
            restore();
    }

    private void restore() {

        if (documentChosen)
            this.selectedMaterial = materialDocumentInstance.getBaseTexture();

        changeSource();
        valueRevision++;
    }

    // Files \\

    public boolean isMaterialNameAvailable(String materialName) {
        return materialDocumentBranch.isNameAvailable(materialName);
    }

    public void newMaterial(String materialName) {

        if (!isMaterialNameAvailable(materialName))
            return;

        MaterialDocumentInstance createdMaterialDocumentInstance = create(MaterialDocumentInstance.class);

        createdMaterialDocumentInstance.constructor(materialName, selectedMaterial);

        if (!materialDocumentBranch.write(createdMaterialDocumentInstance)) {
            setStatusMessage(MaterialsSetting.MATERIALS_MESSAGE_NOT_WRITTEN + materialName);
            return;
        }

        createdMaterialDocumentInstance.markSaved();
        open(createdMaterialDocumentInstance);
        setStatusMessage(MaterialsSetting.MATERIALS_MESSAGE_CREATED + materialName);
    }

    public File getMaterialFolder() {
        return materialDocumentBranch.getFolder();
    }

    public void openMaterialFile(File file) {

        String materialName = materialDocumentBranch.toMaterialName(file);

        if (materialName == null) {
            setStatusMessage(EditorSetting.WORKSPACE_MESSAGE_OUTSIDE + getMaterialFolder().getPath());
            return;
        }

        MaterialDocumentInstance readMaterialDocumentInstance = materialDocumentBranch.read(materialName);

        if (readMaterialDocumentInstance == null || !hasMaterial(readMaterialDocumentInstance.getBaseTexture())) {
            setStatusMessage(MaterialsSetting.MATERIALS_MESSAGE_NOT_READ + materialName);
            return;
        }

        open(readMaterialDocumentInstance);
    }

    private void open(MaterialDocumentInstance openedMaterialDocumentInstance) {

        materialHistoryBranch.clear();
        this.materialDocumentInstance = openedMaterialDocumentInstance;
        this.documentChosen = false;
        chooseDocument();
    }

    public void saveMaterial() {

        if (!requireDocument())
            return;

        if (!materialDocumentBranch.write(materialDocumentInstance)) {
            setStatusMessage(MaterialsSetting.MATERIALS_MESSAGE_NOT_WRITTEN
                    + materialDocumentInstance.getMaterialName());
            return;
        }

        materialDocumentInstance.markSaved();
        setStatusMessage(MaterialsSetting.MATERIALS_MESSAGE_SAVED + materialDocumentInstance.getMaterialName());
    }

    public void revertMaterial() {

        if (!requireDocument())
            return;

        MaterialDocumentInstance readMaterialDocumentInstance =
                materialDocumentBranch.read(materialDocumentInstance.getMaterialName());

        if (readMaterialDocumentInstance == null || !hasMaterial(readMaterialDocumentInstance.getBaseTexture())) {
            setStatusMessage(MaterialsSetting.MATERIALS_MESSAGE_NOT_READ + materialDocumentInstance.getMaterialName());
            return;
        }

        boolean chosen = documentChosen;

        materialHistoryBranch.clear();
        this.materialDocumentInstance = readMaterialDocumentInstance;

        if (chosen)
            this.selectedMaterial = readMaterialDocumentInstance.getBaseTexture();

        changeSource();
        valueRevision++;
        setStatusMessage(MaterialsSetting.MATERIALS_MESSAGE_REVERTED + readMaterialDocumentInstance.getMaterialName());
    }

    public boolean isOpenMaterialName(String materialName) {
        return materialDocumentInstance != null && materialDocumentInstance.getMaterialName().equals(materialName);
    }

    public void deleteMaterial() {

        if (!requireDocument())
            return;

        String materialName = materialDocumentInstance.getMaterialName();

        if (!materialDocumentBranch.delete(materialName)) {
            setStatusMessage(MaterialsSetting.MATERIALS_MESSAGE_NOT_DELETED + materialName);
            return;
        }

        materialHistoryBranch.clear();
        this.materialDocumentInstance = null;
        this.documentChosen = false;
        changeSource();
        setStatusMessage(MaterialsSetting.MATERIALS_MESSAGE_DELETED + materialName);
    }

    // Exchange \\

    public void exportMaterial() {

        if (!requireDocument())
            return;

        File folder = resolveExportFolder();
        int written =
                materialSampleBranch
                .export(materialDocumentInstance, folder, materialDocumentInstance.getMaterialName());

        setStatusMessage(written == EngineSetting.INDEX_NOT_FOUND
                ? ImageEditorSetting.IMAGE_EXPORT_MESSAGE_NOT_WRITTEN + materialDocumentInstance.getMaterialName()
                : ImageEditorSetting.IMAGE_EXPORT_MESSAGE_WRITTEN + written + ImageEditorSetting.IMAGE_EXPORT_MESSAGE_TO
                        + folder.getPath());
    }

    public boolean canImport() {

        if (!requireDocument())
            return false;

        if (imageEditorManager.hasMaps(resolveExportFolder()))
            return true;

        setStatusMessage(MaterialsSetting.MATERIALS_MESSAGE_EXPORT_FIRST);

        return false;
    }

    public void importMaterial(String packName, String tileName) {

        if (!requireDocument())
            return;

        setStatusMessage(imageEditorManager.importMaps(resolveExportFolder(), packName, tileName));
    }

    private File resolveExportFolder() {
        return new File(exportRoot, materialDocumentInstance.getMaterialName());
    }

    private boolean requireDocument() {

        if (materialDocumentInstance != null)
            return true;

        setStatusMessage(MaterialsSetting.MATERIALS_MESSAGE_NONE_OPEN);

        return false;
    }

    // Status \\

    private void setStatusMessage(String message) {

        this.statusMessage = message;
        editorMessageManager.report(message);
        revision++;
    }

    // Accessible \\

    public ObjectArrayList<String> getPackNames() {

        resolvePalette();

        return packNames;
    }

    public ObjectArrayList<String> getMaterialNames(String packName) {

        resolvePalette();

        return packName2MaterialNames.get(packName);
    }

    public boolean isPaintingMaterial() {

        WindowInstance recentWindowInstance =
                activeWindowManager.findRecent(MaterialsContext.class, PaletteContext.class);

        return recentWindowInstance != null && recentWindowInstance.getContext() instanceof MaterialsContext;
    }

    public boolean hasMaterial(String materialName) {
        return textureManager.hasTexture(materialName);
    }

    public String getSelectedMaterial() {
        return selectedMaterial;
    }

    public MaterialDocumentInstance getDocument() {
        return materialDocumentInstance;
    }

    public MaterialDocumentInstance getChosenDocument() {
        return documentChosen ? materialDocumentInstance : null;
    }

    public float getParameter(int parameter) {
        return documentChosen
                ? materialDocumentInstance.getParameter(parameter)
                : MaterialsSetting.MATERIALS_PARAMETER_DEFAULT[parameter];
    }

    public String getChosenName() {
        return documentChosen ? materialDocumentInstance.getMaterialName() : selectedMaterial;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public boolean isDragging() {
        return draggedMaterial != null;
    }

    public int getRevision() {
        return revision;
    }

    public int getValueRevision() {
        return valueRevision;
    }
}
