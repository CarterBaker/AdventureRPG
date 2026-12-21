package application.bootstrap.shipwrightpipeline.shipdesignmanager;

import java.io.File;

import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.craftingpipeline.util.DraftNameUtility;
import application.bootstrap.imagepipeline.ImageSetting;
import application.bootstrap.imagepipeline.imagelayer.ImageLayerStackInstance;
import application.bootstrap.imagepipeline.imagelayer.ImageLayeredInstance;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipdesign.ShipDesignSessionInstance;
import application.bootstrap.shipwrightpipeline.shipdesign.ShipDesignTool;
import engine.assets.image.Pixmap;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShipDesignManager extends ManagerPackage {

    /*
     * Owns every design a ship may fly on its flag or set on its sails: the game's own, baked as tiles of the designs
     * texture pack, then the player's, kept in their saves and baked there. A design is named by its texture tile,
     * designs/<Name> for the game's own and saved/<Name> for the player's, shown by its name's words, and drawn by its
     * tile, squashed across the cloth and filtered smooth. Every design is held to the one fixed palette,
     * SHIP_DESIGN_PALETTE. The list is gathered in awake(), once every texture is loaded and before the drafting table
     * compiles any ship. A painter's easel paints them, the editor's the game's own and one in the game the player's: a
     * design on an easel is a layered image at the design size, painted, layered, undone and saved through ImageManager
     * as the Image Editor's images are; saving it under a name writes and bakes it and shows it at once wherever it is
     * flown, and saving it under another name moves it there.
     */

    // Internal
    private TextureManager textureManager;
    private ImageManager imageManager;
    private BrushManager brushManager;
    private ShipDesignLibraryBranch shipDesignLibraryBranch;
    private ShipDesignPaintBranch shipDesignPaintBranch;

    // Designs
    private ObjectArrayList<String> designNames;
    private ObjectArrayList<String> displayNames;

    // Status
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Designs
        this.designNames = new ObjectArrayList<>();
        this.displayNames = new ObjectArrayList<>();

        this.shipDesignLibraryBranch = create(ShipDesignLibraryBranch.class);
        this.shipDesignPaintBranch = create(ShipDesignPaintBranch.class);
    }

    @Override
    protected void get() {

        this.textureManager = get(TextureManager.class);
        this.imageManager = get(ImageManager.class);
        this.brushManager = get(BrushManager.class);
    }

    @Override
    protected void awake() {
        collectDesigns();
    }

    // Designs \\

    private void collectDesigns() {

        if (textureManager.hasArray(ShipwrightSetting.SHIP_DESIGN_PACK))
            designNames.addAll(textureManager.getTextureNamesInArray(ShipwrightSetting.SHIP_DESIGN_PACK));

        shipDesignLibraryBranch.loadSavedDesigns(designNames);

        for (int i = 0; i < designNames.size(); i++)
            displayNames.add(toDisplayName(designNames.get(i)));

        revision++;
    }

    private void listDesign(String designName) {

        if (designNames.contains(designName))
            return;

        boolean saved = isSaved(designName);
        int index = 0;

        while (index < designNames.size()) {

            String listed = designNames.get(index);
            boolean listedSaved = isSaved(listed);

            if (listedSaved == saved ? listed.compareTo(designName) > 0 : listedSaved)
                break;

            index++;
        }

        designNames.add(index, designName);
        displayNames.add(index, toDisplayName(designName));
        revision++;
    }

    private void unlistDesign(String designName) {

        int index = designNames.indexOf(designName);

        if (index == EngineSetting.INDEX_NOT_FOUND)
            return;

        designNames.remove(index);
        displayNames.remove(index);
        revision++;
    }

    private static boolean isSaved(String designName) {
        return designName.startsWith(ShipwrightSetting.SHIP_DESIGN_SAVED_PACK
                + ShaderSetting.TEXTURE_TILE_NAME_SEPARATOR);
    }

    private static String toDisplayName(String designName) {
        return DraftNameUtility.toWords(
                designName.substring(designName.lastIndexOf(ShaderSetting.TEXTURE_TILE_NAME_SEPARATOR) + 1));
    }

    // Easel \\

    public void setAssetLayerRoot(File assetLayerRoot) {
        shipDesignLibraryBranch.setAssetLayerRoot(assetLayerRoot);
    }

    public ShipDesignSessionInstance openSession(DraftStorage storage) {

        ShipDesignSessionInstance shipDesignSessionInstance = create(ShipDesignSessionInstance.class);

        shipDesignSessionInstance.constructor(storage);
        newDesign(shipDesignSessionInstance);

        return shipDesignSessionInstance;
    }

    public void newDesign(ShipDesignSessionInstance shipDesignSessionInstance) {

        int size = ShipwrightSetting.SHIP_DESIGN_SIZE;
        Pixmap ground = new Pixmap(size, size, Pixmap.Format.RGBA8888);

        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++)
                ground.drawPixel(x, y, ShipwrightSetting.SHIP_DESIGN_GROUND);

        ImageLayeredInstance imageLayeredInstance = placeDesign(shipDesignSessionInstance,
                ShipwrightSetting.SHIP_DESIGN_UNNAMED);

        imageManager.openLayer(imageLayeredInstance, ground, ImageSetting.IMAGE_LAYER_BACKGROUND, 1f, true);
        imageManager.recompositeAll(imageLayeredInstance);
        imageManager.markLayeredSaved(imageLayeredInstance);
        shipDesignSessionInstance.load(imageLayeredInstance, ShipwrightSetting.SHIP_NAME_NONE);
        shipDesignSessionInstance.setStatus(ShipwrightSetting.SHIP_DESIGN_STATUS_NEW);
    }

    public boolean openDesign(ShipDesignSessionInstance shipDesignSessionInstance, String savedName) {

        ArpgObjectStruct arpg = shipDesignLibraryBranch.readDesign(shipDesignSessionInstance.getStorage(), savedName);
        Pixmap picture = arpg == null
                ? shipDesignLibraryBranch.readPicture(shipDesignSessionInstance.getStorage(), savedName) : null;

        if (arpg == null ? !isDesignSized(picture)
                : imageManager.readLayeredWidth(arpg) != ShipwrightSetting.SHIP_DESIGN_SIZE
                        || imageManager.readLayeredHeight(arpg) != ShipwrightSetting.SHIP_DESIGN_SIZE) {

            if (picture != null)
                picture.dispose();

            shipDesignSessionInstance.setStatus(ShipwrightSetting.SHIP_DESIGN_STATUS_UNREADABLE + savedName);
            return false;
        }

        ImageLayeredInstance imageLayeredInstance = placeDesign(shipDesignSessionInstance, savedName);

        if (arpg == null)
            imageManager.openLayer(imageLayeredInstance, picture, ImageSetting.IMAGE_LAYER_BACKGROUND, 1f, true);
        else if (!imageManager.readLayers(imageLayeredInstance, arpg)) {
            imageManager.closeLayered(imageLayeredInstance);
            newDesign(shipDesignSessionInstance);
            shipDesignSessionInstance.setStatus(ShipwrightSetting.SHIP_DESIGN_STATUS_UNREADABLE + savedName);
            return false;
        }

        imageManager.recompositeAll(imageLayeredInstance);
        imageManager.markLayeredSaved(imageLayeredInstance);
        shipDesignSessionInstance.load(imageLayeredInstance, savedName);
        shipDesignSessionInstance.setStatus(ShipwrightSetting.SHIP_DESIGN_STATUS_OPENED
                + DraftNameUtility.toWords(savedName));

        return true;
    }

    private static boolean isDesignSized(Pixmap picture) {
        return picture != null && picture.getWidth() == ShipwrightSetting.SHIP_DESIGN_SIZE
                && picture.getHeight() == ShipwrightSetting.SHIP_DESIGN_SIZE;
    }

    private ImageLayeredInstance placeDesign(ShipDesignSessionInstance shipDesignSessionInstance, String imageName) {

        if (shipDesignSessionInstance.getLayered() != null) {
            shipDesignPaintBranch.end(shipDesignSessionInstance);
            imageManager.closeLayered(shipDesignSessionInstance.getLayered());
            shipDesignSessionInstance.load(null, ShipwrightSetting.SHIP_NAME_NONE);
        }

        return imageManager.createLayered(
                imageName,
                shipDesignLibraryBranch.resolveFile(shipDesignSessionInstance.getStorage(), imageName),
                ShipwrightSetting.SHIP_DESIGN_DOCUMENT_PREFIX,
                ShipwrightSetting.SHIP_DESIGN_SIZE,
                ShipwrightSetting.SHIP_DESIGN_SIZE);
    }

    public boolean saveDesign(ShipDesignSessionInstance shipDesignSessionInstance) {

        String savedName = shipDesignSessionInstance.getDesignName();

        if (savedName.isEmpty()) {
            shipDesignSessionInstance.setStatus(ShipwrightSetting.SHIP_DESIGN_STATUS_NOT_SAVED
                    + ShipwrightSetting.SHIP_DESIGN_STATUS_NO_NAME);
            return false;
        }

        shipDesignPaintBranch.end(shipDesignSessionInstance);

        if (!shipDesignLibraryBranch.save(shipDesignSessionInstance.getStorage(),
                shipDesignSessionInstance.getLayered(), savedName)) {
            shipDesignSessionInstance.setStatus(ShipwrightSetting.SHIP_DESIGN_STATUS_NOT_SAVED
                    + ShipwrightSetting.SHIP_DESIGN_STATUS_NOT_WRITTEN);
            return false;
        }

        if (shipDesignSessionInstance.isSaved() && !shipDesignSessionInstance.getSavedName().equals(savedName))
            removeDesign(shipDesignSessionInstance.getStorage(), shipDesignSessionInstance.getSavedName());

        listDesign(shipDesignLibraryBranch.toDesignName(shipDesignSessionInstance.getStorage(), savedName));
        imageManager.markLayeredSaved(shipDesignSessionInstance.getLayered());
        shipDesignSessionInstance.markSaved(savedName);
        shipDesignSessionInstance.setStatus(ShipwrightSetting.SHIP_DESIGN_STATUS_SAVED
                + DraftNameUtility.toWords(savedName));

        return true;
    }

    public boolean deleteDesign(ShipDesignSessionInstance shipDesignSessionInstance) {

        if (!shipDesignSessionInstance.isSaved())
            return true;

        String savedName = shipDesignSessionInstance.getSavedName();

        if (!removeDesign(shipDesignSessionInstance.getStorage(), savedName)) {
            shipDesignSessionInstance.setStatus(ShipwrightSetting.SHIP_DESIGN_STATUS_NOT_DELETED);
            return false;
        }

        shipDesignSessionInstance.markSaved(ShipwrightSetting.SHIP_NAME_NONE);
        shipDesignSessionInstance.setStatus(ShipwrightSetting.SHIP_DESIGN_STATUS_DELETED
                + DraftNameUtility.toWords(savedName));

        return true;
    }

    private boolean removeDesign(DraftStorage storage, String savedName) {
        unlistDesign(shipDesignLibraryBranch.toDesignName(storage, savedName));
        return shipDesignLibraryBranch.delete(storage, savedName);
    }

    public ObjectArrayList<String> listKeptDesigns(ShipDesignSessionInstance shipDesignSessionInstance) {
        return shipDesignLibraryBranch.listDesigns(shipDesignSessionInstance.getStorage());
    }

    public void confirmName(ShipDesignSessionInstance shipDesignSessionInstance, String typedName) {
        shipDesignSessionInstance.setDesignName(DraftNameUtility.toResourceName(typedName));
    }

    // Painting \\

    public void beginStroke(ShipDesignSessionInstance shipDesignSessionInstance, boolean erasing) {
        shipDesignPaintBranch.begin(shipDesignSessionInstance, erasing);
    }

    public void carryStroke(ShipDesignSessionInstance shipDesignSessionInstance) {
        shipDesignPaintBranch.carry(shipDesignSessionInstance);
    }

    public void endStroke(ShipDesignSessionInstance shipDesignSessionInstance) {
        shipDesignPaintBranch.end(shipDesignSessionInstance);
    }

    public void setTool(ShipDesignSessionInstance shipDesignSessionInstance, ShipDesignTool tool) {
        shipDesignPaintBranch.end(shipDesignSessionInstance);
        shipDesignSessionInstance.setTool(tool);
    }

    public void setColor(ShipDesignSessionInstance shipDesignSessionInstance, int colorIndex) {
        shipDesignSessionInstance.setColorIndex(Math.floorMod(colorIndex,
                ShipwrightSetting.SHIP_DESIGN_PALETTE.length));
    }

    public void stepBrushSize(ShipDesignSessionInstance shipDesignSessionInstance, int step) {
        shipDesignSessionInstance.setBrushSize(Math.clamp(shipDesignSessionInstance.getBrushSize() + step,
                ShipwrightSetting.SHIP_DESIGN_BRUSH_SIZE_MIN, ShipwrightSetting.SHIP_DESIGN_BRUSH_SIZE_MAX));
    }

    public void cycleBrush(ShipDesignSessionInstance shipDesignSessionInstance, int step) {
        brushManager.cycleBrush(step);
        shipDesignSessionInstance.markChanged();
    }

    public String getBrushName() {
        return brushManager.getActiveBrush().getBrushName();
    }

    // Layers \\

    public void addLayer(ShipDesignSessionInstance shipDesignSessionInstance) {

        shipDesignPaintBranch.end(shipDesignSessionInstance);

        ImageLayerStackInstance imageLayerStackInstance = shipDesignSessionInstance.getLayered().getStack();

        shipDesignSessionInstance.setStatus(imageManager.addLayer(shipDesignSessionInstance.getLayered())
                ? ShipwrightSetting.SHIP_DESIGN_STATUS_LAYER_ADDED
                        + imageLayerStackInstance.getLayerName(imageLayerStackInstance.getActiveLayer())
                : ShipwrightSetting.SHIP_DESIGN_STATUS_LAYER_FULL);
    }

    public void removeLayer(ShipDesignSessionInstance shipDesignSessionInstance) {

        shipDesignPaintBranch.end(shipDesignSessionInstance);

        ImageLayerStackInstance imageLayerStackInstance = shipDesignSessionInstance.getLayered().getStack();
        String layerName = imageLayerStackInstance.getLayerName(imageLayerStackInstance.getActiveLayer());

        shipDesignSessionInstance.setStatus(imageManager.removeLayer(shipDesignSessionInstance.getLayered())
                ? ShipwrightSetting.SHIP_DESIGN_STATUS_LAYER_REMOVED + layerName
                : ShipwrightSetting.SHIP_DESIGN_STATUS_LAYER_LAST);
    }

    public void selectLayer(ShipDesignSessionInstance shipDesignSessionInstance, int layerIndex) {

        shipDesignPaintBranch.end(shipDesignSessionInstance);

        if (imageManager.selectLayer(shipDesignSessionInstance.getLayered(), layerIndex))
            shipDesignSessionInstance.markChanged();
    }

    public void toggleLayer(ShipDesignSessionInstance shipDesignSessionInstance, int layerIndex) {
        if (imageManager.toggleLayerVisible(shipDesignSessionInstance.getLayered(), layerIndex))
            shipDesignSessionInstance.markChanged();
    }

    // History \\

    public void undo(ShipDesignSessionInstance shipDesignSessionInstance) {
        stepHistory(shipDesignSessionInstance, true);
    }

    public void redo(ShipDesignSessionInstance shipDesignSessionInstance) {
        stepHistory(shipDesignSessionInstance, false);
    }

    private void stepHistory(ShipDesignSessionInstance shipDesignSessionInstance, boolean back) {

        shipDesignPaintBranch.end(shipDesignSessionInstance);

        if (imageManager.stepHistory(shipDesignSessionInstance.getLayered(), back))
            shipDesignSessionInstance.markChanged();
    }

    // Accessible \\

    public int getDesignCount() {
        return designNames.size();
    }

    public String getDesignName(int index) {
        return designNames.get(index);
    }

    public String getDisplayName(int index) {
        return displayNames.get(index);
    }

    public int getRevision() {
        return revision;
    }
}
