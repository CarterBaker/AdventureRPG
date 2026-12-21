package editor.bootstrap.materialspipeline.materialsmanager;

import java.io.File;

import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.materialspipeline.MaterialsSetting;
import editor.bootstrap.materialspipeline.materials.MaterialDocumentInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class MaterialRowBranch extends BranchPackage {

    /*
     * The Properties tab's rows for the material chosen. A texture of the game
     * lists itself, stepped through every material, and how a material is
     * made from it; a material of the workspace lists its base, the texture
     * or image each map is taken from, stepped through the base and every
     * material or chosen as an image file, and its parameters, each a slider
     * across its range. Every row steps,
     * cycles and takes a typed value through MaterialsManager, so the
     * viewer, the brush and the file all follow.
     */

    // Internal
    private MaterialsManager materialsManager;

    // Internal \\

    @Override
    protected void get() {
        this.materialsManager = get(MaterialsManager.class);
    }

    // Rows \\

    void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        MaterialDocumentInstance materialDocumentInstance = materialsManager.getChosenDocument();

        if (materialDocumentInstance == null) {
            buildTextureRows(rows, materialsManager.getSelectedMaterial());
            return;
        }

        rows.add(CharacterViewRowStruct.header(materialDocumentInstance.isDirty()
                ? materialDocumentInstance.getMaterialName() + CharacterEditorSetting.CHARACTER_VIEW_DIRTY_MARKER
                : materialDocumentInstance.getMaterialName()));
        rows.add(CharacterViewRowStruct.choice(
                MaterialsSetting.MATERIALS_KEY_BASE,
                MaterialsSetting.MATERIALS_LABEL_BASE,
                CharacterViewUtility.toResourceLabel(materialDocumentInstance.getBaseTexture())));
        rows.add(CharacterViewRowStruct.header(MaterialsSetting.MATERIALS_HEADER_MAPS));

        for (int m = 0; m < CharacterEditorSetting.CHARACTER_PAINT_MAP_LABELS.length; m++) {
            rows.add(CharacterViewRowStruct.choice(
                    CharacterViewUtility.toKey(MaterialsSetting.MATERIALS_KEY_MAP, m),
                    CharacterEditorSetting.CHARACTER_PAINT_MAP_LABELS[m],
                    toSourceLabel(materialDocumentInstance, m)));
            rows.add(CharacterViewRowStruct.action(
                    CharacterViewUtility.toKey(MaterialsSetting.MATERIALS_KEY_IMAGE, m),
                    MaterialsSetting.MATERIALS_LABEL_IMAGE_PREFIX + CharacterEditorSetting.CHARACTER_PAINT_MAP_LABELS[m]
                            + MaterialsSetting.MATERIALS_LABEL_IMAGE_SUFFIX));
        }

        rows.add(CharacterViewRowStruct.header(MaterialsSetting.MATERIALS_HEADER_PARAMETERS));

        for (int p = 0; p < MaterialsSetting.MATERIALS_PARAMETER_KEYS.length; p++)
            rows.add(CharacterViewRowStruct.ranged(
                    CharacterViewUtility.toKey(MaterialsSetting.MATERIALS_KEY_PARAMETER, p),
                    MaterialsSetting.MATERIALS_PARAMETER_LABELS[p],
                    CharacterViewUtility.formatNumber(materialDocumentInstance.getParameter(p)),
                    materialDocumentInstance.getParameter(p),
                    MaterialsSetting.MATERIALS_PARAMETER_MIN[p],
                    MaterialsSetting.MATERIALS_PARAMETER_MAX[p],
                    MaterialsSetting.MATERIALS_PARAMETER_STEP[p]));
    }

    private void buildTextureRows(ObjectArrayList<CharacterViewRowStruct> rows, String textureName) {

        rows.add(CharacterViewRowStruct.header(CharacterViewUtility.toResourceLabel(textureName)));
        rows.add(CharacterViewRowStruct.choice(
                MaterialsSetting.MATERIALS_KEY_MATERIAL,
                MaterialsSetting.MATERIALS_LABEL_MATERIAL,
                CharacterViewUtility.toResourceLabel(textureName)));
        rows.add(CharacterViewRowStruct.header(MaterialsSetting.MATERIALS_TEXT_NEW_HINT));
    }

    private String toSourceLabel(MaterialDocumentInstance materialDocumentInstance, int map) {

        if (materialDocumentInstance.hasMapImage(map))
            return FileUtility.getFileName(materialDocumentInstance.getMapImage(map));

        return materialDocumentInstance.getMapTexture(map).isEmpty()
                ? MaterialsSetting.MATERIALS_TEXT_FROM_BASE
                : CharacterViewUtility.toResourceLabel(materialDocumentInstance.getMapTexture(map));
    }

    // Step \\

    void step(String key, int steps) {

        MaterialDocumentInstance materialDocumentInstance = materialsManager.getChosenDocument();
        int parameter = resolveParameter(key);

        if (materialDocumentInstance == null || parameter == EngineSetting.INDEX_NOT_FOUND)
            return;

        materialsManager.setParameter(
                parameter,
                materialDocumentInstance.getParameter(parameter)
                + steps * MaterialsSetting.MATERIALS_PARAMETER_STEP[parameter],
                key);
    }

    void cycle(String key, int direction) {

        MaterialDocumentInstance materialDocumentInstance = materialsManager.getChosenDocument();
        int map = resolveMap(key);

        if (key.equals(MaterialsSetting.MATERIALS_KEY_MATERIAL))
            materialsManager.cycleMaterial(direction);
        else if (materialDocumentInstance != null && key.equals(MaterialsSetting.MATERIALS_KEY_BASE))
            materialsManager
                    .setBaseTexture(materialsManager
                    .stepMaterialName(materialDocumentInstance.getBaseTexture(), direction));
        else if (materialDocumentInstance != null && map != EngineSetting.INDEX_NOT_FOUND)
            materialsManager.setMapTexture(map, stepSource(materialDocumentInstance.getMapTexture(map), direction));
    }

    private String stepSource(String textureName, int direction) {

        String stepped = materialsManager.stepMaterialName(textureName, direction);

        if (textureName.isEmpty())
            return stepped;

        return stepped.equals(materialsManager.stepMaterialName("", direction)) ? "" : stepped;
    }

    // Values \\

    String getValueText(String key) {

        MaterialDocumentInstance materialDocumentInstance = materialsManager.getChosenDocument();
        int parameter = resolveParameter(key);
        int map = resolveMap(key);

        if (materialDocumentInstance == null)
            return materialsManager.getSelectedMaterial();

        if (parameter != EngineSetting.INDEX_NOT_FOUND)
            return CharacterViewUtility.formatNumber(materialDocumentInstance.getParameter(parameter));

        if (map != EngineSetting.INDEX_NOT_FOUND)
            return materialDocumentInstance.getMapTexture(map);

        return materialDocumentInstance.getBaseTexture();
    }

    boolean isValueValid(String key, String text) {

        if (resolveParameter(key) != EngineSetting.INDEX_NOT_FOUND)
            return CharacterViewUtility.isNumber(text);

        if (resolveMap(key) != EngineSetting.INDEX_NOT_FOUND && text.isEmpty())
            return true;

        return materialsManager.hasMaterial(text);
    }

    void setValue(String key, String text) {

        MaterialDocumentInstance materialDocumentInstance = materialsManager.getChosenDocument();
        int parameter = resolveParameter(key);
        int map = resolveMap(key);

        if (!isValueValid(key, text))
            return;

        if (materialDocumentInstance == null)
            materialsManager.selectMaterial(text);
        else if (parameter != EngineSetting.INDEX_NOT_FOUND)
            materialsManager.setParameter(parameter, CharacterViewUtility.parseNumber(text), null);
        else if (map != EngineSetting.INDEX_NOT_FOUND)
            materialsManager.setMapTexture(map, text);
        else
            materialsManager.setBaseTexture(text);
    }

    // Images \\

    void setImage(String key, File imageFile) {

        int map =
                resolveIndex(key, MaterialsSetting.MATERIALS_KEY_IMAGE,
                CharacterEditorSetting.CHARACTER_PAINT_MAP_LABELS.length);

        if (map != EngineSetting.INDEX_NOT_FOUND)
            materialsManager.setMapImage(map, imageFile);
    }

    // Keys \\

    private int resolveParameter(String key) {
        return resolveIndex(key, MaterialsSetting.MATERIALS_KEY_PARAMETER,
                MaterialsSetting.MATERIALS_PARAMETER_KEYS.length);
    }

    private int resolveMap(String key) {
        return resolveIndex(
                key,
                MaterialsSetting.MATERIALS_KEY_MAP,
                CharacterEditorSetting.CHARACTER_PAINT_MAP_LABELS.length);
    }

    private int resolveIndex(String key, String name, int count) {

        int index = CharacterViewUtility.getKeyName(key).equals(name)
                ? CharacterViewUtility.getKeyIndex(key)
                : EngineSetting.INDEX_NOT_FOUND;

        return index < count ? index : EngineSetting.INDEX_NOT_FOUND;
    }
}
