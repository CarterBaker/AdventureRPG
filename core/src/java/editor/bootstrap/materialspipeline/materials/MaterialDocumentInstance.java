package editor.bootstrap.materialspipeline.materials;

import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.materialspipeline.MaterialsSetting;
import engine.root.InstancePackage;

public class MaterialDocumentInstance extends InstancePackage {

    /*
     * One material of the workspace, as a texturing tool's material is a set
     * of channel maps and the parameters its surface shader takes: the
     * texture it is made from, the texture or the image each of its maps is
     * taken from instead (neither for the base's own; an image wins over a
     * texture), and its parameters, one per MATERIALS_PARAMETER_KEYS entry.
     * Dirty from its first change until it is saved or read again.
     */

    // Identity
    private String materialName;

    // Maps
    private String baseTexture;
    private String[] mapTextures;
    private String[] mapImages;

    // Parameters
    private float[] parameters;

    // State
    private boolean dirty;

    // Internal \\

    @Override
    protected void create() {

        // Maps
        this.mapTextures = new String[CharacterEditorSetting.CHARACTER_PAINT_MAP_LABELS.length];
        this.mapImages = new String[CharacterEditorSetting.CHARACTER_PAINT_MAP_LABELS.length];

        // Parameters
        this.parameters = new float[MaterialsSetting.MATERIALS_PARAMETER_DEFAULT.length];
    }

    // Constructor \\

    public void constructor(String materialName, String baseTexture) {

        // Identity
        this.materialName = materialName;

        // Maps
        this.baseTexture = baseTexture;

        for (int i = 0; i < mapTextures.length; i++) {
            mapTextures[i] = "";
            mapImages[i] = "";
        }

        // Parameters
        System.arraycopy(MaterialsSetting.MATERIALS_PARAMETER_DEFAULT, 0, parameters, 0, parameters.length);
    }

    // Maps \\

    public void setBaseTexture(String baseTexture) {

        this.baseTexture = baseTexture;
        this.dirty = true;
    }

    public void setMapTexture(int map, String textureName) {

        mapTextures[map] = textureName;
        mapImages[map] = "";
        this.dirty = true;
    }

    public void setMapImage(int map, String imagePath) {

        mapTextures[map] = "";
        mapImages[map] = imagePath;
        this.dirty = true;
    }

    public String resolveMapTexture(int map) {
        return mapTextures[map].isEmpty() ? baseTexture : mapTextures[map];
    }

    // Parameters \\

    public void setParameter(int parameter, float value) {

        parameters[parameter] = Math.clamp(
                value,
                MaterialsSetting.MATERIALS_PARAMETER_MIN[parameter],
                MaterialsSetting.MATERIALS_PARAMETER_MAX[parameter]);
        this.dirty = true;
    }

    // History \\

    public void copyFrom(MaterialDocumentInstance otherMaterialDocumentInstance) {

        this.baseTexture = otherMaterialDocumentInstance.baseTexture;
        System.arraycopy(otherMaterialDocumentInstance.mapTextures, 0, mapTextures, 0, mapTextures.length);
        System.arraycopy(otherMaterialDocumentInstance.mapImages, 0, mapImages, 0, mapImages.length);
        System.arraycopy(otherMaterialDocumentInstance.parameters, 0, parameters, 0, parameters.length);
        this.dirty = true;
    }

    public MaterialDocumentInstance copy() {

        MaterialDocumentInstance copyMaterialDocumentInstance = create(MaterialDocumentInstance.class);

        copyMaterialDocumentInstance.constructor(materialName, baseTexture);
        copyMaterialDocumentInstance.copyFrom(this);

        return copyMaterialDocumentInstance;
    }

    // State \\

    public void markSaved() {
        this.dirty = false;
    }

    // Accessible \\

    public String getMaterialName() {
        return materialName;
    }

    public String getBaseTexture() {
        return baseTexture;
    }

    public String getMapTexture(int map) {
        return mapTextures[map];
    }

    public String getMapImage(int map) {
        return mapImages[map];
    }

    public boolean hasMapImage(int map) {
        return !mapImages[map].isEmpty();
    }

    public float getParameter(int parameter) {
        return parameters[parameter];
    }

    public boolean isDirty() {
        return dirty;
    }
}
