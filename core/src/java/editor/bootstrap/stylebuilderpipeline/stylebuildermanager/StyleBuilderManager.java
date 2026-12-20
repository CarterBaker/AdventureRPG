package editor.bootstrap.stylebuilderpipeline.stylebuildermanager;

import java.util.Objects;

import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.shipwrightpipeline.shipstyle.ShipStyleSlot;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.propertiespipeline.util.PaletteRowUtility;
import editor.runtime.EditorSetting;
import editor.runtime.characterview.panel.CharacterViewRowStruct;
import editor.runtime.label.LabelUtility;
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

    // Choice
    private String styleName;
    private String layerKey;

    // Scratch
    private ObjectOpenHashSet<String> materialScratch;

    // Status
    private String statusMessage;
    private int revision;

    // Base \\

    @Override
    protected void create() {

        // Choice
        this.layerKey = EditorSetting.STYLE_BUILDER_LAYER_HULL;

        // Scratch
        this.materialScratch = new ObjectOpenHashSet<>();

        // Status
        this.statusMessage = "";
    }

    @Override
    protected void get() {
        this.infoManager = get(InfoManager.class);
        this.textureManager = get(TextureManager.class);
    }

    @Override
    protected void awake() {
        infoManager.addSelectionListener(
                InfoSetting.INFO_SCHEMA_SHIP_STYLES, entry -> applySelection(entry.getEntryName()));
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_SHIP_STYLES, this::applyChange);
        infoManager.addDeleteListener(InfoSetting.INFO_SCHEMA_SHIP_STYLES, this::applyDelete);
    }

    // Selection \\

    // A style picked in the Palette tab, opened in the Hierarchy and the Info Panel alike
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

    private void applyChange(InfoEntryStruct entry) {
        if (entry.getEntryName().equals(styleName))
            notifyChanged();
    }

    private void applyDelete(InfoEntryStruct entry) {

        if (!entry.getEntryName().equals(styleName))
            return;

        this.styleName = null;
        notifyChanged();
    }

    // The slot or the Hull picked in the Layers tab
    public void selectLayer(String selectedKey) {

        if (selectedKey.equals(layerKey))
            return;

        this.layerKey = selectedKey;
        this.statusMessage = "";
        notifyChanged();
    }

    // The style opened in the Hierarchy so the Info Panel's own New and Duplicate act on it — false with none
    public boolean focusStyle() {

        if (styleName == null) {
            setStatusMessage(EditorSetting.STYLE_BUILDER_MESSAGE_NONE);
            return false;
        }

        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_SHIP_STYLES, styleName, styleName);
        return true;
    }

    // Layers \\

    // The Hull holding its four bands from the keel up, then every other slot, each labelled with what paints it
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {

        LayerNodeStruct hull = new LayerNodeStruct(EditorSetting.STYLE_BUILDER_LAYER_HULL,
                EditorSetting.STYLE_BUILDER_LABEL_HULL, holdsBand());

        markChosen(hull, EditorSetting.STYLE_BUILDER_LAYER_HULL);
        roots.add(hull);

        for (int i = 0; i < ShipStyleSlot.VALUES.length; i++) {

            ShipStyleSlot slot = ShipStyleSlot.VALUES[i];
            LayerNodeStruct layer = new LayerNodeStruct(slot.name(), toLayerLabel(slot), slot.name().equals(layerKey));

            if (slot.isHullBand())
                hull.addChild(layer);
            else
                roots.add(layer);
        }
    }

    private void markChosen(LayerNodeStruct layer, String key) {
        if (key.equals(layerKey))
            layer.markChosen();
    }

    private boolean holdsBand() {

        ShipStyleSlot slot = getSlot();

        return slot == null || slot.isHullBand();
    }

    private String toLayerLabel(ShipStyleSlot slot) {
        return toSlotLabel(slot) + EditorSetting.STYLE_BUILDER_LABEL_SEPARATOR + toFillLabel(slot);
    }

    // Palette \\

    // Every style, then the slot picked with the choice to leave it as built
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(EditorSetting.STYLE_BUILDER_PALETTE_STYLES));

        PaletteRowUtility.addEntryRows(
                infoManager, rows, InfoSetting.INFO_SCHEMA_SHIP_STYLES,
                EditorSetting.STYLE_BUILDER_ROW_STYLE, styleName);

        ShipStyleSlot slot = getSlot();

        if (styleName == null || slot == null)
            return;

        rows.add(CharacterViewRowStruct.header(toSlotLabel(slot)));
        rows.add(CharacterViewRowStruct.item(
                EditorSetting.STYLE_BUILDER_ROW_AS_BUILT, EditorSetting.STYLE_BUILDER_AS_BUILT, read(slot) == null));
    }

    // A Palette row chosen: a style to work on, or the slot picked left as built
    public void choosePaletteRow(String rowKey) {

        if (rowKey.startsWith(EditorSetting.STYLE_BUILDER_ROW_STYLE)) {
            selectStyle(rowKey.substring(EditorSetting.STYLE_BUILDER_ROW_STYLE.length()));
            return;
        }

        ShipStyleSlot slot = getSlot();

        if (slot != null && read(slot) != null)
            edit(slot, null);
    }

    // Drop \\

    // A material let go over the builder fills the slot picked; false when there is no slot or it is no game texture
    public boolean dropMaterial(String materialName) {

        ShipStyleSlot slot = getSlot();

        if (styleName == null || slot == null) {
            setStatusMessage(EditorSetting.STYLE_BUILDER_MESSAGE_PICK_SLOT);
            return false;
        }

        if (!textureManager.hasTexture(materialName)) {
            setStatusMessage(EditorSetting.STYLE_BUILDER_MESSAGE_NOT_TEXTURE);
            return false;
        }

        edit(slot, materialName);

        return true;
    }

    // Entry \\

    // The texture a style paints a slot with, null while the slot is left as built or there is no entry
    String read(ShipStyleSlot slot) {

        InfoEntryStruct entry = findEntry();

        if (entry == null || !ArpgUtility.hasString(entry.getArpg(), slot.getKey()))
            return null;

        String texture = entry.getArpg().get(slot.getKey()).getAsString();

        return texture.isEmpty() ? null : texture;
    }

    // A slot painted with a texture, or left as built for none, through the Info Panel's own edit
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

    // How many different textures the style paints its slots with
    public int countMaterials() {

        InfoEntryStruct entry = findEntry();

        materialScratch.clear();

        if (entry == null)
            return 0;

        ArpgObjectStruct styleArpg = entry.getArpg();

        for (int i = 0; i < ShipStyleSlot.VALUES.length; i++) {

            String key = ShipStyleSlot.VALUES[i].getKey();

            if (ArpgUtility.hasString(styleArpg, key) && !styleArpg.get(key).getAsString().isEmpty())
                materialScratch.add(styleArpg.get(key).getAsString());
        }

        return materialScratch.size();
    }

    // The texture a slot shows in: the style's, or the one it is built with
    public String resolveTexture(ShipStyleSlot slot) {

        String texture = read(slot);

        return texture != null && textureManager.hasTexture(texture) ? texture : slot.getAsBuiltTexture();
    }

    // File \\

    public void save() {

        if (!focusStyle())
            return;

        String message = infoManager.saveDocument(InfoSetting.INFO_SCHEMA_SHIP_STYLES, styleName)
                ? EditorSetting.STYLE_BUILDER_MESSAGE_SAVED
                : EditorSetting.STYLE_BUILDER_MESSAGE_SAVE_FAILED;

        setStatusMessage(message + styleName);
    }

    public void revert() {

        if (!focusStyle())
            return;

        infoManager.revertDocument(InfoSetting.INFO_SCHEMA_SHIP_STYLES, styleName);
        setStatusMessage(EditorSetting.STYLE_BUILDER_MESSAGE_REVERTED + styleName);
    }

    // Labels \\

    private static String toSlotLabel(ShipStyleSlot slot) {
        return LabelUtility.toWords(slot.getKey());
    }

    // What paints a slot read as the texture's name, or that it is left as built
    private String toFillLabel(ShipStyleSlot slot) {

        String texture = read(slot);

        return texture == null
                ? EditorSetting.STYLE_BUILDER_AS_BUILT
                : texture.substring(texture.lastIndexOf(ShaderSetting.TEXTURE_TILE_NAME_SEPARATOR) + 1);
    }

    // Status \\

    private void setStatusMessage(String message) {
        this.statusMessage = message;
        this.revision++;
    }

    private void notifyChanged() {
        this.revision++;
    }

    // Accessible \\

    // The style worked on, null before one is chosen
    public String getStyleName() {
        return styleName;
    }

    // The slot picked, null while the Hull is
    public ShipStyleSlot getSlot() {

        for (int i = 0; i < ShipStyleSlot.VALUES.length; i++)
            if (ShipStyleSlot.VALUES[i].name().equals(layerKey))
                return ShipStyleSlot.VALUES[i];

        return null;
    }

    // The layer picked read as words, with what paints it
    public String describeLayer() {

        ShipStyleSlot slot = getSlot();

        return slot == null ? EditorSetting.STYLE_BUILDER_LABEL_HULL : toLayerLabel(slot);
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public int getRevision() {
        return revision;
    }
}
