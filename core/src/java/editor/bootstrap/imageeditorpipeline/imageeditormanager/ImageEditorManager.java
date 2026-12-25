package editor.bootstrap.imageeditorpipeline.imageeditormanager;

import java.io.File;

import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.imagepipeline.ImageSetting;
import application.bootstrap.imagepipeline.imagebrush.ImageBrushStruct;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagelayer.ImageLayerStackInstance;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.imagepipeline.util.ImageColorUtility;
import application.bootstrap.imagepipeline.util.ImageMap;
import application.bootstrap.imagepipeline.util.ImageStroke;
import application.bootstrap.imagepipeline.util.MapGenerateUtility;
import application.bootstrap.imagepipeline.util.MapPaintRule;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorManager;
import editor.bootstrap.filemenupipeline.util.WorkspaceUtility;
import editor.bootstrap.imageeditorpipeline.ImageEditorSetting;
import editor.bootstrap.imageeditorpipeline.imageproject.ImageProjectInstance;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.layerspipeline.layers.LayerEdit;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.stamppipeline.stampmanager.StampManager;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.toolpipeline.util.ToolOption;
import editor.runtime.EditorSetting;
import engine.assets.image.Pixmap;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ImageEditorManager extends ManagerPackage {

    /*
     * Owns every image open in the Image Editor and the one being worked, as
     * a painting tool owns its documents; every Image Editor tab, the Layers
     * tab, the Maps tab and the Properties tab read it here. An image is made
     * through New at a size and background, opened by stepping through the
     * Images folder, and saved, copied, reverted and deleted through the File
     * menu. Its strokes paint the layer picked, or the map shown, with the
     * Tools tab's tool, the Brushes tab's brush and the Color Wheel's colour,
     * the one colour every painting window shares: Brush lays it over the
     * layer, Erase wears the layer clear and a map back to its neutral,
     * Smooth, Swirl and Scatter work what is there, Fill floods a run of one
     * colour and Pick takes the colour shown. Each stroke, fill and generated
     * map is one undo step of the document it painted, kept in order across
     * the image. Layers, maps, the image's files and its rows each live in
     * their own branch; the revision moves whenever what any tab shows may.
     */

    // Internal
    private ImageManager imageManager;
    private BrushManager brushManager;
    private ToolManager toolManager;
    private StampManager stampManager;
    private CharacterEditorManager characterEditorManager;
    private ImageProjectBranch imageProjectBranch;
    private ImageEditorLayerBranch imageEditorLayerBranch;
    private ImageEditorRowBranch imageEditorRowBranch;
    private ImageExchangeBranch imageExchangeBranch;
    private EditorMessageManager editorMessageManager;

    // Images
    private Object2ObjectOpenHashMap<String, ImageProjectInstance> imageName2Project;
    private ImageProjectInstance activeImageProjectInstance;

    // Stroke
    private ImageBrushStruct imageBrushStruct;
    private ImageStroke[] tool2Stroke;
    private ImageDocumentInstance strokeImageDocumentInstance;
    private int strokeRevision;

    // Import
    private String importPack;

    // State
    private String statusMessage;
    private int revision;

    // Scratch
    private Color colorScratch;
    private ObjectArrayList<String> nameScratch;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.imageProjectBranch = create(ImageProjectBranch.class);
        this.imageEditorLayerBranch = create(ImageEditorLayerBranch.class);
        create(ImageEditorMapBranch.class);
        this.imageEditorRowBranch = create(ImageEditorRowBranch.class);
        this.imageExchangeBranch = create(ImageExchangeBranch.class);

        // Images
        this.imageName2Project = new Object2ObjectOpenHashMap<>();

        // Stroke
        this.imageBrushStruct = new ImageBrushStruct();
        this.tool2Stroke = new ImageStroke[EditorTool.values().length];
        this.tool2Stroke[EditorTool.BRUSH.ordinal()] = ImageStroke.PAINT;
        this.tool2Stroke[EditorTool.ERASE.ordinal()] = ImageStroke.ERASE;
        this.tool2Stroke[EditorTool.SMOOTH.ordinal()] = ImageStroke.SMOOTH;
        this.tool2Stroke[EditorTool.SWIRL.ordinal()] = ImageStroke.SWIRL;
        this.tool2Stroke[EditorTool.SCATTER.ordinal()] = ImageStroke.SCATTER;

        // Import
        this.importPack = ImageEditorSetting.IMAGE_IMPORT_DEFAULT_PACK;

        // State
        this.statusMessage = ImageEditorSetting.IMAGE_EDITOR_MESSAGE_NONE;

        // Scratch
        this.colorScratch = new Color();
        this.nameScratch = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.imageManager = get(ImageManager.class);
        this.brushManager = get(BrushManager.class);
        this.toolManager = get(ToolManager.class);
        this.stampManager = get(StampManager.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    // Images \\

    public void newImage(String imageName, int width, int height, int background) {

        if (!isImageNameAvailable(imageName))
            return;

        ImageProjectInstance imageProjectInstance = createProject(imageName, width, height);
        Pixmap pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);

        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                pixmap.drawPixel(x, y, background);

        imageEditorLayerBranch.openLayer(imageProjectInstance, pixmap, ImageSetting.IMAGE_LAYER_BACKGROUND, 1f, true);
        imageEditorLayerBranch.recompositeAll(imageProjectInstance);
        imageProjectInstance.getStack().markLayersChanged(true);
        activate(imageProjectInstance);
        save(imageProjectInstance);
        setStatusMessage(ImageEditorSetting.IMAGE_EDITOR_MESSAGE_CREATED + imageName);
    }

    public void openImageFile(File file) {

        String imageName = WorkspaceUtility.toName(imageProjectBranch.getFolder(), file);

        if (imageName == null) {
            setStatusMessage(EditorSetting.WORKSPACE_MESSAGE_OUTSIDE + imageProjectBranch.getFolder().getPath());
            return;
        }

        openImage(imageName);
    }

    public void exportImage() {

        if (activeImageProjectInstance == null)
            return;

        endStroke();

        int written = imageExchangeBranch.export(activeImageProjectInstance);

        setStatusMessage(written == EngineSetting.INDEX_NOT_FOUND
                ? ImageEditorSetting.IMAGE_EXPORT_MESSAGE_NOT_WRITTEN + activeImageProjectInstance.getImageName()
                : ImageEditorSetting.IMAGE_EXPORT_MESSAGE_WRITTEN + written + ImageEditorSetting.IMAGE_EXPORT_MESSAGE_TO
                        + imageExchangeBranch.getExportFolder(activeImageProjectInstance.getImageName()).getPath());
    }

    public boolean canImport() {

        if (activeImageProjectInstance == null)
            return false;

        if (imageExchangeBranch.hasExports(activeImageProjectInstance.getImageName()))
            return true;

        setStatusMessage(ImageEditorSetting.IMAGE_IMPORT_MESSAGE_EXPORT_FIRST);

        return false;
    }

    public boolean isImportPack(String packName) {
        return imageExchangeBranch.isPack(packName);
    }

    public boolean isImportTileName(String tileName) {
        return imageExchangeBranch.isTileName(tileName);
    }

    public String getActiveImageStem() {
        return activeImageProjectInstance != null ? FileUtility.getFileName(activeImageProjectInstance.getImageName())
                : "";
    }

    public String getImportPack() {
        return importPack;
    }

    public void importImage(String packName, String tileName) {

        if (activeImageProjectInstance == null || !isImportPack(packName) || !isImportTileName(tileName))
            return;

        setStatusMessage(importMaps(
                imageExchangeBranch.getExportFolder(activeImageProjectInstance.getImageName()),
                packName,
                tileName));
    }

    public boolean hasMaps(File folder) {
        return imageExchangeBranch.hasMaps(folder);
    }

    public String importMaps(File folder, String packName, String tileName) {

        if (!isImportPack(packName) || !isImportTileName(tileName))
            return ImageEditorSetting.IMAGE_IMPORT_MESSAGE_REFUSED;

        this.importPack = packName;

        String refusal = imageExchangeBranch.importMaps(folder, packName, tileName);

        return refusal != null
                ? refusal
                : ImageEditorSetting.IMAGE_IMPORT_MESSAGE_IMPORTED + packName + InfoSetting.INFO_FOLDER_SEPARATOR
                        + tileName;
    }

    public File getImageFolder() {
        return imageProjectBranch.getFolder();
    }

    public void openImage(String imageName) {

        ImageProjectInstance imageProjectInstance = imageName2Project.get(imageName);

        if (imageProjectInstance == null)
            imageProjectInstance = readProject(imageName);

        if (imageProjectInstance == null) {
            setStatusMessage(ImageEditorSetting.IMAGE_EDITOR_MESSAGE_NOT_READ + imageName);
            return;
        }

        activate(imageProjectInstance);
    }

    public void cycleImage(int direction) {

        collectImageNames(nameScratch);

        if (nameScratch.isEmpty())
            return;

        int index = activeImageProjectInstance != null
                ? nameScratch.indexOf(activeImageProjectInstance.getImageName())
                : direction > 0 ? EngineSetting.INDEX_NOT_FOUND : nameScratch.size();

        openImage(nameScratch.get(Math.floorMod(index + direction, nameScratch.size())));
    }

    public void saveImage() {
        if (activeImageProjectInstance != null)
            save(activeImageProjectInstance);
    }

    public void saveAllImages() {
        for (ImageProjectInstance imageProjectInstance : imageName2Project.values())
            if (imageProjectInstance.isDirty())
                save(imageProjectInstance);
    }

    public void revertImage() {

        if (activeImageProjectInstance == null)
            return;

        endStroke();

        String imageName = activeImageProjectInstance.getImageName();

        closeProject(activeImageProjectInstance);

        if (imageProjectBranch.hasFile(imageName))
            openImage(imageName);

        setStatusMessage(ImageEditorSetting.IMAGE_EDITOR_MESSAGE_REVERTED + imageName);
    }

    public void deleteImage() {

        if (activeImageProjectInstance == null)
            return;

        String imageName = activeImageProjectInstance.getImageName();

        if (!imageProjectBranch.delete(activeImageProjectInstance)) {
            setStatusMessage(ImageEditorSetting.IMAGE_EDITOR_MESSAGE_NOT_DELETED + imageName);
            return;
        }

        closeProject(activeImageProjectInstance);
        setStatusMessage(ImageEditorSetting.IMAGE_EDITOR_MESSAGE_DELETED + imageName);
    }

    public void copyImage(String imageName) {

        if (activeImageProjectInstance == null || !isImageNameAvailable(imageName))
            return;

        endStroke();

        ImageProjectInstance imageProjectInstance = activeImageProjectInstance;
        File file = imageProjectBranch.resolveFile(imageName);

        if (!imageProjectBranch.write(imageProjectInstance, file)) {
            setStatusMessage(ImageEditorSetting.IMAGE_EDITOR_MESSAGE_NOT_SAVED + imageName);
            return;
        }

        openImage(imageName);
    }

    private void save(ImageProjectInstance imageProjectInstance) {

        endStroke();

        if (!imageProjectBranch.write(imageProjectInstance, imageProjectInstance.getFile())) {
            setStatusMessage(ImageEditorSetting.IMAGE_EDITOR_MESSAGE_NOT_SAVED + imageProjectInstance.getImageName());
            return;
        }

        markSaved(imageProjectInstance);
        setStatusMessage(ImageEditorSetting.IMAGE_EDITOR_MESSAGE_SAVED + imageProjectInstance.getImageName());
    }

    private void markSaved(ImageProjectInstance imageProjectInstance) {

        imageManager.markLayeredSaved(imageProjectInstance);

        for (ImageMap map : ImageMap.VALUES)
            if (imageProjectInstance.getMap(map) != null)
                imageProjectInstance.getMap(map).markSaved();

        imageProjectInstance.markMapsChanged(false);
    }

    private ImageProjectInstance createProject(String imageName, int width, int height) {

        ImageProjectInstance imageProjectInstance = create(ImageProjectInstance.class);

        imageProjectInstance.constructor(imageName, imageProjectBranch.resolveFile(imageName), width, height);
        imageEditorLayerBranch.openComposite(imageProjectInstance);
        imageName2Project.put(imageName, imageProjectInstance);

        return imageProjectInstance;
    }

    private ImageProjectInstance readProject(String imageName) {

        ArpgObjectStruct arpg = imageProjectBranch.readFile(imageName);

        if (arpg == null)
            return null;

        int width = imageProjectBranch.readWidth(arpg);
        int height = imageProjectBranch.readHeight(arpg);

        if (!isSizeValid(width) || !isSizeValid(height))
            return null;

        ImageProjectInstance imageProjectInstance = createProject(imageName, width, height);

        if (!imageProjectBranch.load(imageProjectInstance, arpg)
                || imageProjectInstance.getStack().getLayerCount() == 0) {
            closeProject(imageProjectInstance);
            return null;
        }

        imageEditorLayerBranch.recompositeAll(imageProjectInstance);
        markSaved(imageProjectInstance);

        return imageProjectInstance;
    }

    private void closeProject(ImageProjectInstance imageProjectInstance) {

        imageEditorLayerBranch.closeProject(imageProjectInstance);
        imageName2Project.remove(imageProjectInstance.getImageName());

        if (activeImageProjectInstance == imageProjectInstance)
            this.activeImageProjectInstance = null;

        notifyChanged();
    }

    private void activate(ImageProjectInstance imageProjectInstance) {

        endStroke();
        this.activeImageProjectInstance = imageProjectInstance;
        notifyChanged();
    }

    private void collectImageNames(ObjectArrayList<String> out) {

        out.clear();
        imageProjectBranch.collectImageNames(out);

        for (String imageName : imageName2Project.keySet())
            if (!out.contains(imageName))
                out.add(imageName);

        out.sort(null);
    }

    // Strokes \\

    public void beginStroke(int pixelX, int pixelY, boolean erasing) {

        ImageDocumentInstance targetImageDocumentInstance = resolveTarget();

        if (targetImageDocumentInstance == null)
            return;

        EditorTool tool = toolManager.getTool(ToolCanvas.IMAGE_EDITOR);

        if (armsStamp()) {
            pressStamp(targetImageDocumentInstance, pixelX, pixelY);
            return;
        }

        switch (tool) {

            case FILL -> {
                int before = targetImageDocumentInstance.getRevision();

                imageManager.fill(targetImageDocumentInstance, pixelX, pixelY, resolvePaintColor());
                recordStep(activeImageProjectInstance, targetImageDocumentInstance, before);
            }

            case PICK -> pickColor(pixelX, pixelY);

            default -> beginBrush(
                    targetImageDocumentInstance, erasing && tool == EditorTool.BRUSH ? EditorTool.ERASE : tool,
                    pixelX, pixelY);
        }
    }

    public boolean isBrushTool() {
        return tool2Stroke[toolManager.getTool(ToolCanvas.IMAGE_EDITOR).ordinal()] != null && !armsStamp();
    }

    public boolean armsStamp() {
        return toolManager.getTool(ToolCanvas.IMAGE_EDITOR) == EditorTool.BRUSH
                && stampManager.getActiveImageStamp() != null;
    }

    public void disarmStamp() {
        stampManager.clearActiveImageStamp();
    }

    private void pressStamp(ImageDocumentInstance targetImageDocumentInstance, int pixelX, int pixelY) {

        String stampName = stampManager.getActiveImageStamp();
        Pixmap picture = stampManager.getImagePixmap(stampName);

        disarmStamp();

        if (picture == null) {
            setStatusMessage(ImageEditorSetting.IMAGE_STAMP_MESSAGE_NOT_READ + stampName);
            return;
        }

        int before = targetImageDocumentInstance.getRevision();

        imageManager.press(
                targetImageDocumentInstance,
                picture,
                pixelX,
                pixelY,
                toolManager.getOption(ToolCanvas.IMAGE_EDITOR, ToolOption.SCALE),
                toolManager.getOption(ToolCanvas.IMAGE_EDITOR, ToolOption.TURN));
        recordStep(activeImageProjectInstance, targetImageDocumentInstance, before);
        setStatusMessage(ImageEditorSetting.IMAGE_STAMP_MESSAGE_PRESSED + stampName);
    }

    public void continueStroke(int pixelX, int pixelY) {
        if (strokeImageDocumentInstance != null)
            imageManager.continueStroke(strokeImageDocumentInstance, pixelX, pixelY, imageBrushStruct);
    }

    public void endStroke() {

        if (strokeImageDocumentInstance == null)
            return;

        imageManager.endStroke(strokeImageDocumentInstance);
        recordStep(activeImageProjectInstance, strokeImageDocumentInstance, strokeRevision);
        this.strokeImageDocumentInstance = null;
    }

    private void beginBrush(
            ImageDocumentInstance targetImageDocumentInstance,
            EditorTool tool,
            int pixelX,
            int pixelY) {

        ImageStroke stroke = tool2Stroke[tool.ordinal()];

        if (stroke == null)
            return;

        ToolCanvas canvas = ToolCanvas.IMAGE_EDITOR;
        ImageMap shownMap = activeImageProjectInstance.getShownMap();
        boolean layer = shownMap == ImageMap.ALBEDO;
        MapPaintRule rule = shownMap.getPaintRule();
        float brightness = characterEditorManager.getPaintHSB(ImageEditorSetting.IMAGE_PAINT_HSB_BRIGHTNESS);
        boolean ruled = stroke == ImageStroke.PAINT && !layer;

        imageBrushStruct.set(
                brushManager.getActiveBrush(),
                ruled ? rule.resolveStroke(brightness) : stroke,
                Math.round(toolManager.getOption(canvas, ToolOption.SIZE)),
                toolManager.getOption(canvas, ToolOption.STRENGTH) * (ruled ? rule.resolveAmount(brightness) : 1f),
                toolManager.getOption(canvas, ToolOption.TWIST),
                canvas.isBlending());
        imageBrushStruct.setRelief(rule.resolveRelief(brightness), rule.getGreen());
        imageBrushStruct.setTransparent(layer);
        imageBrushStruct.setColor(stroke == ImageStroke.ERASE && !layer
                ? activeImageProjectInstance.getShownMap().getNeutralColor()
                : resolvePaintColor());

        this.strokeImageDocumentInstance = targetImageDocumentInstance;
        this.strokeRevision = targetImageDocumentInstance.getRevision();
        imageManager.beginStroke(targetImageDocumentInstance, pixelX, pixelY, imageBrushStruct);
    }

    public void pickColor(int pixelX, int pixelY) {

        Pixmap shown = resolveShownPixmap();
        int picked = shown.getPixel(
                Math.clamp(pixelX, 0, shown.getWidth() - 1),
                Math.clamp(pixelY, 0, shown.getHeight() - 1));

        colorScratch.set(
                ImageColorUtility.toChannel(picked, EngineSetting.RGBA_RED_OFFSET)
                / EngineSetting.COLOR_CHANNEL_BYTE_MAX,
                ImageColorUtility.toChannel(picked, EngineSetting.RGBA_GREEN_OFFSET)
                / EngineSetting.COLOR_CHANNEL_BYTE_MAX,
                ImageColorUtility.toChannel(picked, EngineSetting.RGBA_BLUE_OFFSET)
                / EngineSetting.COLOR_CHANNEL_BYTE_MAX);
        characterEditorManager.setPaintHSB(
                colorScratch.getSaturation() > 0f ? colorScratch.getHue() : characterEditorManager.getPaintHSB(0),
                colorScratch.getSaturation(),
                colorScratch.getBrightness());
        notifyChanged();
    }

    private ImageDocumentInstance resolveTarget() {

        if (activeImageProjectInstance == null) {
            setStatusMessage(ImageEditorSetting.IMAGE_EDITOR_MESSAGE_NO_IMAGE);
            return null;
        }

        ImageMap shownMap = activeImageProjectInstance.getShownMap();

        if (shownMap == ImageMap.ALBEDO) {
            ImageLayerStackInstance imageLayerStackInstance = activeImageProjectInstance.getStack();
            return imageLayerStackInstance.getLayer(imageLayerStackInstance.getActiveLayer());
        }

        ImageDocumentInstance mapImageDocumentInstance = activeImageProjectInstance.getMap(shownMap);

        if (mapImageDocumentInstance == null)
            setStatusMessage(ImageEditorSetting.MAPS_MESSAGE_NOT_GENERATED);

        return mapImageDocumentInstance;
    }

    private int resolvePaintColor() {
        return MapGenerateUtility.toColor(
                characterEditorManager.getPaintColor(EngineSetting.RGBA_RED_OFFSET),
                characterEditorManager.getPaintColor(EngineSetting.RGBA_GREEN_OFFSET),
                characterEditorManager.getPaintColor(EngineSetting.RGBA_BLUE_OFFSET));
    }

    // History \\

    void recordStep(
            ImageProjectInstance imageProjectInstance,
            ImageDocumentInstance imageDocumentInstance,
            int revisionBefore) {
        if (imageManager.recordStep(imageProjectInstance, imageDocumentInstance, revisionBefore))
            notifyChanged();
    }

    public void undo() {
        stepHistory(true);
    }

    public void redo() {
        stepHistory(false);
    }

    private void stepHistory(boolean back) {

        if (activeImageProjectInstance == null)
            return;

        endStroke();

        if (imageManager.stepHistory(activeImageProjectInstance, back))
            notifyChanged();
    }

    // Layers \\

    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {

        if (activeImageProjectInstance == null)
            return;

        ImageLayerStackInstance imageLayerStackInstance = activeImageProjectInstance.getStack();

        for (int i = imageLayerStackInstance.getLayerCount() - 1; i >= 0; i--)
            roots.add(new LayerNodeStruct(
                    imageLayerStackInstance.getLayer(i).getImageName(),
                    imageLayerStackInstance.getLayerName(i),
                    i == imageLayerStackInstance.getActiveLayer()
                    && activeImageProjectInstance.getShownMap() == ImageMap.ALBEDO,
                    true,
                    imageLayerStackInstance.isLayerVisible(i)));
    }

    public void selectLayer(String layerKey) {

        if (activeImageProjectInstance == null)
            return;

        endStroke();
        activeImageProjectInstance.setShownMap(ImageMap.ALBEDO);
        imageEditorLayerBranch
                .selectLayer(activeImageProjectInstance,
                imageEditorLayerBranch.findLayer(activeImageProjectInstance, layerKey));
    }

    public void toggleLayerVisible(String layerKey) {
        if (activeImageProjectInstance != null)
            imageEditorLayerBranch.toggleLayerVisible(
                    activeImageProjectInstance,
                    imageEditorLayerBranch.findLayer(activeImageProjectInstance, layerKey));
    }

    // Rows \\

    public void buildPropertyRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        imageEditorRowBranch.buildPropertyRows(activeImageProjectInstance, rows);
    }

    public void buildMapRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        imageEditorRowBranch.buildMapRows(activeImageProjectInstance, rows);
    }

    public void select(String key) {

        endStroke();
        imageEditorRowBranch.select(activeImageProjectInstance, key);
    }

    public void step(String key, int steps) {
        imageEditorRowBranch.step(activeImageProjectInstance, key, steps);
    }

    public void cycle(String key, int direction) {
        imageEditorRowBranch.cycle(activeImageProjectInstance, key, direction);
    }

    public void act(String key) {

        endStroke();
        imageEditorRowBranch.act(activeImageProjectInstance, key);
    }

    public void editLayers(LayerEdit edit) {

        endStroke();

        if (activeImageProjectInstance == null) {
            setStatusMessage(ImageEditorSetting.IMAGE_EDITOR_MESSAGE_NO_IMAGE);
            return;
        }

        switch (edit) {
            case ADD -> imageEditorLayerBranch.addLayer(activeImageProjectInstance);
            case REMOVE -> imageEditorLayerBranch.removeLayer(activeImageProjectInstance);
            case MOVE_UP -> imageEditorLayerBranch.moveLayer(activeImageProjectInstance, 1);
            case MOVE_DOWN -> imageEditorLayerBranch.moveLayer(activeImageProjectInstance, -1);
            default -> {
            }
        }
    }

    public String getValueText(String key) {
        return imageEditorRowBranch.getValueText(activeImageProjectInstance, key);
    }

    public boolean isValueValid(String key, String text) {
        return imageEditorRowBranch.isValueValid(activeImageProjectInstance, key, text);
    }

    public void setValue(String key, String text) {
        imageEditorRowBranch.setValue(activeImageProjectInstance, key, text);
    }

    // State \\

    public void setStatusMessage(String statusMessage) {

        this.statusMessage = statusMessage;
        editorMessageManager.report(statusMessage);
        notifyChanged();
    }

    void notifyChanged() {
        revision++;
    }

    // Utility \\

    public boolean isImageNameAvailable(String imageName) {
        return FileUtility.isValidFileName(imageName, EditorSetting.NAME_INPUT_MAX_LENGTH)
                && !imageName2Project.containsKey(imageName) && !imageProjectBranch.hasFile(imageName);
    }

    public boolean isActiveImageName(String imageName) {
        return activeImageProjectInstance != null && activeImageProjectInstance.getImageName().equals(imageName);
    }

    public boolean isSizeValid(int size) {
        return size >= ImageEditorSetting.IMAGE_EDITOR_SIZE_MIN && size <= ImageEditorSetting.IMAGE_EDITOR_SIZE_MAX;
    }

    public int resolveBackground(int background) {
        return background == ImageEditorSetting.IMAGE_EDITOR_BACKGROUND_PAINT
                ? resolvePaintColor()
                : ImageEditorSetting.IMAGE_EDITOR_BACKGROUND_COLORS[background];
    }

    // Accessible \\

    public boolean hasActiveImage() {
        return activeImageProjectInstance != null;
    }

    public ImageProjectInstance getActiveProject() {
        return activeImageProjectInstance;
    }

    public Pixmap resolveShownPixmap() {

        ImageDocumentInstance mapImageDocumentInstance =
                activeImageProjectInstance.getMap(activeImageProjectInstance.getShownMap());

        return mapImageDocumentInstance != null ? mapImageDocumentInstance.getPixmap()
                : activeImageProjectInstance.getStack().getComposite();
    }

    public int useShownTexture() {

        ImageMap shownMap = activeImageProjectInstance.getShownMap();

        if (shownMap == ImageMap.ALBEDO)
            return imageManager.useTexture(activeImageProjectInstance.getComposite());

        ImageDocumentInstance mapImageDocumentInstance = activeImageProjectInstance.getMap(shownMap);

        return mapImageDocumentInstance != null ? imageManager.useTexture(mapImageDocumentInstance) : 0;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public int getRevision() {
        return revision;
    }
}
