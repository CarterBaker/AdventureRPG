package editor.bootstrap.materialspipeline.materialsmanager;

import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.util.StripLayoutUtility;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.shaderpipeline.ShaderSetting;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.materialspipeline.MaterialsSetting;
import editor.bootstrap.materialspipeline.materials.MaterialDocumentInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MaterialsPanelSystem extends SystemPackage {

    /*
     * Binds this window to a UI render target and shows the materials as a material library's grid. When the materials'
     * revision moves, or the tab's width changes how many tiles fit a row, it refills the list — the workspace material
     * open, then a header for every pack and under it a grid of its materials, each a tile showing what the material
     * looks like (its albedo) over its name, as many to a row as the width holds (StripLayoutUtility), the previews
     * made a few a frame until every tile has its own, the chosen one marked, each picked up to drag it onto an item's
     * part — and the chosen material's details and how it is laid. The status line says what the last file action did,
     * else names the material chosen, or what letting go will do while one is carried.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private MaterialsManager materialsManager;

    // Menus
    private MenuInstance menuInstance;
    private ElementInstance elementInstance;
    private ElementInstance listTitleElementInstance;

    // State
    private int shownRevision;
    private boolean shownDragging;

    // Grid
    private int shownPerRow;
    private ElementInstance gridRowElementInstance;
    private int gridCount;
    private DimensionVector2Struct dimensionVector2Struct;
    private DimensionVector2Struct tileSizeDimensionVector2Struct;

    // Thumbnails
    private ObjectArrayList<ElementInstance> pendingRows;
    private ObjectArrayList<String> pendingNames;

    // Internal \\

    @Override
    protected void create() {

        // State
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;

        // Grid
        this.shownPerRow = EngineSetting.INDEX_NOT_FOUND;

        // Thumbnails
        this.pendingRows = new ObjectArrayList<>();
        this.pendingNames = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.materialsManager = get(MaterialsManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(MaterialsSetting.MENU_MATERIALS, windowInstance);

        this.elementInstance = requireEntryPoint(MaterialsSetting.ENTRY_STATUS);
        this.listTitleElementInstance = requireEntryPoint(MaterialsSetting.ENTRY_LIST_TITLE);

        requireEntryPoint(MaterialsSetting.ENTRY_MATERIALS);
        requireEntryPoint(MaterialsSetting.ENTRY_DETAILS);
    }

    private ElementInstance requireEntryPoint(int entryPoint) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entryPoint);

        if (elementInstance == null)
            throwException("Materials menu '" + MaterialsSetting.MENU_MATERIALS + "' has no entry point "
                    + entryPoint + ".");

        return elementInstance;
    }

    // Update \\

    @Override
    protected void update() {

        if (materialsManager.getRevision() != shownRevision) {
            this.shownRevision = materialsManager.getRevision();
            refreshMaterials();
            refreshDetails();
            refreshStatus();
        } else if (resolvePerRow() != shownPerRow) {
            refreshMaterials();
        }

        if (materialsManager.isDragging() != shownDragging) {
            this.shownDragging = materialsManager.isDragging();
            refreshStatus();
        }

        fillThumbnails();
    }

    private void fillThumbnails() {
        for (int i = 0; i < MaterialsSetting.MATERIALS_THUMBNAILS_PER_FRAME && !pendingRows.isEmpty(); i++) {

            int last = pendingRows.size() - 1;

            setThumbnail(pendingRows.remove(last), materialsManager.resolveThumbnail(pendingNames.remove(last)));
        }
    }

    private void setThumbnail(ElementInstance elementInstance, int texture) {

        ElementInstance thumbnailElementInstance =
                elementInstance.findChildById(MaterialsSetting.ELEMENT_ROW_THUMBNAIL);

        if (thumbnailElementInstance != null && thumbnailElementInstance.hasSprite())
            thumbnailElementInstance.getSpriteInstance().setTexture(texture);
    }

    // Materials \\

    private void refreshMaterials() {

        menuManager.ejectAll(menuInstance, MaterialsSetting.ENTRY_MATERIALS);
        pendingRows.clear();
        pendingNames.clear();
        sizeGrid(resolvePerRow());

        ObjectArrayList<String> packNames = materialsManager.getPackNames();
        MaterialDocumentInstance materialDocumentInstance = materialsManager.getDocument();
        boolean documentChosen = materialsManager.getChosenDocument() != null;
        String selected = documentChosen ? "" : materialsManager.getSelectedMaterial();
        int count = 0;

        if (materialDocumentInstance != null) {
            injectHeader(MaterialsSetting.ENTRY_MATERIALS, MaterialsSetting.TEXT_WORKSPACE);
            injectDocument(materialDocumentInstance, documentChosen);
        }

        for (int p = 0; p < packNames.size(); p++) {

            ObjectArrayList<String> materialNames = materialsManager.getMaterialNames(packNames.get(p));

            if (materialNames.isEmpty())
                continue;

            injectHeader(MaterialsSetting.ENTRY_MATERIALS, packNames.get(p));
            this.gridRowElementInstance = null;

            for (int i = 0; i < materialNames.size(); i++)
                injectMaterial(materialNames.get(i), materialNames.get(i).equals(selected));

            count += materialNames.size();
        }

        listTitleElementInstance.setFontText(String.format(MaterialsSetting.FORMAT_LIST_TITLE, count));

        if (count == 0)
            injectText(MaterialsSetting.ENTRY_MATERIALS, MaterialsSetting.TEXT_NO_MATERIALS);
    }

    private void injectMaterial(String materialName, boolean selected) {

        if (gridRowElementInstance == null || gridCount == shownPerRow) {
            this.gridRowElementInstance = menuManager.inject(
                    menuInstance,
                    MaterialsSetting.ENTRY_MATERIALS,
                    MaterialsSetting.TEMPLATE_GRID_ROW,
                    row -> row.setSizeOverride(dimensionVector2Struct));
            this.gridCount = 0;
        }

        ElementInstance elementInstance = menuManager.inject(
                gridRowElementInstance,
                selected ? MaterialsSetting.TEMPLATE_MATERIAL_TILE_SELECTED : MaterialsSetting.TEMPLATE_MATERIAL_TILE,
                element -> {
                    element.setSizeOverride(tileSizeDimensionVector2Struct);
                    element.setOnDragArgOverride(materialName);
                    element.findChildById(MaterialsSetting.ELEMENT_ROW_LABEL).setFontText(
                            CharacterViewUtility.toResourceLabel(materialName));
                });

        gridCount++;

        if (materialsManager.hasThumbnail(materialName)) {
            setThumbnail(elementInstance, materialsManager.resolveThumbnail(materialName));
            return;
        }

        pendingRows.add(elementInstance);
        pendingNames.add(materialName);
    }

    // Grid \\

    private int resolvePerRow() {

        ElementInstance elementInstance = menuInstance.getEntryPoint(MaterialsSetting.ENTRY_MATERIALS);

        return StripLayoutUtility.resolvePerRow(
                elementInstance.getComputedW(),
                Integer.MAX_VALUE,
                MaterialsSetting.TILE_MIN_WIDTH_PIXELS,
                MaterialsSetting.TILE_SPACING_PIXELS);
    }

    private void sizeGrid(int perRow) {

        float width = StripLayoutUtility.resolveWidth(
                menuInstance.getEntryPoint(MaterialsSetting.ENTRY_MATERIALS).getComputedW(),
                perRow,
                MaterialsSetting.TILE_MAX_WIDTH_PIXELS,
                MaterialsSetting.TILE_SPACING_PIXELS);
        float height = width + MaterialsSetting.TILE_LABEL_PIXELS;

        this.shownPerRow = perRow;
        this.gridRowElementInstance = null;
        this.tileSizeDimensionVector2Struct = new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(width),
                DimensionValueStruct.ofAbsolute(height));
        this.dimensionVector2Struct = new DimensionVector2Struct(
                DimensionValueStruct.ofPercent(EngineSetting.PERCENT_MAX),
                DimensionValueStruct.ofAbsolute(height));
    }

    private void injectDocument(MaterialDocumentInstance materialDocumentInstance, boolean chosen) {

        ElementInstance elementInstance = menuManager.inject(
                menuInstance,
                MaterialsSetting.ENTRY_MATERIALS,
                chosen ? MaterialsSetting.TEMPLATE_DOCUMENT_ROW_SELECTED : MaterialsSetting.TEMPLATE_DOCUMENT_ROW);

        elementInstance.findChildById(MaterialsSetting.ELEMENT_ROW_LABEL).setFontText(materialDocumentInstance.isDirty()
                ? materialDocumentInstance.getMaterialName() + CharacterEditorSetting.CHARACTER_VIEW_DIRTY_MARKER
                : materialDocumentInstance.getMaterialName());
    }

    // Details \\

    private void refreshDetails() {

        menuManager.ejectAll(menuInstance, MaterialsSetting.ENTRY_DETAILS);

        MaterialDocumentInstance materialDocumentInstance = materialsManager.getChosenDocument();
        String materialName = materialsManager.getSelectedMaterial();
        int separator = materialName.lastIndexOf(ShaderSetting.TEXTURE_TILE_NAME_SEPARATOR);

        if (materialDocumentInstance != null) {
            injectHeader(MaterialsSetting.ENTRY_DETAILS, materialDocumentInstance.getMaterialName());
            injectDetail(MaterialsSetting.TEXT_BASE, materialName);
            injectText(MaterialsSetting.ENTRY_DETAILS, MaterialsSetting.TEXT_PAINT_HINT);
            injectText(MaterialsSetting.ENTRY_DETAILS, MaterialsSetting.TEXT_DOCUMENT_HINT);
            return;
        }

        injectHeader(MaterialsSetting.ENTRY_DETAILS, CharacterViewUtility.toResourceLabel(materialName));
        injectDetail(MaterialsSetting.TEXT_NAME, materialName);

        if (separator > 0)
            injectDetail(MaterialsSetting.TEXT_PACK, materialName.substring(0, separator));

        injectText(MaterialsSetting.ENTRY_DETAILS, MaterialsSetting.TEXT_PICK_HINT);
        injectText(MaterialsSetting.ENTRY_DETAILS, MaterialsSetting.TEXT_PAINT_HINT);
        injectText(MaterialsSetting.ENTRY_DETAILS, MaterialsSetting.TEXT_DRAG_HINT);
        injectText(MaterialsSetting.ENTRY_DETAILS, MaterialsSetting.TEXT_HAIR_HINT);
    }

    private void injectDetail(String label, String value) {

        ElementInstance elementInstance = menuManager.inject(
                menuInstance, MaterialsSetting.ENTRY_DETAILS, MaterialsSetting.TEMPLATE_DETAIL_ROW);

        elementInstance.findChildById(MaterialsSetting.ELEMENT_ROW_LABEL).setFontText(label);
        elementInstance.findChildById(MaterialsSetting.ELEMENT_ROW_VALUE).setFontText(value);
    }

    // Status \\

    private void refreshStatus() {
        if (materialsManager.isDragging())
            elementInstance.setFontText(MaterialsSetting.TEXT_DRAGGING);
        else if (!materialsManager.getStatusMessage().isEmpty())
            elementInstance.setFontText(materialsManager.getStatusMessage());
        else
            elementInstance.setFontText(String.format(
                    MaterialsSetting.FORMAT_STATUS,
                    CharacterViewUtility.toResourceLabel(materialsManager.getChosenName())));
    }

    // Utility \\

    private void injectHeader(int entryPoint, String text) {
        menuManager.inject(menuInstance, entryPoint, MaterialsSetting.TEMPLATE_HEADER_ROW)
                .findChildById(MaterialsSetting.ELEMENT_ROW_LABEL).setFontText(text);
    }

    private void injectText(int entryPoint, String text) {
        menuManager.inject(menuInstance, entryPoint, MaterialsSetting.TEMPLATE_TEXT_ROW)
                .findChildById(MaterialsSetting.ELEMENT_ROW_LABEL).setFontText(text);
    }
}
