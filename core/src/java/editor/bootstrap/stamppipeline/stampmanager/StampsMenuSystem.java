package editor.bootstrap.stamppipeline.stampmanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.propertiespipeline.util.LabelUtility;
import editor.bootstrap.stamppipeline.StampSetting;
import editor.bootstrap.stamppipeline.stamp.StampHandle;
import editor.bootstrap.stamppipeline.util.StampRigUtility;
import engine.assets.image.Pixmap;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class StampsMenuSystem extends SystemPackage {

    /*
     * Opens the Stamps menu: the stamps as tiles, a row of them injected at a
     * time with every tile of the row filled from it, each with the emblem of
     * the part and its name, the one in use tinted and every tile carrying its
     * stamp's name; then the details
     * of the stamp in use — its kind, its bones and faces, the loop it joins
     * a host by or that it is a root part, and its sockets. While the Image
     * Editor is the canvas worked last it lists the workspace's pictures
     * instead, read again each time it turns to them, each tile its picture
     * and name, the details the picture's size. Rebuilt only when the stamps
     * move or the kind shown turns.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private StampManager stampManager;

    // Menus
    private MenuInstance menuInstance;

    // Tints
    private MenuColorStruct menuColorStruct;
    private MenuColorStruct emptyTintMenuColorStruct;

    // Rows
    private ObjectArrayList<ElementInstance> tileRows;
    private ObjectArrayList<ElementInstance> detailLines;

    // Status
    private int shownRevision;
    private boolean shownImages;

    // Internal \\

    @Override
    protected void create() {

        // Tints
        this.menuColorStruct = new MenuColorStruct(ThemeColor.ACCENT, StampSetting.STAMPS_TILE_SELECTED_ALPHA);
        this.emptyTintMenuColorStruct = new MenuColorStruct(ThemeColor.TEXT, StampSetting.STAMPS_TILE_EMPTY_ALPHA);

        // Rows
        this.tileRows = new ObjectArrayList<>();
        this.detailLines = new ObjectArrayList<>();

        // Status
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.stampManager = get(StampManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(StampSetting.STAMPS_MENU_STAMPS, windowInstance);
    }

    // Update \\

    @Override
    protected void update() {

        boolean images = stampManager.showsImages();

        if (images && !shownImages)
            stampManager.refreshImages();

        if (stampManager.getRevision() == shownRevision && images == shownImages)
            return;

        shownRevision = stampManager.getRevision();
        shownImages = images;

        clear(tileRows, StampSetting.STAMPS_ENTRY_TILES);
        clear(detailLines, StampSetting.STAMPS_ENTRY_DETAILS);

        if (images) {
            refreshImageTiles();
            refreshImageDetails();
            return;
        }

        refreshTiles();
        refreshDetails();
    }

    // Tiles \\

    private void refreshTiles() {

        ObjectArrayList<StampHandle> stamps = stampManager.getStamps();

        for (int first = 0; first < stamps.size(); first += StampSetting.STAMP_TILES_PER_ROW) {

            int rowFirst = first;

            tileRows.add(menuManager.inject(
                    menuInstance, StampSetting.STAMPS_ENTRY_TILES, StampSetting.STAMPS_TEMPLATE_TILE_ROW,
                    row -> fillRow(row, stamps, rowFirst)));
        }
    }

    private void fillRow(ElementInstance elementInstance, ObjectArrayList<StampHandle> stamps, int first) {
        for (int slot = 0; slot < StampSetting.STAMP_TILES_PER_ROW; slot++) {

            int index = first + slot;

            fillTile(elementInstance, slot, index < stamps.size() ? stamps.get(index) : null);
        }
    }

    private void fillTile(ElementInstance elementInstance, int slot, StampHandle stampHandle) {

        ElementInstance tileElementInstance = elementInstance.findChildById(StampSetting.STAMPS_ELEMENT_TILE + slot);
        ElementInstance thumbnailElementInstance =
                elementInstance.findChildById(StampSetting.STAMPS_ELEMENT_TILE_THUMBNAIL + slot);

        if (tileElementInstance == null || thumbnailElementInstance == null)
            return;

        tileElementInstance.setActionArgOverride(stampHandle != null ? stampHandle.getStampName() : "");
        setChildText(
                elementInstance, StampSetting.STAMPS_ELEMENT_TILE_LABEL + slot, stampHandle != null
                ? stampHandle.getDisplayName() : "");

        if (stampHandle == stampManager.getActiveStamp() && stampHandle != null)
            tileElementInstance.setColorOverride(menuColorStruct);

        if (stampHandle == null) {
            thumbnailElementInstance.setColorOverride(emptyTintMenuColorStruct);
            return;
        }

        if (thumbnailElementInstance.hasSprite())
            thumbnailElementInstance.getSpriteInstance().setTexture(stampManager.getThumbnail(stampHandle));
    }

    // Details \\

    private void refreshDetails() {

        StampHandle stampHandle = stampManager.getActiveStamp();

        if (stampHandle == null) {
            injectDetail(StampSetting.STAMP_DETAIL_NONE);
            return;
        }

        injectDetail(StampSetting.STAMP_DETAIL_CATEGORY
                + LabelUtility.toWords(ArpgUtility.toEnumName(stampHandle.getCategory())));
        injectDetail(StampSetting.STAMP_DETAIL_BONES + stampHandle.getBonesArpg().size());
        injectDetail(StampSetting.STAMP_DETAIL_FACES + stampHandle.getMesh().getFaceCount());
        injectDetail(stampHandle.hasPlug()
                ? StampSetting.STAMP_DETAIL_PLUG + resolveTopBones(stampHandle)
                : StampSetting.STAMP_DETAIL_ROOT);
        injectDetail(StampSetting.STAMP_DETAIL_SOCKETS + stampHandle.getSocketCount());

        for (int i = 0; i < stampHandle.getSocketCount(); i++)
            injectDetail(StampSetting.STAMP_DETAIL_SOCKET_PREFIX + LabelUtility.toWords(
                    stampHandle.getSocket(i).getSocketName()));
    }

    // Pictures \\

    private void refreshImageTiles() {

        ObjectArrayList<String> names = stampManager.getImageStamps();

        for (int first = 0; first < names.size(); first += StampSetting.STAMP_TILES_PER_ROW) {

            int rowFirst = first;

            tileRows.add(menuManager.inject(
                    menuInstance, StampSetting.STAMPS_ENTRY_TILES, StampSetting.STAMPS_TEMPLATE_TILE_ROW,
                    row -> fillImageRow(row, names, rowFirst)));
        }
    }

    private void fillImageRow(ElementInstance elementInstance, ObjectArrayList<String> names, int first) {
        for (int slot = 0; slot < StampSetting.STAMP_TILES_PER_ROW; slot++) {

            int index = first + slot;

            fillImageTile(elementInstance, slot, index < names.size() ? names.get(index) : null);
        }
    }

    private void fillImageTile(ElementInstance elementInstance, int slot, String name) {

        ElementInstance tileElementInstance = elementInstance.findChildById(StampSetting.STAMPS_ELEMENT_TILE + slot);
        ElementInstance thumbnailElementInstance =
                elementInstance.findChildById(StampSetting.STAMPS_ELEMENT_TILE_THUMBNAIL + slot);

        if (tileElementInstance == null || thumbnailElementInstance == null)
            return;

        tileElementInstance.setActionArgOverride(name != null ? name : "");
        setChildText(
                elementInstance, StampSetting.STAMPS_ELEMENT_TILE_LABEL + slot, name != null ? LabelUtility.toWords(
                FileUtility.getFileName(name)) : "");

        if (name != null && name.equals(stampManager.getActiveImageStamp()))
            tileElementInstance.setColorOverride(menuColorStruct);

        if (name == null) {
            thumbnailElementInstance.setColorOverride(emptyTintMenuColorStruct);
            return;
        }

        if (thumbnailElementInstance.hasSprite())
            thumbnailElementInstance.getSpriteInstance().setTexture(stampManager.getImageThumbnail(name));
    }

    private void refreshImageDetails() {

        String name = stampManager.getActiveImageStamp();
        Pixmap pixmap = name != null ? stampManager.getImagePixmap(name) : null;

        if (stampManager.getImageStamps().isEmpty()) {
            injectDetail(StampSetting.IMAGE_STAMP_DETAIL_EMPTY);
            return;
        }

        if (pixmap == null) {
            injectDetail(StampSetting.STAMP_DETAIL_NONE);
            return;
        }

        injectDetail(StampSetting.IMAGE_STAMP_DETAIL_SIZE + pixmap.getWidth() + StampSetting.IMAGE_STAMP_DETAIL_BY
                + pixmap.getHeight());
    }

    private String resolveTopBones(StampHandle stampHandle) {

        StringBuilder stringBuilder = new StringBuilder();

        for (int b = 0; b < stampHandle.getBonesArpg().size(); b++) {

            if (!StampRigUtility.isTopBone(stampHandle.getBonesArpg(), b))
                continue;

            if (!stringBuilder.isEmpty())
                stringBuilder.append(StampSetting.STAMP_DETAIL_SEPARATOR);

            stringBuilder.append(LabelUtility.toWords(StampRigUtility.getBoneName(stampHandle.getBonesArpg(), b)));
        }

        return stringBuilder.toString();
    }

    private void injectDetail(String text) {
        detailLines.add(menuManager.inject(
                menuInstance, StampSetting.STAMPS_ENTRY_DETAILS, StampSetting.STAMPS_TEMPLATE_DETAIL_LINE,
                element -> setChildText(element, StampSetting.STAMPS_ELEMENT_DETAIL_LABEL, text)));
    }

    // Utility \\

    private void clear(ObjectArrayList<ElementInstance> elements, int entry) {

        for (int i = 0; i < elements.size(); i++)
            menuManager.eject(menuInstance, entry, elements.get(i));

        elements.clear();
    }

    private void setChildText(ElementInstance elementInstance, String childID, String text) {

        ElementInstance childElementInstance = elementInstance.findChildById(childID);

        if (childElementInstance != null)
            childElementInstance.setFontText(text);
    }
}
