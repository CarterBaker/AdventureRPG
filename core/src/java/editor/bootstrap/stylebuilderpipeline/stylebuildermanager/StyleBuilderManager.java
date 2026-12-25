package editor.bootstrap.stylebuilderpipeline.stylebuildermanager;

import java.util.Objects;

import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.shipwrightpipeline.shipstyle.ShipStyleSlot;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.propertiespipeline.util.LabelUtility;
import editor.bootstrap.propertiespipeline.util.PaletteRowUtility;
import editor.bootstrap.stylebuilderpipeline.StyleBuilderSetting;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

public class StyleBuilderManager extends ManagerPackage {

    /*
     * Owns the Style Builder's shared state: the ship style worked on, the
     * one the Hierarchy and the Palette tab pick, and the slot picked in the
     * Layers tab, the hull's four bands grouped under the Hull from the keel
     * up, then every other slot. The Palette tab lists every style, then the
     * slot picked with the choice to leave it as built; a material carried
     * out of the Materials tab and let go over the builder fills the slot
     * picked. Every fill is the Info Panel's own edit, made through
     * InfoManager.editEntry(), so the style's file is changed, saved and
     * reverted as any content, the Properties tab shows the new value at once
     * and saving it dresses every ship on a drafting table again. The number
     * of different materials the style paints is told, warned of past
     * SHIP_STYLE_MATERIAL_WARNING, as every material is another texture a
     * ship keeps resident.
     */

    // Internal
    private InfoManager infoManager;
    private TextureManager textureManager;
    private EditorMessageManager editorMessageManager;

    // Choice
    private String styleName;
    private String layerKey;

    // Scratch
    private ObjectOpenHashSet<String> materialScratch;

    // Status
    private String statusMessage;
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Choice
        this.layerKey = StyleBuilderSetting.STYLE_BUILDER_LAYER_HULL;

        // Scratch
        this.materialScratch = new ObjectOpenHashSet<>();

        // Status
        this.statusMessage = "";
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.textureManager = get(TextureManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    @Override
    protected void awake() {

        infoManager.addSelectionListener(
                InfoSetting.INFO_SCHEMA_SHIP_STYLES, entry -> applySelection(entry.getEntryName()));
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_SHIP_STYLES, this::applyChange);
        infoManager.addDeleteListener(InfoSetting.INFO_SCHEMA_SHIP_STYLES, this::applyDelete);
    }

    // Selection \\

    public void selectStyle(String selectedName) {

        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_SHIP_STYLES, selectedName, selectedName);
        applySelection(selectedName);
    }

    private void applySelection(String selectedName) {

        if (Objects.equals(selectedName, styleName))
            return;

        this.styleName = selectedName;
        this.statusMessage = "";
        notifyChanged();
    }

    private void applyChange(InfoEntryStruct infoEntryStruct) {
        if (infoEntryStruct.getEntryName().equals(styleName))
            notifyChanged();
    }

    private void applyDelete(InfoEntryStruct infoEntryStruct) {

        if (!infoEntryStruct.getEntryName().equals(styleName))
            return;

        this.styleName = null;
        notifyChanged();
    }

    public void selectLayer(String selectedKey) {

        if (selectedKey.equals(layerKey))
            return;

        this.layerKey = selectedKey;
        this.statusMessage = "";
        notifyChanged();
    }

    public boolean focusStyle() {

        if (styleName == null) {
            setStatusMessage(StyleBuilderSetting.STYLE_BUILDER_MESSAGE_NONE);
            return false;
        }

        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_SHIP_STYLES, styleName, styleName);

        return true;
    }

    // Layers \\

    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {

        LayerNodeStruct hullLayerNodeStruct = new LayerNodeStruct(StyleBuilderSetting.STYLE_BUILDER_LAYER_HULL,
                StyleBuilderSetting.STYLE_BUILDER_LABEL_HULL, holdsBand());

        markChosen(hullLayerNodeStruct, StyleBuilderSetting.STYLE_BUILDER_LAYER_HULL);
        roots.add(hullLayerNodeStruct);

        for (int i = 0; i < ShipStyleSlot.VALUES.length; i++) {

            ShipStyleSlot slot = ShipStyleSlot.VALUES[i];
            LayerNodeStruct layerNodeStruct =
                    new LayerNodeStruct(slot.name(), toLayerLabel(slot), slot.name().equals(layerKey));

            if (slot.isHullBand())
                hullLayerNodeStruct.addChild(layerNodeStruct);
            else
                roots.add(layerNodeStruct);
        }
    }

    private void markChosen(LayerNodeStruct layerNodeStruct, String key) {
        if (key.equals(layerKey))
            layerNodeStruct.markChosen();
    }

    private boolean holdsBand() {

        ShipStyleSlot slot = getSlot();

        return slot == null || slot.isHullBand();
    }

    private String toLayerLabel(ShipStyleSlot slot) {
        return toSlotLabel(slot) + StyleBuilderSetting.STYLE_BUILDER_LABEL_SEPARATOR + toFillLabel(slot);
    }

    // Palette \\

    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(StyleBuilderSetting.STYLE_BUILDER_PALETTE_STYLES));

        PaletteRowUtility.addEntryRows(
                infoManager, rows, InfoSetting.INFO_SCHEMA_SHIP_STYLES,
                StyleBuilderSetting.STYLE_BUILDER_ROW_STYLE, styleName);

        ShipStyleSlot slot = getSlot();

        if (styleName == null || slot == null)
            return;

        rows.add(CharacterViewRowStruct.header(toSlotLabel(slot)));
        rows.add(
                CharacterViewRowStruct.item(
                        StyleBuilderSetting.STYLE_BUILDER_ROW_AS_BUILT, StyleBuilderSetting.STYLE_BUILDER_AS_BUILT,
                        read(slot) == null));
    }

    public void choosePaletteRow(String rowKey) {

        if (rowKey.startsWith(StyleBuilderSetting.STYLE_BUILDER_ROW_STYLE)) {
            selectStyle(rowKey.substring(StyleBuilderSetting.STYLE_BUILDER_ROW_STYLE.length()));
            return;
        }

        ShipStyleSlot slot = getSlot();

        if (slot != null && read(slot) != null)
            edit(slot, null);
    }

    // Drop \\

    public boolean dropMaterial(String materialName) {

        ShipStyleSlot slot = getSlot();

        if (styleName == null || slot == null) {
            setStatusMessage(StyleBuilderSetting.STYLE_BUILDER_MESSAGE_PICK_SLOT);
            return false;
        }

        if (!textureManager.hasTexture(materialName)) {
            setStatusMessage(StyleBuilderSetting.STYLE_BUILDER_MESSAGE_NOT_TEXTURE);
            return false;
        }

        edit(slot, materialName);

        return true;
    }

    // Entry \\

    String read(ShipStyleSlot slot) {

        InfoEntryStruct infoEntryStruct = findEntry();

        if (infoEntryStruct == null || !ArpgUtility.hasString(infoEntryStruct.getArpg(), slot.getKey()))
            return null;

        String texture = infoEntryStruct.getArpg().get(slot.getKey()).getAsString();

        return texture.isEmpty() ? null : texture;
    }

    private void edit(ShipStyleSlot slot, String texture) {
        infoManager.editEntry(InfoSetting.INFO_SCHEMA_SHIP_STYLES, styleName, styleName, styleArpg -> {
            if (texture == null)
                styleArpg.remove(slot.getKey());
            else
                styleArpg.addProperty(slot.getKey(), texture);
        });
    }

    private InfoEntryStruct findEntry() {

        if (styleName == null || !infoManager.hasDocument(InfoSetting.INFO_SCHEMA_SHIP_STYLES, styleName))
            return null;

        return infoManager.findEntry(InfoSetting.INFO_SCHEMA_SHIP_STYLES, styleName, styleName);
    }

    public int countMaterials() {

        InfoEntryStruct infoEntryStruct = findEntry();

        materialScratch.clear();

        if (infoEntryStruct == null)
            return 0;

        ArpgObjectStruct styleArpg = infoEntryStruct.getArpg();

        for (int i = 0; i < ShipStyleSlot.VALUES.length; i++) {

            String key = ShipStyleSlot.VALUES[i].getKey();

            if (ArpgUtility.hasString(styleArpg, key) && !styleArpg.get(key).getAsString().isEmpty())
                materialScratch.add(styleArpg.get(key).getAsString());
        }

        return materialScratch.size();
    }

    public String resolveTexture(ShipStyleSlot slot) {

        String texture = read(slot);

        return texture != null && textureManager.hasTexture(texture) ? texture : slot.getAsBuiltTexture();
    }

    // File \\

    public void save() {

        if (!focusStyle())
            return;

        String message = infoManager.saveDocument(InfoSetting.INFO_SCHEMA_SHIP_STYLES, styleName)
                ? StyleBuilderSetting.STYLE_BUILDER_MESSAGE_SAVED
                : StyleBuilderSetting.STYLE_BUILDER_MESSAGE_SAVE_FAILED;

        setStatusMessage(message + styleName);
    }

    public void revert() {

        if (!focusStyle())
            return;

        infoManager.revertDocument(InfoSetting.INFO_SCHEMA_SHIP_STYLES, styleName);
        setStatusMessage(StyleBuilderSetting.STYLE_BUILDER_MESSAGE_REVERTED + styleName);
    }

    // Labels \\

    private static String toSlotLabel(ShipStyleSlot slot) {
        return LabelUtility.toWords(slot.getKey());
    }

    private String toFillLabel(ShipStyleSlot slot) {

        String texture = read(slot);

        return texture == null
                ? StyleBuilderSetting.STYLE_BUILDER_AS_BUILT
                : texture.substring(texture.lastIndexOf(ShaderSetting.TEXTURE_TILE_NAME_SEPARATOR) + 1);
    }

    // Status \\

    private void setStatusMessage(String message) {

        this.statusMessage = message;
        editorMessageManager.report(message);
        this.revision++;
    }

    private void notifyChanged() {
        this.revision++;
    }

    // Accessible \\

    public String getStyleName() {
        return styleName;
    }

    public ShipStyleSlot getSlot() {

        for (int i = 0; i < ShipStyleSlot.VALUES.length; i++)
            if (ShipStyleSlot.VALUES[i].name().equals(layerKey))
                return ShipStyleSlot.VALUES[i];

        return null;
    }

    public String describeLayer() {

        ShipStyleSlot slot = getSlot();

        return slot == null ? StyleBuilderSetting.STYLE_BUILDER_LABEL_HULL : toLayerLabel(slot);
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public int getRevision() {
        return revision;
    }
}
