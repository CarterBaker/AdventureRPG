package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import java.io.File;

import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.imagepipeline.imagebrush.ImageBrushStruct;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.imagepipeline.util.ImageStroke;
import application.bootstrap.mappipeline.mapmanager.MapManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.rivermanager.RiverManager;
import application.bootstrap.worldpipeline.util.WorldElevationUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import editor.bootstrap.cameraplannerpipeline.cameraplannermanager.CameraPlannerManager;
import editor.bootstrap.settlementplannerpipeline.settlementplannermanager.SettlementPlannerManager;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.toolpipeline.util.ToolOption;
import editor.bootstrap.worldeditorpipeline.util.WorldEditorLayer;
import editor.bootstrap.worldeditorpipeline.util.WorldEditorMode;
import editor.bootstrap.worldeditorpipeline.worldbiome.WorldBiomeEntryStruct;
import editor.runtime.EditorSetting;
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
     * Owns the world editor's shared state: the active world's two layers,
     * its biome image and its height layer, each opened through ImageManager
     * on the world's own pixels so generation reads every stroke at once, the
     * palette of biomes the image can paint, the selected biome, the World
     * Editor's mode, Paint, Settlements or Cameras, and the status line. The
     * World Editor works on the layer picked in the Layers tab, and every
     * call that paints names the
     * layer it paints. The mode follows what is being worked on: selecting a
     * biome paints, selecting a settlement or construct in the Hierarchy or
     * the Settlement Planner places those, and working in the Camera Planner
     * places cameras. Each layer's windows work on one tool canvas, its tool
     * and options kept by ToolManager for the layer or, on the biomes, for the
     * mode placing, and every stroke is made with BrushManager's brush in use
     * and the tool's own strength and twist, dithered on the biome image,
     * whose colors name biomes, and blended on the height layer, which is
     * raised, lowered, smoothed, flattened, swirled, roughened and erased and
     * never painted from a palette. Height levels are described through WorldHeightBranch, and the
     * placements the Select tool holds through WorldSelectionBranch.
     * Each edited region of either layer is handed to MapManager, which
     * regenerates only the map tiles it reaches, and to WorldStreamManager,
     * which restreams only the preview and Dev terrain it reaches once the
     * edits settle; the palette follows every live biome rebuild. History
     * undoes each layer on its own, while saving and reloading take both
     * layers together. Biome edits from the Info Panel reach the engine,
     * and biome selection stays in step with the hierarchy, through
     * WorldBiomeBranch, and tree species edits reach it through
     * WorldTreeBranch. Settlements, constructs and cameras hand-picked onto
     * the world are kept through WorldPlacementBranch and saved and reloaded
     * with the images; what is placed, by a tool or dropped from a planner,
     * is the design of the planner the mode places for, and each placement
     * picked is edited by the planner that designs its kind.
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
    private WorldSelectionBranch worldSelectionBranch;
    private WorldCubeBranch worldCubeBranch;

    // World
    private WorldHandle worldHandle;
    private ImageDocumentInstance worldImage;
    private ImageDocumentInstance heightImage;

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
    private ImageBrushStruct brush;

    // Tools — what each tool strokes onto each layer, by the layer's and the tool's ordinals, and what it strokes
    // inverted (Ctrl held); null for a tool that does not stroke there
    private ImageStroke[][] layer2Tool2Stroke;
    private ImageStroke[][] layer2Tool2InvertedStroke;

    // Status
    private String statusMessage;
    private int revision;

    // Base \\

    @Override
    protected void create() {

        // Internal
        this.worldBiomeBranch = create(WorldBiomeBranch.class);
        this.worldHeightBranch = create(WorldHeightBranch.class);
        create(WorldTreeBranch.class);
        this.worldPlacementBranch = create(WorldPlacementBranch.class);
        this.worldSelectionBranch = create(WorldSelectionBranch.class);
        this.worldCubeBranch = create(WorldCubeBranch.class);

        // Palette
        this.palette = new ObjectArrayList<>();
        this.paintedNames = new ObjectArrayList<>();
        this.paintedColors = new IntArrayList();
        this.worldBiomeNames = new ObjectOpenHashSet<>();
        this.paletteBiomeRevision = EngineSetting.INDEX_NOT_FOUND;

        // Brush
        this.activeMode = WorldEditorMode.PAINT;
        this.brush = new ImageBrushStruct();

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
    }

    // What a tool strokes onto a layer, and inverted: the height layer's Brush raises the ground and lowers it
    // inverted, the biome layer's paints the biome chosen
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
    }

    // Update \\

    @Override
    protected void update() {
        syncPalette();

        if (worldHandle != null)
            worldSelectionBranch.sync(worldHandle);
    }

    // World \\

    public ImageDocumentInstance getWorldImage() {

        syncWorld();
        return worldImage;
    }

    public ImageDocumentInstance getHeightImage() {

        syncWorld();
        return heightImage;
    }

    // The image a layer paints
    public ImageDocumentInstance getImage(WorldEditorLayer layer) {
        return layer == WorldEditorLayer.HEIGHTS ? getHeightImage() : getWorldImage();
    }

    private void syncWorld() {

        WorldHandle activeWorld = worldManager.getActiveWorld();

        if (activeWorld == worldHandle)
            return;

        this.worldHandle = activeWorld;
        this.worldImage = openLayerImage(
                activeWorld,
                activeWorld.getWorldName(),
                activeWorld.getWorldFile(),
                activeWorld.getWorld());
        this.heightImage = openLayerImage(
                activeWorld,
                activeWorld.getWorldName() + WorldSetting.WORLD_HEIGHT_LAYER_SUFFIX,
                activeWorld.getHeightFile(),
                activeWorld.getHeightLayer());
        notifyChanged();
    }

    // A layer opened on the world's own pixels, every region edited on it restreamed; a globe's layers are cube map
    // faces side by side, each as tall as the image, so every edit runs across their seams
    private ImageDocumentInstance openLayerImage(
            WorldHandle layerWorldHandle,
            String imageName,
            File file,
            Pixmap pixmap) {

        if (!imageManager.hasImage(imageName))
            imageManager.addEditListener(imageName, region -> restreamPixels(
                    layerWorldHandle, region.getMinX(), region.getMinY(), region.getMaxX(), region.getMaxY()));

        ImageDocumentInstance document = imageManager.openImage(imageName, file, pixmap, true);

        if (layerWorldHandle.isGlobe())
            document.setCubeFaces(pixmap.getHeight());

        return document;
    }

    // Every pixel of one map color on a world's image painted in another, one step of the image's history, and saved
    void replaceMapColor(String worldName, int mapColor, int replacementMapColor) {

        if (!worldManager.hasWorld(worldName))
            return;

        WorldHandle replacedWorld = worldManager.getWorldHandleFromWorldName(worldName);
        ImageDocumentInstance image = openLayerImage(
                replacedWorld,
                replacedWorld.getWorldName(),
                replacedWorld.getWorldFile(),
                replacedWorld.getWorld());
        int imageColor = toImageColor(mapColor);
        int replacementColor = toImageColor(replacementMapColor);

        imageManager.beginPaint(image);

        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++)
                if (imageManager.pickColor(image, x, y) == imageColor)
                    imageManager.paintPixel(image, x, y, replacementColor);

        imageManager.flushPaint(image);
        imageManager.endStroke(image);
        setStatusMessage(imageManager.saveImage(image)
                ? EditorSetting.WORLD_EDITOR_MESSAGE_SAVED + image.getImageName()
                : EditorSetting.WORLD_EDITOR_MESSAGE_SAVE_FAILED + image.getImageName());
    }

    // Every map tile and preview chunk a change to these world pixels can reach, regenerated, and the world drained
    // again so its rivers follow the edit wherever they run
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

    // Every map tile and preview chunk of a world regenerated, as after a change that can reach anywhere in it
    public void restreamWorld(WorldHandle editedWorldHandle) {

        Pixmap world = editedWorldHandle.getWorld();

        restreamPixels(editedWorldHandle, 0, 0, world.getWidth() - 1, world.getHeight() - 1);
    }

    // Palette \\

    private void syncPalette() {

        int biomeRevision = biomeManager.getRevision();
        WorldHandle activeWorld = worldManager.getActiveWorld();

        if (biomeRevision == paletteBiomeRevision && activeWorld == paletteWorldHandle && !paletteStale)
            return;

        this.paletteBiomeRevision = biomeRevision;
        this.paletteWorldHandle = activeWorld;
        this.paletteStale = false;
        biomeManager.collectPaintedBiomes(paintedNames, paintedColors);
        worldBiomeBranch.collectWorldBiomes(activeWorld, worldBiomeNames);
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

    // The palette taken again on the next update, as after the world's own list of biomes changed
    void invalidatePalette() {
        this.paletteStale = true;
    }

    // The biome chosen shown in the Properties tab below the palette, as when the palette is first shown
    public void showChosenBiome() {
        if (selectedBiomeName != null)
            worldBiomeBranch.showInHierarchy(selectedBiomeName);
    }

    public void selectBiome(String biomeName) {

        if (applyBiomeSelection(biomeName))
            worldBiomeBranch.selectInHierarchy(biomeName);
    }

    // Selects a painted biome as the brush without touching the hierarchy, which may be what chose it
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

    // Modes \\

    // Placing settlements and constructs, as selecting one in the Hierarchy or the Settlement Planner asks for
    public void showPlacements() {
        show(WorldEditorMode.SETTLEMENTS);
    }

    // Placing cameras, as working in the Camera Planner asks for
    public void showCameras() {
        show(WorldEditorMode.CAMERAS);
    }

    // The single call site of every mode change, ending the biome stroke under way first; a selection belongs to
    // the mode it was made in
    private void show(WorldEditorMode mode) {

        if (mode == activeMode)
            return;

        endStroke(WorldEditorLayer.BIOMES);
        worldSelectionBranch.clear();

        this.activeMode = mode;
        notifyChanged();
    }

    // Tools \\

    // What a layer's windows work on: the layer itself, or on the biomes the placements the mode places
    public ToolCanvas getToolCanvas(WorldEditorLayer layer) {
        return isPainting(layer) ? layer.getToolCanvas() : activeMode.getToolCanvas();
    }

    // True while a layer's windows paint it rather than place what the mode places
    public boolean isPainting(WorldEditorLayer layer) {
        return !layer.isPlacing() || !activeMode.isPlacing();
    }

    // A stroke begun on the layer; inverted, the height layer's Brush lowers the ground instead
    public void beginStroke(WorldEditorLayer layer, int pixelX, int pixelY, boolean inverted) {

        ImageDocumentInstance image = getImage(layer);
        EditorTool tool = getTool(layer);

        switch (tool) {

            case FILL -> {
                if (hasPaintColor(tool))
                    imageManager.fill(image, pixelX, pixelY, resolvePaintColor(image, tool, pixelX, pixelY));
            }

            case PICK -> pickBiome(image, pixelX, pixelY);

            default -> beginBrush(layer, image, pixelX, pixelY, resolveStroke(layer, tool, inverted), tool);
        }
    }

    public void continueStroke(WorldEditorLayer layer, int pixelX, int pixelY) {
        if (getTool(layer).isStroke())
            imageManager.continueStroke(getImage(layer), pixelX, pixelY, brush);
    }

    public void endStroke(WorldEditorLayer layer) {
        imageManager.endStroke(getImage(layer));
    }

    private ImageStroke resolveStroke(WorldEditorLayer layer, EditorTool tool, boolean inverted) {
        return (inverted ? layer2Tool2InvertedStroke : layer2Tool2Stroke)[layer.ordinal()][tool.ordinal()];
    }

    // A stroke of the tool's own kind begun with the brush in use and the tool's options; only painting takes a color
    private void beginBrush(
            WorldEditorLayer layer,
            ImageDocumentInstance image,
            int pixelX,
            int pixelY,
            ImageStroke stroke,
            EditorTool tool) {

        if (stroke == null)
            return;

        if (stroke == ImageStroke.PAINT) {

            if (!hasPaintColor(tool))
                return;

            brush.setColor(resolvePaintColor(image, tool, pixelX, pixelY));
        }

        ToolCanvas canvas = getToolCanvas(layer);

        brush.set(
                brushManager.getActiveBrush(),
                stroke,
                getBrushRadius(layer),
                toolManager.getOption(canvas, ToolOption.STRENGTH),
                toolManager.getOption(canvas, ToolOption.TWIST),
                canvas.isBlending());
        imageManager.beginStroke(image, pixelX, pixelY, brush);
    }

    // True when the tool has a value to lay down: only the biome brush and fill need a biome selected
    private boolean hasPaintColor(EditorTool tool) {

        if (tool == EditorTool.ERASE || tool == EditorTool.FLATTEN || findEntry(selectedBiomeName) != null)
            return true;

        setStatusMessage(EditorSetting.WORLD_EDITOR_STATUS_NO_BIOME);
        return false;
    }

    // Erase lays the neutral level down, Flatten the value where the stroke begins, and the brush and fill the
    // selected biome
    private int resolvePaintColor(ImageDocumentInstance image, EditorTool tool, int pixelX, int pixelY) {
        return switch (tool) {
            case ERASE -> WorldElevationUtility.toLayerColor(WorldSetting.WORLD_HEIGHT_LAYER_NEUTRAL_LEVEL);
            case FLATTEN -> imageManager.pickColor(image, pixelX, pixelY);
            default -> toImageColor(findEntry(selectedBiomeName).getMapColor());
        };
    }

    private void pickBiome(ImageDocumentInstance image, int pixelX, int pixelY) {

        WorldBiomeEntryStruct entry = findEntryForColor(toMapColor(imageManager.pickColor(image, pixelX, pixelY)));

        if (entry == null) {
            setStatusMessage(EditorSetting.WORLD_EDITOR_MESSAGE_UNKNOWN_COLOR);
            return;
        }

        selectBiome(entry.getBiomeName());
        setStatusMessage(EditorSetting.WORLD_EDITOR_MESSAGE_PICKED + entry.getDisplayName());
    }

    // World image pixels are RGBA8888 and always opaque; map colors are 0xRRGGBB
    public int toImageColor(int mapColor) {
        return (mapColor << Byte.SIZE) | EngineSetting.PACKED_COLOR_CHANNEL_MASK;
    }

    private int toMapColor(int imageColor) {
        return imageColor >>> Byte.SIZE;
    }

    // Placement \\

    // A placing tool's click at an image position, in image pixels with fractions kept
    public void applyPlacement(double imageX, double imageY) {

        WorldHandle world = getWorldHandle();

        switch (getTool(WorldEditorLayer.BIOMES)) {
            case PLACE -> worldPlacementBranch.place(world, imageX, imageY);
            case ERASE -> worldPlacementBranch.clear(world, imageX, imageY);
            default -> {
            }
        }
    }

    // The placing mode's design stood at an image position, as the Place tool or a drop from a planner does
    public void placeDesign(double imageX, double imageY) {
        worldPlacementBranch.place(getWorldHandle(), imageX, imageY);
    }

    // The design of the planner the mode places for, standing at a block column, null when nothing is chosen
    WorldPlacementStruct createDesign(long worldX, long worldZ) {
        return activeMode == WorldEditorMode.CAMERAS
                ? cameraPlannerManager.createNewPlacement(worldX, worldZ)
                : settlementPlannerManager.createPlacement(worldX, worldZ);
    }

    // A placement handed to the planner that designs its kind, edited there from then on
    void editPlacement(WorldPlacementStruct placement) {
        if (placement.getKind() == WorldPlacementKind.CAMERA)
            cameraPlannerManager.editPlacement(placement);
        else
            settlementPlannerManager.editPlacement(placement);
    }

    // The placement edited by the planner the mode places for let go
    void detachPlacement() {
        if (activeMode == WorldEditorMode.CAMERAS)
            cameraPlannerManager.detach();
        else
            settlementPlannerManager.detach();
    }

    // True for the placement either planner edits
    public boolean isPlacementEdited(WorldPlacementStruct placement) {
        return settlementPlannerManager.isEdited(placement) || cameraPlannerManager.isEdited(placement);
    }

    // A planner's live change to the placement it edits, returning why it was refused or null
    public String replacePlacement(WorldPlacementStruct previous, WorldPlacementStruct replacement) {
        return worldPlacementBranch.replace(getWorldHandle(), previous, replacement);
    }

    // One exact placement taken away, returning why it was not or null once it is gone
    public String removePlacement(WorldPlacementStruct placement) {
        return worldPlacementBranch.remove(getWorldHandle(), placement);
    }

    // Every hand placement a mode holds standing in one world image pixel, in the order they were placed
    public void collectPlacementsInPixel(
            WorldEditorMode mode,
            int pixelX,
            int pixelY,
            ObjectArrayList<WorldPlacementStruct> output) {
        worldPlacementBranch.collectInPixel(getWorldHandle(), mode, pixelX, pixelY, output);
    }

    // The block column under an image position, in image pixels with fractions kept
    public long toBlockX(double imageX, double imageY) {
        return worldPlacementBranch.toBlockX(getWorldHandle(), imageX, imageY);
    }

    public long toBlockZ(double imageX, double imageY) {
        return worldPlacementBranch.toBlockZ(getWorldHandle(), imageX, imageY);
    }

    // The world image pixel a placement stands in
    public int toPixelX(WorldPlacementStruct placement) {
        return worldPlacementBranch.toPixelX(getWorldHandle(), placement);
    }

    public int toPixelY(WorldPlacementStruct placement) {
        return worldPlacementBranch.toPixelY(getWorldHandle(), placement);
    }

    public WorldPlacementStruct[] getPlacements() {
        return worldManager.getPlacements(getWorldHandle());
    }

    // Selection \\

    // The placement the mode holds nearest an image position within a reach in image pixels, null when none is near
    public WorldPlacementStruct findPlacementNear(double imageX, double imageY, double reachPixels) {
        return worldSelectionBranch.findNear(getWorldHandle(), imageX, imageY, reachPixels);
    }

    public void clickSelection(WorldPlacementStruct placement, boolean add, boolean subtract) {
        worldSelectionBranch.click(placement, add, subtract);
    }

    public void boxSelection(
            double minImageX,
            double minImageY,
            double maxImageX,
            double maxImageY,
            boolean add,
            boolean subtract) {
        worldSelectionBranch.box(getWorldHandle(), minImageX, minImageY, maxImageX, maxImageY, add, subtract);
    }

    public void moveSelection(double deltaImageX, double deltaImageY) {
        worldSelectionBranch.move(getWorldHandle(), deltaImageX, deltaImageY);
    }

    // Everything selected taken away, only while placing
    public void deleteSelection() {
        if (activeMode.isPlacing())
            worldSelectionBranch.delete(getWorldHandle());
    }

    public boolean isPlacementSelected(WorldPlacementStruct placement) {
        return worldSelectionBranch.isSelected(placement);
    }

    // History \\

    // The cube layer steps through its turns, every other layer through its image's strokes
    public void undo(WorldEditorLayer layer) {

        boolean undone = layer.isCube()
                ? worldCubeBranch.undo(getWorldHandle())
                : imageManager.undo(getImage(layer));

        if (!undone)
            setStatusMessage(EditorSetting.WORLD_EDITOR_MESSAGE_NOTHING_TO_UNDO);
    }

    public void redo(WorldEditorLayer layer) {

        boolean redone = layer.isCube()
                ? worldCubeBranch.redo(getWorldHandle())
                : imageManager.redo(getImage(layer));

        if (!redone)
            setStatusMessage(EditorSetting.WORLD_EDITOR_MESSAGE_NOTHING_TO_REDO);
    }

    // Cube \\

    // The world's entry picked, so the cube's turn is the Properties tab's to type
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

    // The cube as the view shows it, turning under a drag while one lasts
    public Matrix3Double getShownFromCube() {
        return worldCubeBranch.getShownFromCube(getWorldHandle());
    }

    public boolean isCubeTurning() {
        return worldCubeBranch.isTurning();
    }

    // Disk \\

    public void saveWorldImage() {

        ImageDocumentInstance image = getWorldImage();
        ImageDocumentInstance height = getHeightImage();

        if (!imageManager.saveImage(image)) {
            setStatusMessage(EditorSetting.WORLD_EDITOR_MESSAGE_SAVE_FAILED + image.getImageName());
            return;
        }

        if (!imageManager.saveImage(height)) {
            setStatusMessage(EditorSetting.WORLD_EDITOR_MESSAGE_SAVE_FAILED + height.getImageName());
            return;
        }

        setStatusMessage(worldPlacementBranch.save(worldHandle)
                ? EditorSetting.WORLD_EDITOR_MESSAGE_SAVED + image.getImageName()
                : worldPlacementBranch.getSaveRefusal());
    }

    // A height layer never saved has no file to reload from, so it keeps what is painted on it
    public void reloadWorldImage() {

        ImageDocumentInstance image = getWorldImage();
        ImageDocumentInstance height = getHeightImage();

        if (!imageManager.reloadImage(image)) {
            setStatusMessage(EditorSetting.WORLD_EDITOR_MESSAGE_RELOAD_FAILED + image.getImageName());
            return;
        }

        if (height.getFile().exists() && !imageManager.reloadImage(height)) {
            setStatusMessage(EditorSetting.WORLD_EDITOR_MESSAGE_RELOAD_FAILED + height.getImageName());
            return;
        }

        setStatusMessage(worldPlacementBranch.reload(worldHandle)
                ? EditorSetting.WORLD_EDITOR_MESSAGE_RELOADED + image.getImageName()
                : EditorSetting.WORLD_EDITOR_MESSAGE_PLACEMENTS_RELOAD_FAILED + image.getImageName());
    }

    // Status \\

    private void notifyChanged() {
        revision++;
    }

    private void notifyPaletteChanged() {
        paletteRevision++;
        notifyChanged();
    }

    void setStatusMessage(String statusMessage) {

        this.statusMessage = statusMessage;
        notifyChanged();
    }

    // The image, what a layer's windows are doing with which tool, brush and size, and on the biomes the biome
    // painted, then the last message and, while the pointer is over the image, the pixel under it
    public String getStatusText(WorldEditorLayer layer, boolean hovering, int pixelX, int pixelY) {

        ImageDocumentInstance image = getWorldImage();
        StringBuilder status = new StringBuilder(image.getImageName());

        if (image.isDirty() || getHeightImage().isDirty())
            status.append(EditorSetting.WORLD_EDITOR_DIRTY_MARKER);

        status.append(EditorSetting.WORLD_EDITOR_STATUS_SEPARATOR)
                .append(layer.isPlacing() ? activeMode.getLabel() : layer.getLabel());

        if (isPainting(layer))
            appendPaintStatus(status, layer);
        else
            appendPlacementStatus(status);

        if (statusMessage != null)
            status.append(EditorSetting.WORLD_EDITOR_STATUS_SEPARATOR).append(statusMessage);

        if (hovering)
            status.append(EditorSetting.WORLD_EDITOR_STATUS_SEPARATOR).append(describePixel(pixelX, pixelY));

        return status.toString();
    }

    private void appendPaintStatus(StringBuilder status, WorldEditorLayer layer) {

        status.append(EditorSetting.WORLD_EDITOR_STATUS_SEPARATOR).append(getTool(layer).getLabel())
                .append(EditorSetting.WORLD_EDITOR_STATUS_SEPARATOR)
                .append(brushManager.getActiveBrush().getDisplayName())
                .append(EditorSetting.WORLD_EDITOR_STATUS_SEPARATOR)
                .append(EditorSetting.TOOL_STATUS_SIZE).append(getBrushRadius(layer));

        if (layer.isPlacing())
            status.append(EditorSetting.WORLD_EDITOR_STATUS_SEPARATOR).append(describeSelection());
    }

    private String describeSelection() {

        WorldBiomeEntryStruct entry = findEntry(selectedBiomeName);

        return entry != null ? entry.getDisplayName() : EditorSetting.WORLD_EDITOR_STATUS_NO_BIOME;
    }

    private void appendPlacementStatus(StringBuilder status) {
        status.append(EditorSetting.WORLD_EDITOR_STATUS_SEPARATOR).append(getTool(WorldEditorLayer.BIOMES).getLabel())
                .append(EditorSetting.WORLD_EDITOR_STATUS_SEPARATOR)
                .append(activeMode == WorldEditorMode.CAMERAS
                        ? cameraPlannerManager.describeDesign()
                        : settlementPlannerManager.describeDesign());
    }

    private String describePixel(int pixelX, int pixelY) {

        WorldBiomeEntryStruct entry = findEntryForColor(
                toMapColor(imageManager.pickColor(getWorldImage(), pixelX, pixelY)));

        int level = WorldElevationUtility.toLevel(imageManager.pickColor(getHeightImage(), pixelX, pixelY));

        return EditorSetting.WORLD_EDITOR_STATUS_X + pixelX
                + EditorSetting.WORLD_EDITOR_STATUS_Y + pixelY
                + EditorSetting.WORLD_EDITOR_STATUS_SEPARATOR
                + (entry != null ? entry.getDisplayName() : EditorSetting.WORLD_EDITOR_STATUS_UNPAINTED)
                + EditorSetting.WORLD_EDITOR_STATUS_SEPARATOR
                + worldHeightBranch.describeLevel(level);
    }

    // Accessible \\

    public WorldHandle getWorldHandle() {

        syncWorld();
        return worldHandle;
    }

    public ObjectArrayList<WorldBiomeEntryStruct> getPalette() {
        return palette;
    }

    public String getSelectedBiomeName() {
        return selectedBiomeName;
    }

    // The 0xRRGGBB color a painted biome is painted in, -1 for a biome the image cannot paint
    public int getBiomeMapColor(String biomeName) {

        WorldBiomeEntryStruct entry = findEntry(biomeName);

        return entry != null ? entry.getMapColor() : EngineSetting.INDEX_NOT_FOUND;
    }

    public String getBiomeDisplayName(String biomeName) {

        WorldBiomeEntryStruct entry = findEntry(biomeName);

        return entry != null ? entry.getDisplayName() : EditorSetting.WORLD_EDITOR_STATUS_NO_BIOME;
    }

    public WorldEditorMode getMode() {
        return activeMode;
    }

    // The tool chosen for what a layer's windows work on
    public EditorTool getTool(WorldEditorLayer layer) {
        return toolManager.getTool(getToolCanvas(layer));
    }

    // The radius a stroke on a layer stamps, in image pixels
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
