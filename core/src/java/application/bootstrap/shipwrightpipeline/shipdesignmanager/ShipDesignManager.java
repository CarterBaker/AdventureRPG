package application.bootstrap.shipwrightpipeline.shipdesignmanager;

import java.io.File;

import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.craftingpipeline.util.DraftNameUtility;
import application.bootstrap.imagepipeline.ImageSetting;
import application.bootstrap.imagepipeline.imagelayer.ImageLayerStackStruct;
import application.bootstrap.imagepipeline.imagelayer.ImageLayeredInstance;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.shipwrightpipeline.shipdesign.ShipDesignSessionInstance;
import application.bootstrap.shipwrightpipeline.shipdesign.ShipDesignTool;
import engine.assets.image.Pixmap;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShipDesignManager extends ManagerPackage {

    /*
     * Owns every design a ship may fly on its flag or set on its sails: the
     * game's own, baked as tiles of the designs texture pack, then the
     * player's, kept in their saves and baked there. A design is named by its
     * texture tile, designs/<Name> for the game's own and saved/<Name> for
     * the player's, shown by its name's words, and drawn by its tile, squashed
     * across the cloth and filtered smooth. Every design is held to the one
     * fixed palette, SHIP_DESIGN_PALETTE. The list is gathered in awake(),
     * once every texture is loaded and before the drafting table compiles any
     * ship. A painter's easel paints them, the editor's the game's own and
     * one in the game the player's: a design on an easel is a layered image at
     * the design size, painted, layered, undone and saved
     * through ImageManager as the Image Editor's images are; saving it under
     * a name writes and bakes it and shows it at once wherever it is flown,
     * and saving it under another name moves it there.
     */

    // Internal
    private TextureManager textureManager;
    private ImageManager imageManager;
    private BrushManager brushManager;
    private ShipDesignLibraryBranch shipDesignLibraryBranch;
    private ShipDesignPaintBranch shipDesignPaintBranch;

    // Designs — tile names, the game's own then the player's, each in name order, and the words each is shown by
    private ObjectArrayList<String> designNames;
    private ObjectArrayList<String> displayNames;

    // Revision — counted up whenever the list changes
    private int revision;

    // Base \\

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

    // Every design gathered: the game's own from their texture pack, then every one kept in the saves
    private void collectDesigns() {

        if (textureManager.hasArray(EngineSetting.SHIP_DESIGN_PACK))
            designNames.addAll(textureManager.getTextureNamesInArray(EngineSetting.SHIP_DESIGN_PACK));

        shipDesignLibraryBranch.loadSavedDesigns(designNames);

        for (int i = 0; i < designNames.size(); i++)
            displayNames.add(toDisplayName(designNames.get(i)));

        revision++;
    }

    // A design listed in its place, the game's own in name order before the player's in theirs, unless it already is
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
        return designName.startsWith(EngineSetting.SHIP_DESIGN_SAVED_PACK + ShaderSetting.TEXTURE_TILE_NAME_SEPARATOR);
    }

    // A design's name below its pack read as words: NordicCross shows as Nordic Cross
    private static String toDisplayName(String designName) {
        return DraftNameUtility.toWords(
                designName.substring(designName.lastIndexOf(ShaderSetting.TEXTURE_TILE_NAME_SEPARATOR) + 1));
    }

    // Easel \\

    // The folder the game's own designs keep their layers in, which only the editor's easel writes: its workspace
    public void setAssetLayerRoot(File assetLayerRoot) {
        shipDesignLibraryBranch.setAssetLayerRoot(assetLayerRoot);
    }

    // An easel's session keeping its designs in a storage, a new design on it
    public ShipDesignSessionInstance openSession(DraftStorage storage) {

        ShipDesignSessionInstance session = create(ShipDesignSessionInstance.class);

        session.constructor(storage);
        newDesign(session);

        return session;
    }

    // A new design on the easel: one layer, the white ground, nothing yet to save
    public void newDesign(ShipDesignSessionInstance session) {

        int size = EngineSetting.SHIP_DESIGN_SIZE;
        Pixmap ground = new Pixmap(size, size, Pixmap.Format.RGBA8888);

        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++)
                ground.drawPixel(x, y, EngineSetting.SHIP_DESIGN_GROUND);

        ImageLayeredInstance layered = placeDesign(session, EngineSetting.SHIP_DESIGN_UNNAMED);

        imageManager.openLayer(layered, ground, ImageSetting.IMAGE_LAYER_BACKGROUND, 1f, true);
        imageManager.recompositeAll(layered);
        imageManager.markLayeredSaved(layered);
        session.load(layered, EngineSetting.SHIP_NAME_NONE);
        session.setStatus(EngineSetting.SHIP_DESIGN_STATUS_NEW);
    }

    // A design kept where the easel keeps them put on it, from its layers, or for one of the game's own whose layers
    // are not kept from its picture alone; false, the design on the easel kept, when it cannot be read
    public boolean openDesign(ShipDesignSessionInstance session, String savedName) {

        ArpgObjectStruct arpg = shipDesignLibraryBranch.readDesign(session.getStorage(), savedName);
        Pixmap picture = arpg == null ? shipDesignLibraryBranch.readPicture(session.getStorage(), savedName) : null;

        if (arpg == null ? !isDesignSized(picture)
                : imageManager.readLayeredWidth(arpg) != EngineSetting.SHIP_DESIGN_SIZE
                        || imageManager.readLayeredHeight(arpg) != EngineSetting.SHIP_DESIGN_SIZE) {

            if (picture != null)
                picture.dispose();

            session.setStatus(EngineSetting.SHIP_DESIGN_STATUS_UNREADABLE + savedName);
            return false;
        }

        ImageLayeredInstance layered = placeDesign(session, savedName);

        if (arpg == null)
            imageManager.openLayer(layered, picture, ImageSetting.IMAGE_LAYER_BACKGROUND, 1f, true);
        else if (!imageManager.readLayers(layered, arpg)) {
            imageManager.closeLayered(layered);
            newDesign(session);
            session.setStatus(EngineSetting.SHIP_DESIGN_STATUS_UNREADABLE + savedName);
            return false;
        }

        imageManager.recompositeAll(layered);
        imageManager.markLayeredSaved(layered);
        session.load(layered, savedName);
        session.setStatus(EngineSetting.SHIP_DESIGN_STATUS_OPENED + DraftNameUtility.toWords(savedName));

        return true;
    }

    private static boolean isDesignSized(Pixmap picture) {
        return picture != null && picture.getWidth() == EngineSetting.SHIP_DESIGN_SIZE
                && picture.getHeight() == EngineSetting.SHIP_DESIGN_SIZE;
    }

    // The design on the easel let go and a layered image for the next made, still to be loaded onto the session
    private ImageLayeredInstance placeDesign(ShipDesignSessionInstance session, String imageName) {

        if (session.getLayered() != null) {
            shipDesignPaintBranch.end(session);
            imageManager.closeLayered(session.getLayered());
            session.load(null, EngineSetting.SHIP_NAME_NONE);
        }

        return imageManager.createLayered(
                imageName,
                shipDesignLibraryBranch.resolveFile(session.getStorage(), imageName),
                EngineSetting.SHIP_DESIGN_DOCUMENT_PREFIX,
                EngineSetting.SHIP_DESIGN_SIZE,
                EngineSetting.SHIP_DESIGN_SIZE);
    }

    // The design saved under its name, baked and shown wherever it is flown; saved under a new name it moves there.
    // False, with the reason in the status, when it cannot be
    public boolean saveDesign(ShipDesignSessionInstance session) {

        String savedName = session.getDesignName();

        if (savedName.isEmpty()) {
            session.setStatus(EngineSetting.SHIP_DESIGN_STATUS_NOT_SAVED + EngineSetting.SHIP_DESIGN_STATUS_NO_NAME);
            return false;
        }

        shipDesignPaintBranch.end(session);

        if (!shipDesignLibraryBranch.save(session.getStorage(), session.getLayered(), savedName)) {
            session.setStatus(EngineSetting.SHIP_DESIGN_STATUS_NOT_SAVED
                    + EngineSetting.SHIP_DESIGN_STATUS_NOT_WRITTEN);
            return false;
        }

        if (session.isSaved() && !session.getSavedName().equals(savedName))
            removeDesign(session.getStorage(), session.getSavedName());

        listDesign(shipDesignLibraryBranch.toDesignName(session.getStorage(), savedName));
        imageManager.markLayeredSaved(session.getLayered());
        session.markSaved(savedName);
        session.setStatus(EngineSetting.SHIP_DESIGN_STATUS_SAVED + DraftNameUtility.toWords(savedName));

        return true;
    }

    // The design on the easel removed from the saves, kept on the easel unsaved; false when it could not be
    public boolean deleteDesign(ShipDesignSessionInstance session) {

        if (!session.isSaved())
            return true;

        String savedName = session.getSavedName();

        if (!removeDesign(session.getStorage(), savedName)) {
            session.setStatus(EngineSetting.SHIP_DESIGN_STATUS_NOT_DELETED);
            return false;
        }

        session.markSaved(EngineSetting.SHIP_NAME_NONE);
        session.setStatus(EngineSetting.SHIP_DESIGN_STATUS_DELETED + DraftNameUtility.toWords(savedName));

        return true;
    }

    private boolean removeDesign(DraftStorage storage, String savedName) {
        unlistDesign(shipDesignLibraryBranch.toDesignName(storage, savedName));
        return shipDesignLibraryBranch.delete(storage, savedName);
    }

    // Every design kept where an easel keeps them, by name, for it to open
    public ObjectArrayList<String> listKeptDesigns(ShipDesignSessionInstance session) {
        return shipDesignLibraryBranch.listDesigns(session.getStorage());
    }

    // The name typed kept as the name the design saves under, run together as every resource name is
    public void confirmName(ShipDesignSessionInstance session, String typedName) {
        session.setDesignName(DraftNameUtility.toResourceName(typedName));
    }

    // Painting \\

    public void beginStroke(ShipDesignSessionInstance session, boolean erasing) {
        shipDesignPaintBranch.begin(session, erasing);
    }

    public void carryStroke(ShipDesignSessionInstance session) {
        shipDesignPaintBranch.carry(session);
    }

    public void endStroke(ShipDesignSessionInstance session) {
        shipDesignPaintBranch.end(session);
    }

    public void setTool(ShipDesignSessionInstance session, ShipDesignTool tool) {
        shipDesignPaintBranch.end(session);
        session.setTool(tool);
    }

    public void setColor(ShipDesignSessionInstance session, int colorIndex) {
        session.setColorIndex(Math.floorMod(colorIndex, EngineSetting.SHIP_DESIGN_PALETTE.length));
    }

    public void stepBrushSize(ShipDesignSessionInstance session, int step) {
        session.setBrushSize(Math.clamp(session.getBrushSize() + step,
                EngineSetting.SHIP_DESIGN_BRUSH_SIZE_MIN, EngineSetting.SHIP_DESIGN_BRUSH_SIZE_MAX));
    }

    // The next or the last brush of the Brushes taken up, shared with every painting tool
    public void cycleBrush(ShipDesignSessionInstance session, int step) {
        brushManager.cycleBrush(step);
        session.markChanged();
    }

    public String getBrushName() {
        return brushManager.getActiveBrush().getBrushName();
    }

    // Layers \\

    public void addLayer(ShipDesignSessionInstance session) {

        shipDesignPaintBranch.end(session);

        ImageLayerStackStruct stack = session.getLayered().getStack();

        session.setStatus(imageManager.addLayer(session.getLayered())
                ? EngineSetting.SHIP_DESIGN_STATUS_LAYER_ADDED + stack.getLayerName(stack.getActiveLayer())
                : EngineSetting.SHIP_DESIGN_STATUS_LAYER_FULL);
    }

    public void removeLayer(ShipDesignSessionInstance session) {

        shipDesignPaintBranch.end(session);

        ImageLayerStackStruct stack = session.getLayered().getStack();
        String layerName = stack.getLayerName(stack.getActiveLayer());

        session.setStatus(imageManager.removeLayer(session.getLayered())
                ? EngineSetting.SHIP_DESIGN_STATUS_LAYER_REMOVED + layerName
                : EngineSetting.SHIP_DESIGN_STATUS_LAYER_LAST);
    }

    public void selectLayer(ShipDesignSessionInstance session, int layerIndex) {

        shipDesignPaintBranch.end(session);

        if (imageManager.selectLayer(session.getLayered(), layerIndex))
            session.markChanged();
    }

    public void toggleLayer(ShipDesignSessionInstance session, int layerIndex) {
        if (imageManager.toggleLayerVisible(session.getLayered(), layerIndex))
            session.markChanged();
    }

    // History \\

    public void undo(ShipDesignSessionInstance session) {
        stepHistory(session, true);
    }

    public void redo(ShipDesignSessionInstance session) {
        stepHistory(session, false);
    }

    private void stepHistory(ShipDesignSessionInstance session, boolean back) {

        shipDesignPaintBranch.end(session);

        if (imageManager.stepHistory(session.getLayered(), back))
            session.markChanged();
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
