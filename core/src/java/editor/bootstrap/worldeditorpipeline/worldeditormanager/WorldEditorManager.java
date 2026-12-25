package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import java.io.File;

import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.imagepipeline.imagebrush.ImageBrushStruct;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.imagepipeline.imageregion.ImageRegionStruct;
import application.bootstrap.imagepipeline.util.ImageStroke;
import application.bootstrap.mappipeline.mapmanager.MapManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.rivermanager.RiverManager;
import application.bootstrap.worldpipeline.util.WorldElevationUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.cameraplannerpipeline.cameraplannermanager.CameraPlannerManager;
import editor.bootstrap.propertiespipeline.properties.PropertyRowSource;
import editor.bootstrap.settlementplannerpipeline.settlementplannermanager.SettlementPlannerManager;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.toolpipeline.util.ToolOption;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import editor.bootstrap.worldeditorpipeline.worldbiome.WorldBiomeEntryStruct;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldEditorLayer;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldEditorMode;
import engine.assets.image.Pixmap;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector3Double;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

public class WorldEditorManager extends ManagerPackage {

    /*
     * Owns the world editor's shared state: the planet picked in the
     * Hierarchy, none until one is, held by WorldPlanetBranch, its two layers,
     * its biome image and its height layer, each opened through ImageManager
     * on the world's own pixels so generation reads every stroke at once, the
     * palette of biomes the image can paint, the selected biome, the World
     * Editor's mode, Paint, Settlements or Cameras, and the status line. The
     * World Editor works on the layer picked in the Layers tab, and every call
     * that paints names the layer it paints. The mode follows what is being
     * worked on: selecting a biome paints, selecting a settlement or construct
     * in the Hierarchy or the Settlement Planner places those, and working in
     * the Camera Planner places cameras. Each layer's windows work on one tool
     * canvas, its tool and options kept by ToolManager for the layer or, on
     * the biomes, for the mode placing, and every stroke is made with
     * BrushManager's brush in use and the tool's own strength and twist,
     * dithered on the biome image, whose colors name biomes, and blended on
     * the height layer, which is raised, lowered, smoothed, flattened,
     * swirled, roughened and erased and never painted from a palette. Height
     * levels are described through WorldHeightBranch, and the placements the
     * Select tool holds through WorldSelectionBranch. Each edited region of
     * either layer is handed to MapManager, which regenerates only the map
     * tiles it reaches, and to WorldStreamManager, which restreams only the
     * preview and Dev terrain it reaches once the edits settle; the palette
     * follows every live biome rebuild. History undoes each layer on its own,
     * and what is placed through WorldPlacementHistoryBranch while placing,
     * while saving and reloading take both layers together. Biome edits from
     * the Info Panel reach the engine, and biome selection stays in step with
     * the hierarchy, through WorldBiomeBranch, and tree species edits reach it
     * through WorldTreeBranch. Settlements, constructs and cameras hand-picked
     * onto the world are kept through WorldPlacementBranch and saved and
     * reloaded with the images; what is placed, by a tool or dropped from a
     * planner, is the design of the planner the mode places for, and each
     * placement picked is edited by the planner that designs its kind.
     */

    // Internal
    private WorldManager worldManager;
    private BiomeManager biomeManager;
    private MapManager mapManager;
    private WorldStreamManager worldStreamManager;
    private RiverManager riverManager;
    private ImageManager imageManager;
    private SettlementPlannerManager settlementPlannerManager;
    private CameraPlannerManager cameraPlannerManager;
    private ToolManager toolManager;
    private BrushManager brushManager;
    private WorldBiomeBranch worldBiomeBranch;
    private WorldHeightBranch worldHeightBranch;
    private WorldPlacementBranch worldPlacementBranch;
    private WorldPlacementHistoryBranch worldPlacementHistoryBranch;
    private WorldSelectionBranch worldSelectionBranch;
    private WorldCubeBranch worldCubeBranch;
    private WorldPlanetBranch worldPlanetBranch;
    private WorldMapPageBranch worldMapPageBranch;
    private EditorMessageManager editorMessageManager;

    // World
    private ImageDocumentInstance worldImageDocumentInstance;
    private ImageDocumentInstance heightImageDocumentInstance;

    // Palette
    private ObjectArrayList<WorldBiomeEntryStruct> palette;
    private ObjectArrayList<String> paintedNames;
    private IntArrayList paintedColors;
    private ObjectOpenHashSet<String> worldBiomeNames;
    private WorldHandle paletteWorldHandle;
    private boolean paletteStale;
    private int paletteBiomeRevision;
    private int paletteRevision;

    // Brush
    private WorldEditorMode activeMode;
    private String selectedBiomeName;
    private ImageBrushStruct imageBrushStruct;

    // Tools
    private ImageStroke[][] layer2Tool2Stroke;
    private ImageStroke[][] layer2Tool2InvertedStroke;

    // Status
    private String statusMessage;
    private int revision;

    // Scratch
    private StringBuilder statusStringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.worldBiomeBranch = create(WorldBiomeBranch.class);
        this.worldHeightBranch = create(WorldHeightBranch.class);
        create(WorldTreeBranch.class);
        this.worldPlacementBranch = create(WorldPlacementBranch.class);
        this.worldPlacementHistoryBranch = create(WorldPlacementHistoryBranch.class);
        this.worldSelectionBranch = create(WorldSelectionBranch.class);
        this.worldCubeBranch = create(WorldCubeBranch.class);
        this.worldPlanetBranch = create(WorldPlanetBranch.class);
        this.worldMapPageBranch = create(WorldMapPageBranch.class);

        // Palette
        this.palette = new ObjectArrayList<>();
        this.paintedNames = new ObjectArrayList<>();
        this.paintedColors = new IntArrayList();
        this.worldBiomeNames = new ObjectOpenHashSet<>();
        this.paletteBiomeRevision = EngineSetting.INDEX_NOT_FOUND;

        // Brush
        this.activeMode = WorldEditorMode.PAINT;
        this.imageBrushStruct = new ImageBrushStruct();

        // Tools
        this.layer2Tool2Stroke = new ImageStroke[WorldEditorLayer.VALUES.length][EditorTool.VALUES.length];
        this.layer2Tool2InvertedStroke = new ImageStroke[WorldEditorLayer.VALUES.length][EditorTool.VALUES.length];
        mapStroke(WorldEditorLayer.BIOMES, EditorTool.BRUSH, ImageStroke.PAINT, ImageStroke.PAINT);
        mapStroke(WorldEditorLayer.BIOMES, EditorTool.SMOOTH, ImageStroke.SMOOTH, ImageStroke.SMOOTH);
        mapStroke(WorldEditorLayer.BIOMES, EditorTool.SWIRL, ImageStroke.SWIRL, ImageStroke.SWIRL);
        mapStroke(WorldEditorLayer.BIOMES, EditorTool.SCATTER, ImageStroke.SCATTER, ImageStroke.SCATTER);
        mapStroke(WorldEditorLayer.HEIGHTS, EditorTool.BRUSH, ImageStroke.RAISE, ImageStroke.LOWER);
        mapStroke(WorldEditorLayer.HEIGHTS, EditorTool.SMOOTH, ImageStroke.SMOOTH, ImageStroke.SMOOTH);
        mapStroke(WorldEditorLayer.HEIGHTS, EditorTool.FLATTEN, ImageStroke.PAINT, ImageStroke.PAINT);
        mapStroke(WorldEditorLayer.HEIGHTS, EditorTool.SWIRL, ImageStroke.SWIRL, ImageStroke.SWIRL);
        mapStroke(WorldEditorLayer.HEIGHTS, EditorTool.SCATTER, ImageStroke.SCATTER, ImageStroke.SCATTER);
        mapStroke(WorldEditorLayer.HEIGHTS, EditorTool.ERASE, ImageStroke.PAINT, ImageStroke.PAINT);

        // Scratch
        this.statusStringBuilder = new StringBuilder();
    }

    private void mapStroke(WorldEditorLayer layer, EditorTool tool, ImageStroke stroke, ImageStroke invertedStroke) {

        layer2Tool2Stroke[layer.ordinal()][tool.ordinal()] = stroke;
        layer2Tool2InvertedStroke[layer.ordinal()][tool.ordinal()] = invertedStroke;
    }

    @Override
    protected void get() {

        this.worldManager = get(WorldManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.mapManager = get(MapManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.riverManager = get(RiverManager.class);
        this.imageManager = get(ImageManager.class);
        this.settlementPlannerManager = get(SettlementPlannerManager.class);
        this.cameraPlannerManager = get(CameraPlannerManager.class);
        this.toolManager = get(ToolManager.class);
        this.brushManager = get(BrushManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        syncPalette();

        if (getWorldHandle() != null)
            worldSelectionBranch.sync(getWorldHandle());
    }

    // World \\

    public ImageDocumentInstance getWorldImage() {
        return worldImageDocumentInstance;
    }

    public ImageDocumentInstance getHeightImage() {
        return heightImageDocumentInstance;
    }

    public ImageDocumentInstance getImage(WorldEditorLayer layer) {
        return layer == WorldEditorLayer.HEIGHTS ? getHeightImage() : getWorldImage();
    }

    void adoptWorld(WorldHandle worldHandle) {

        if (worldImageDocumentInstance != null) {
            imageManager.endStroke(worldImageDocumentInstance);
            imageManager.endStroke(heightImageDocumentInstance);
        }

        worldSelectionBranch.clear();
        this.worldImageDocumentInstance = openWorldImage(worldHandle);
        this.heightImageDocumentInstance = openLayerImage(
                worldHandle,
                worldHandle.getWorldName() + WorldEditorSetting.WORLD_EDITOR_HEIGHT_IMAGE_SUFFIX,
                worldHandle.getMap().getHeightFiles(),
                worldHandle.getHeightLayer());
        this.statusMessage = null;
        notifyChanged();
    }

    private ImageDocumentInstance openWorldImage(WorldHandle worldHandle) {
        return openLayerImage(
                worldHandle, worldHandle.getWorldName(), worldHandle.getMap().getMapFiles(), worldHandle.getWorld());
    }

    private ImageDocumentInstance openLayerImage(
            WorldHandle layerWorldHandle,
            String imageName,
            File[] files,
            Pixmap pixmap) {

        if (!imageManager.hasImage(imageName))
            imageManager.addEditListener(imageName, region -> restreamRegion(layerWorldHandle, region));

        ImageDocumentInstance imageDocumentInstance = imageManager.openImage(imageName, files, pixmap, true);

        if (layerWorldHandle.isGlobe())
            imageDocumentInstance.setCubeFaces(pixmap.getHeight());

        return imageDocumentInstance;
    }

    private void restreamRegion(WorldHandle editedWorldHandle, ImageRegionStruct imageRegionStruct) {

        worldMapPageBranch.markEdited(editedWorldHandle, imageRegionStruct);
        restreamPixels(
                editedWorldHandle,
                imageRegionStruct.getMinX(),
                imageRegionStruct.getMinY(),
                imageRegionStruct.getMaxX(),
                imageRegionStruct.getMaxY());
    }

    void replaceMapColor(String worldName, int mapColor, int replacementMapColor) {

        if (!worldManager.hasPlanetFile(worldName) || !worldManager.hasPlanetImages(worldName))
            return;

        WorldHandle replacedWorldHandle = worldManager.getWorldHandleFromWorldName(worldName);

        worldManager.openMap(replacedWorldHandle);

        ImageDocumentInstance imageDocumentInstance = openWorldImage(replacedWorldHandle);

        imageManager.replaceColor(imageDocumentInstance, toImageColor(mapColor), toImageColor(replacementMapColor));
        setStatusMessage(saveImage(replacedWorldHandle, imageDocumentInstance)
                ? WorldEditorSetting.WORLD_EDITOR_MESSAGE_SAVED + imageDocumentInstance.getImageName()
                : WorldEditorSetting.WORLD_EDITOR_MESSAGE_SAVE_FAILED + imageDocumentInstance.getImageName());
    }

    private boolean saveImage(WorldHandle savedWorldHandle, ImageDocumentInstance imageDocumentInstance) {

        if (!imageManager.saveImage(imageDocumentInstance))
            return false;

        worldManager.refreshOverview(savedWorldHandle);

        return true;
    }

    void restreamPixels(
            WorldHandle editedWorldHandle,
            int minPixelX,
            int minPixelY,
            int maxPixelX,
            int maxPixelY) {

        mapManager.invalidateWorldPixels(editedWorldHandle, minPixelX, minPixelY, maxPixelX, maxPixelY);
        worldStreamManager.requestLiveRebuild(editedWorldHandle, minPixelX, minPixelY, maxPixelX, maxPixelY);
        riverManager.invalidateNetwork(editedWorldHandle);
    }

    public void restreamWorld(WorldHandle editedWorldHandle) {

        Pixmap world = editedWorldHandle.getWorld();

        restreamPixels(editedWorldHandle, 0, 0, world.getWidth() - 1, world.getHeight() - 1);
    }

    // Palette \\

    private void syncPalette() {

        int biomeRevision = biomeManager.getRevision();
        WorldHandle shownWorldHandle = getWorldHandle();

        if (biomeRevision == paletteBiomeRevision && shownWorldHandle == paletteWorldHandle && !paletteStale)
            return;

        this.paletteBiomeRevision = biomeRevision;
        this.paletteWorldHandle = shownWorldHandle;
        this.paletteStale = false;
        biomeManager.collectPaintedBiomes(paintedNames, paintedColors);
        worldBiomeBranch.collectWorldBiomes(shownWorldHandle, worldBiomeNames);
        palette.clear();

        for (int i = 0; i < paintedNames.size(); i++)
            if (worldBiomeNames.contains(paintedNames.get(i)))
                palette.add(new WorldBiomeEntryStruct(
                    paintedNames.get(i),
                    biomeManager.getDisplayName(biomeManager.getBiomeHandleFromBiomeName(paintedNames.get(i))),
                    paintedColors.getInt(i)));

        palette.sort((a, b) -> String.CASE_INSENSITIVE_ORDER.compare(a.getDisplayName(), b.getDisplayName()));

        if (findEntry(selectedBiomeName) == null)
            this.selectedBiomeName = palette.isEmpty() ? null : palette.get(0).getBiomeName();

        notifyPaletteChanged();
    }

    private WorldBiomeEntryStruct findEntry(String biomeName) {

        for (int i = 0; i < palette.size(); i++)
            if (palette.get(i).getBiomeName().equals(biomeName))
                return palette.get(i);

        return null;
    }

    private WorldBiomeEntryStruct findEntryForColor(int mapColor) {

        for (int i = 0; i < palette.size(); i++)
            if (palette.get(i).getMapColor() == mapColor)
                return palette.get(i);

        return null;
    }

    void invalidatePalette() {
        this.paletteStale = true;
    }

    public void showChosenBiome() {
        if (selectedBiomeName != null)
            worldBiomeBranch.showInHierarchy(selectedBiomeName);
    }

    public void selectBiome(String biomeName) {
        if (applyBiomeSelection(biomeName))
            worldBiomeBranch.selectInHierarchy(biomeName);
    }

    boolean applyBiomeSelection(String biomeName) {

        if (findEntry(biomeName) == null)
            return false;

        show(WorldEditorMode.PAINT);

        if (!biomeName.equals(selectedBiomeName)) {
            this.selectedBiomeName = biomeName;
            notifyPaletteChanged();
        }

        return true;
    }

    public void selectBiomeAt(WorldHandle biomeWorldHandle, double worldX, double worldZ) {
        worldBiomeBranch.selectBiomeAt(biomeWorldHandle, worldX, worldZ);
    }

    // Play \\

    public void adoptPlayedPlanet() {
        worldPlanetBranch.adoptPlayed();
    }

    public GridInstance findPlayingGrid() {
        return worldPlanetBranch.findPlayingGrid();
    }

    public void selectPlanet(WorldHandle planetWorldHandle) {
        worldPlanetBranch.select(planetWorldHandle);
    }

    // Modes \\

    public void showPlacements() {
        show(WorldEditorMode.SETTLEMENTS);
    }

    public void showCameras() {
        show(WorldEditorMode.CAMERAS);
    }

    private void show(WorldEditorMode mode) {

        if (mode == activeMode)
            return;

        if (hasWorld())
            endStroke(WorldEditorLayer.BIOMES);

        worldSelectionBranch.clear();

        this.activeMode = mode;
        notifyChanged();
    }

    // Tools \\

    public ToolCanvas getToolCanvas(WorldEditorLayer layer) {
        return isPainting(layer) ? layer.getToolCanvas() : activeMode.getToolCanvas();
    }

    public boolean isPainting(WorldEditorLayer layer) {
        return !layer.isPlacing() || !activeMode.isPlacing();
    }

    public void beginStroke(WorldEditorLayer layer, int pixelX, int pixelY, boolean inverted) {

        ImageDocumentInstance imageDocumentInstance = getImage(layer);
        EditorTool tool = getTool(layer);

        switch (tool) {

            case FILL -> {
                if (hasPaintColor(tool))
                    imageManager.fill(
                            imageDocumentInstance, pixelX, pixelY,
                            resolvePaintColor(imageDocumentInstance, tool, pixelX, pixelY));
            }

            case PICK -> pickBiome(imageDocumentInstance, pixelX, pixelY);

            default -> beginBrush(
                    layer, imageDocumentInstance, pixelX, pixelY, resolveStroke(layer, tool, inverted), tool);
        }
    }

    public void continueStroke(WorldEditorLayer layer, int pixelX, int pixelY) {
        if (getTool(layer).isStroke())
            imageManager.continueStroke(getImage(layer), pixelX, pixelY, imageBrushStruct);
    }

    public void endStroke(WorldEditorLayer layer) {
        imageManager.endStroke(getImage(layer));
    }

    private ImageStroke resolveStroke(WorldEditorLayer layer, EditorTool tool, boolean inverted) {
        return (inverted ? layer2Tool2InvertedStroke : layer2Tool2Stroke)[layer.ordinal()][tool.ordinal()];
    }

    private void beginBrush(
            WorldEditorLayer layer,
            ImageDocumentInstance imageDocumentInstance,
            int pixelX,
            int pixelY,
            ImageStroke stroke,
            EditorTool tool) {

        if (stroke == null)
            return;

        if (stroke == ImageStroke.PAINT) {

            if (!hasPaintColor(tool))
                return;

            imageBrushStruct.setColor(resolvePaintColor(imageDocumentInstance, tool, pixelX, pixelY));
        }

        ToolCanvas canvas = getToolCanvas(layer);

        imageBrushStruct.set(
                brushManager.getActiveBrush(),
                stroke,
                getBrushRadius(layer),
                toolManager.getOption(canvas, ToolOption.STRENGTH),
                toolManager.getOption(canvas, ToolOption.TWIST),
                canvas.isBlending());
        imageManager.beginStroke(imageDocumentInstance, pixelX, pixelY, imageBrushStruct);
    }

    private boolean hasPaintColor(EditorTool tool) {

        if (tool == EditorTool.ERASE || tool == EditorTool.FLATTEN || findEntry(selectedBiomeName) != null)
            return true;

        setStatusMessage(WorldEditorSetting.WORLD_EDITOR_STATUS_NO_BIOME);

        return false;
    }

    private int resolvePaintColor(
            ImageDocumentInstance imageDocumentInstance,
            EditorTool tool,
            int pixelX,
            int pixelY) {
        return switch (tool) {
            case ERASE -> WorldElevationUtility.toLayerColor(WorldSetting.WORLD_HEIGHT_LAYER_NEUTRAL_LEVEL);
            case FLATTEN -> imageManager.pickColor(imageDocumentInstance, pixelX, pixelY);
            default -> toImageColor(findEntry(selectedBiomeName).getMapColor());
        };
    }

    private void pickBiome(ImageDocumentInstance imageDocumentInstance, int pixelX, int pixelY) {

        WorldBiomeEntryStruct worldBiomeEntryStruct =
                findEntryForColor(toMapColor(imageManager.pickColor(imageDocumentInstance, pixelX, pixelY)));

        if (worldBiomeEntryStruct == null) {
            setStatusMessage(WorldEditorSetting.WORLD_EDITOR_MESSAGE_UNKNOWN_COLOR);
            return;
        }

        selectBiome(worldBiomeEntryStruct.getBiomeName());
        setStatusMessage(WorldEditorSetting.WORLD_EDITOR_MESSAGE_PICKED + worldBiomeEntryStruct.getDisplayName());
    }

    public int toImageColor(int mapColor) {
        return (mapColor << Byte.SIZE) | EngineSetting.PACKED_COLOR_CHANNEL_MASK;
    }

    private int toMapColor(int imageColor) {
        return imageColor >>> Byte.SIZE;
    }

    // Placement \\

    public void applyPlacement(double imageX, double imageY) {

        WorldHandle worldHandle = getWorldHandle();

        switch (getTool(WorldEditorLayer.BIOMES)) {
            case PLACE -> worldPlacementBranch.place(worldHandle, imageX, imageY);
            case ERASE -> worldPlacementBranch.clear(worldHandle, imageX, imageY);
            default -> {
            }
        }
    }

    public void placeDesign(double imageX, double imageY) {
        worldPlacementBranch.place(getWorldHandle(), imageX, imageY);
    }

    WorldPlacementStruct createDesign(long worldX, long worldZ) {
        return activeMode == WorldEditorMode.CAMERAS
                ? cameraPlannerManager.createNewPlacement(worldX, worldZ)
                : settlementPlannerManager.createPlacement(worldX, worldZ);
    }

    void editPlacement(WorldPlacementStruct worldPlacementStruct) {
        if (worldPlacementStruct.getKind() == WorldPlacementKind.CAMERA)
            cameraPlannerManager.editPlacement(worldPlacementStruct);
        else
            settlementPlannerManager.editPlacement(worldPlacementStruct);
    }

    public void detachPlacement() {
        if (activeMode == WorldEditorMode.CAMERAS)
            cameraPlannerManager.detach();
        else
            settlementPlannerManager.detach();
    }

    public boolean isPlacementEdited(WorldPlacementStruct worldPlacementStruct) {
        return settlementPlannerManager.isEdited(worldPlacementStruct)
                || cameraPlannerManager.isEdited(worldPlacementStruct);
    }

    public String replacePlacement(
            WorldPlacementStruct previousWorldPlacementStruct,
            WorldPlacementStruct replacementWorldPlacementStruct) {
        return worldPlacementBranch.replace(
                getWorldHandle(), previousWorldPlacementStruct, replacementWorldPlacementStruct);
    }

    public String removePlacement(WorldPlacementStruct worldPlacementStruct) {
        return worldPlacementBranch.remove(getWorldHandle(), worldPlacementStruct);
    }

    public void collectPlacementsInPixel(
            WorldEditorMode mode,
            int pixelX,
            int pixelY,
            ObjectArrayList<WorldPlacementStruct> output) {
        worldPlacementBranch.collectInPixel(getWorldHandle(), mode, pixelX, pixelY, output);
    }

    public long toBlockX(double imageX, double imageY) {
        return worldPlacementBranch.toBlockX(getWorldHandle(), imageX, imageY);
    }

    public long toBlockZ(double imageX, double imageY) {
        return worldPlacementBranch.toBlockZ(getWorldHandle(), imageX, imageY);
    }

    public int toPixelX(WorldPlacementStruct worldPlacementStruct) {
        return worldPlacementBranch.toPixelX(getWorldHandle(), worldPlacementStruct);
    }

    public int toPixelY(WorldPlacementStruct worldPlacementStruct) {
        return worldPlacementBranch.toPixelY(getWorldHandle(), worldPlacementStruct);
    }

    public WorldPlacementStruct[] getPlacements() {
        return worldManager.getPlacements(getWorldHandle());
    }

    // Selection \\

    public WorldPlacementStruct findPlacementNear(double imageX, double imageY, double reachPixels) {
        return worldSelectionBranch.findNear(getWorldHandle(), imageX, imageY, reachPixels);
    }

    public void clickSelection(WorldPlacementStruct worldPlacementStruct, boolean add, boolean subtract) {
        worldSelectionBranch.click(worldPlacementStruct, add, subtract);
    }

    public void boxSelection(ObjectArrayList<WorldPlacementStruct> boxed, boolean add, boolean subtract) {
        worldSelectionBranch.box(boxed, add, subtract);
    }

    public void moveSelection(double deltaImageX, double deltaImageY) {
        worldSelectionBranch.move(getWorldHandle(), deltaImageX, deltaImageY);
    }

    public void runPlacementAction(String actionKey, WindowInstance windowInstance) {
        if (activeMode == WorldEditorMode.CAMERAS)
            cameraPlannerManager.runAction(actionKey, windowInstance);
        else
            settlementPlannerManager.runAction(actionKey, windowInstance);
    }

    public PropertyRowSource getPlacementRows() {
        return activeMode == WorldEditorMode.CAMERAS
                ? cameraPlannerManager.getRows()
                : settlementPlannerManager.getRows();
    }

    public void deleteSelection() {

        if (!activeMode.isPlacing())
            return;

        if (worldSelectionBranch.hasSelection())
            worldSelectionBranch.delete(getWorldHandle());
        else if (activeMode == WorldEditorMode.CAMERAS)
            cameraPlannerManager.removeEditedPlacement();
        else
            settlementPlannerManager.removeEditedPlacement();
    }

    public boolean isPlacementSelected(WorldPlacementStruct worldPlacementStruct) {
        return worldSelectionBranch.isSelected(worldPlacementStruct);
    }

    // History \\

    public void undo(WorldEditorLayer layer) {

        if (!isMapOpen())
            return;

        boolean undone = layer.isCube()
                ? worldCubeBranch.undo(getWorldHandle())
                : activeMode.isPlacing()
                        ? worldPlacementHistoryBranch.undo(getWorldHandle())
                        : imageManager.undo(getImage(layer));

        if (!undone)
            setStatusMessage(WorldEditorSetting.WORLD_EDITOR_MESSAGE_NOTHING_TO_UNDO);
    }

    public void redo(WorldEditorLayer layer) {

        if (!isMapOpen())
            return;

        boolean redone = layer.isCube()
                ? worldCubeBranch.redo(getWorldHandle())
                : activeMode.isPlacing()
                        ? worldPlacementHistoryBranch.redo(getWorldHandle())
                        : imageManager.redo(getImage(layer));

        if (!redone)
            setStatusMessage(WorldEditorSetting.WORLD_EDITOR_MESSAGE_NOTHING_TO_REDO);
    }

    // Cube \\

    public void selectCube() {
        worldCubeBranch.select(getWorldHandle());
    }

    public void beginCubeTurn(Vector3Double direction) {
        worldCubeBranch.beginTurn(getWorldHandle(), direction);
    }

    public void dragCubeTurn(Vector3Double direction) {
        worldCubeBranch.dragTurn(direction);
    }

    public void endCubeTurn() {
        worldCubeBranch.endTurn(getWorldHandle());
    }

    public Matrix3Double getShownFromCube() {
        return worldCubeBranch.getShownFromCube(getWorldHandle());
    }

    // Disk \\

    public void saveWorldImage() {

        if (!isMapOpen())
            return;

        ImageDocumentInstance imageDocumentInstance = getWorldImage();
        ImageDocumentInstance heightImageDocumentInstance = getHeightImage();

        if (!saveImage(getWorldHandle(), imageDocumentInstance)) {
            setStatusMessage(
                    WorldEditorSetting.WORLD_EDITOR_MESSAGE_SAVE_FAILED + imageDocumentInstance.getImageName());
            return;
        }

        if (!saveImage(getWorldHandle(), heightImageDocumentInstance)) {
            setStatusMessage(
                    WorldEditorSetting.WORLD_EDITOR_MESSAGE_SAVE_FAILED + heightImageDocumentInstance.getImageName());
            return;
        }

        setStatusMessage(worldPlacementBranch.save(getWorldHandle())
                ? WorldEditorSetting.WORLD_EDITOR_MESSAGE_SAVED + imageDocumentInstance.getImageName()
                : worldPlacementBranch.getSaveRefusal());
    }

    public void reloadWorldImage() {

        if (!isMapOpen())
            return;

        ImageDocumentInstance imageDocumentInstance = getWorldImage();
        ImageDocumentInstance heightImageDocumentInstance = getHeightImage();

        if (!imageManager.reloadImage(imageDocumentInstance)) {
            setStatusMessage(
                    WorldEditorSetting.WORLD_EDITOR_MESSAGE_RELOAD_FAILED + imageDocumentInstance.getImageName());
            return;
        }

        if (heightImageDocumentInstance.getFiles()[0].exists()
                && !imageManager.reloadImage(heightImageDocumentInstance)) {
            setStatusMessage(
                    WorldEditorSetting.WORLD_EDITOR_MESSAGE_RELOAD_FAILED + heightImageDocumentInstance.getImageName());
            return;
        }

        setStatusMessage(
                worldPlacementBranch.reload(getWorldHandle())
                        ? WorldEditorSetting.WORLD_EDITOR_MESSAGE_RELOADED + imageDocumentInstance.getImageName()
                        : WorldEditorSetting.WORLD_EDITOR_MESSAGE_PLACEMENTS_RELOAD_FAILED
                                + imageDocumentInstance.getImageName());
    }

    // Status \\

    void notifyChanged() {
        revision++;
    }

    private void notifyPaletteChanged() {

        paletteRevision++;
        notifyChanged();
    }

    void setStatusMessage(String statusMessage) {

        this.statusMessage = statusMessage;
        editorMessageManager.report(statusMessage);
        notifyChanged();
    }

    public String getStatusText(WorldEditorLayer layer, boolean hovering, int pixelX, int pixelY) {

        if (!hasWorld())
            return statusMessage != null ? statusMessage : WorldEditorSetting.WORLD_EDITOR_STATUS_NO_PLANET;

        ImageDocumentInstance imageDocumentInstance = getWorldImage();

        statusStringBuilder.setLength(0);
        statusStringBuilder.append(imageDocumentInstance.getImageName());

        if (imageDocumentInstance.isDirty() || getHeightImage().isDirty())
            statusStringBuilder.append(WorldEditorSetting.WORLD_EDITOR_DIRTY_MARKER);

        statusStringBuilder.append(WorldEditorSetting.WORLD_EDITOR_STATUS_SEPARATOR)
                .append(layer.isPlacing() ? activeMode.getLabel() : layer.getLabel());

        if (isPainting(layer))
            appendPaintStatus(statusStringBuilder, layer);
        else
            appendPlacementStatus(statusStringBuilder);

        if (statusMessage != null)
            statusStringBuilder.append(WorldEditorSetting.WORLD_EDITOR_STATUS_SEPARATOR).append(statusMessage);

        if (!isMapOpen())
            statusStringBuilder.append(WorldEditorSetting.WORLD_EDITOR_STATUS_SEPARATOR)
                    .append(WorldEditorSetting.WORLD_EDITOR_STATUS_OPENING);
        else if (hovering)
            statusStringBuilder.append(
                    WorldEditorSetting.WORLD_EDITOR_STATUS_SEPARATOR).append(describePixel(pixelX, pixelY));

        return statusStringBuilder.toString();
    }

    private void appendPaintStatus(StringBuilder statusStringBuilder, WorldEditorLayer layer) {

        statusStringBuilder.append(WorldEditorSetting.WORLD_EDITOR_STATUS_SEPARATOR).append(getTool(layer).getLabel())
                .append(WorldEditorSetting.WORLD_EDITOR_STATUS_SEPARATOR)
                .append(brushManager.getActiveBrush().getDisplayName())
                .append(WorldEditorSetting.WORLD_EDITOR_STATUS_SEPARATOR)
                .append(WorldEditorSetting.TOOL_STATUS_SIZE).append(getBrushRadius(layer));

        if (layer.isPlacing())
            statusStringBuilder.append(WorldEditorSetting.WORLD_EDITOR_STATUS_SEPARATOR).append(describeSelection());
    }

    private String describeSelection() {

        WorldBiomeEntryStruct worldBiomeEntryStruct = findEntry(selectedBiomeName);

        return worldBiomeEntryStruct != null
                ? worldBiomeEntryStruct.getDisplayName()
                : WorldEditorSetting.WORLD_EDITOR_STATUS_NO_BIOME;
    }

    private void appendPlacementStatus(StringBuilder statusStringBuilder) {
        statusStringBuilder.append(WorldEditorSetting.WORLD_EDITOR_STATUS_SEPARATOR)
                .append(getTool(WorldEditorLayer.BIOMES).getLabel())
                .append(WorldEditorSetting.WORLD_EDITOR_STATUS_SEPARATOR)
                .append(
                        activeMode == WorldEditorMode.CAMERAS
                                ? cameraPlannerManager.describeDesign()
                                : settlementPlannerManager.describeDesign());
    }

    private String describePixel(int pixelX, int pixelY) {

        WorldBiomeEntryStruct worldBiomeEntryStruct = findEntryForColor(
                toMapColor(imageManager.pickColor(getWorldImage(), pixelX, pixelY)));

        int level = WorldElevationUtility.toLevel(imageManager.pickColor(getHeightImage(), pixelX, pixelY));

        return WorldEditorSetting.WORLD_EDITOR_STATUS_X + pixelX + WorldEditorSetting.WORLD_EDITOR_STATUS_Y + pixelY
                + WorldEditorSetting.WORLD_EDITOR_STATUS_SEPARATOR
                + (
                        worldBiomeEntryStruct != null
                                ? worldBiomeEntryStruct.getDisplayName()
                                : WorldEditorSetting.WORLD_EDITOR_STATUS_UNPAINTED)
                + WorldEditorSetting.WORLD_EDITOR_STATUS_SEPARATOR + worldHeightBranch.describeLevel(level);
    }

    // Accessible \\

    public WorldHandle getWorldHandle() {
        return worldPlanetBranch.getWorldHandle();
    }

    public WorldHandle getOpenWorldHandle() {
        return worldPlanetBranch.getOpenWorldHandle();
    }

    public boolean hasWorld() {
        return getWorldHandle() != null;
    }

    public boolean isMapOpen() {
        return getOpenWorldHandle() != null;
    }

    WorldMapPageBranch getMapPages() {
        return worldMapPageBranch;
    }

    public ObjectArrayList<WorldBiomeEntryStruct> getPalette() {
        return palette;
    }

    public String getSelectedBiomeName() {
        return selectedBiomeName;
    }

    public String getBiomeDisplayName(String biomeName) {

        WorldBiomeEntryStruct worldBiomeEntryStruct = findEntry(biomeName);

        return worldBiomeEntryStruct != null
                ? worldBiomeEntryStruct.getDisplayName()
                : WorldEditorSetting.WORLD_EDITOR_STATUS_NO_BIOME;
    }

    public WorldEditorMode getMode() {
        return activeMode;
    }

    public EditorTool getTool(WorldEditorLayer layer) {
        return toolManager.getTool(getToolCanvas(layer));
    }

    public int getBrushRadius(WorldEditorLayer layer) {
        return Math.round(toolManager.getOption(getToolCanvas(layer), ToolOption.SIZE));
    }

    public int getRevision() {
        return revision;
    }

    public int getPaletteRevision() {
        return paletteRevision;
    }
}
