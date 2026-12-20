package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.util.function.Consumer;

import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedDetail;
import editor.bootstrap.charactereditorpipeline.characterdocument.CharacterDocumentInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterEditorColor;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.runtime.characterview.util.CharacterViewUtility;
import editor.runtime.EditorSetting;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.arpg.ArpgValueStruct;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterEditBranch extends BranchPackage {

    /*
     * Performs every change the character editor makes to a race, each
     * through InfoManager so the Info Panel, the preview and every tab see
     * it at once. Edits write only the fields they change and keep every
     * other field and its order. A palette emptied of its last tone is
     * removed, so the race falls back to its default color.
     */

    // Internal
    private InfoManager infoManager;

    // Base \\

    @Override
    protected void get() {
        this.infoManager = get(InfoManager.class);
    }

    // Race \\

    // A workspace model is no race, so it takes no race edit: its race is chosen when it is imported
    private void edit(CharacterDocumentInstance document, Consumer<ArpgObjectStruct> editor) {

        if (document.isModel())
            return;

        infoManager.editEntry(
                InfoSetting.INFO_SCHEMA_RACES,
                document.getRaceName(),
                document.getRaceName(),
                editor);
    }

    private void editAppearance(CharacterDocumentInstance document, Consumer<ArpgObjectStruct> editor) {
        edit(document, race -> editor.accept(
                CharacterViewUtility.requireObject(race, EditorSetting.CHARACTER_EDITOR_FIELD_APPEARANCE)));
    }

    private void editAnchor(CharacterDocumentInstance document, int anchorIndex, Consumer<ArpgObjectStruct> editor) {
        edit(document, race -> editor.accept(CharacterViewUtility
                .requireArray(race, EditorSetting.CHARACTER_EDITOR_FIELD_EQUIPMENT)
                .get(anchorIndex)
                .getAsObject()));
    }

    // A copy of every field, in order, as a new race beside the source
    void copyTemplate(ArpgObjectStruct sourceArpg, String raceName) {
        infoManager.createDocument(InfoSetting.INFO_SCHEMA_RACES, raceName, root -> {

            ObjectArrayList<String> defaultKeys = new ObjectArrayList<>(root.keySet());

            for (int i = 0; i < defaultKeys.size(); i++)
                root.remove(defaultKeys.get(i));

            for (String key : sourceArpg.keySet())
                root.add(key, sourceArpg.get(key).deepCopy());
        });
    }

    // Features \\

    // The feature a gender wears in a slot, none for APPEARANCE_FEATURE_NONE, or its own removed for null so it wears
    // the race's default
    void setFeature(
            CharacterDocumentInstance document,
            String genderName,
            FeatureSlot featureSlot,
            String featureName) {

        edit(document, race -> {

            ArpgObjectStruct features = CharacterViewUtility.requireObject(
                    CharacterViewUtility.requireObject(
                            CharacterViewUtility.requireObject(race, EditorSetting.CHARACTER_EDITOR_FIELD_GENDERS),
                            genderName),
                    EditorSetting.CHARACTER_EDITOR_FIELD_FEATURES);
            String slotKey = ArpgUtility.toEnumName(featureSlot);

            if (featureName == null)
                features.remove(slotKey);
            else
                features.addProperty(slotKey, featureName);

            removeFeatureVariant(race, genderName, slotKey);
        });
    }

    // The variant a gender starts the feature in a slot in, null for the feature's own default
    void setFeatureVariant(
            CharacterDocumentInstance document,
            String genderName,
            FeatureSlot featureSlot,
            String variantName) {

        edit(document, race -> {

            String slotKey = ArpgUtility.toEnumName(featureSlot);

            if (variantName == null) {
                removeFeatureVariant(race, genderName, slotKey);
                return;
            }

            CharacterViewUtility.requireObject(
                            CharacterViewUtility.requireObject(
                                    CharacterViewUtility.requireObject(
                                            race, EditorSetting.CHARACTER_EDITOR_FIELD_GENDERS),
                                    genderName),
                            EditorSetting.CHARACTER_EDITOR_FIELD_FEATURE_VARIANTS)
                    .addProperty(slotKey, variantName);
        });
    }

    // A gender's own variant for a slot let go, the block with it once empty
    private void removeFeatureVariant(ArpgObjectStruct race, String genderName, String slotKey) {

        ArpgObjectStruct gender = CharacterViewUtility.findObject(
                CharacterViewUtility.findObject(race, EditorSetting.CHARACTER_EDITOR_FIELD_GENDERS),
                genderName);
        ArpgObjectStruct variants = CharacterViewUtility.findObject(
                gender, EditorSetting.CHARACTER_EDITOR_FIELD_FEATURE_VARIANTS);

        if (variants == null)
            return;

        variants.remove(slotKey);

        if (variants.size() == 0)
            gender.remove(EditorSetting.CHARACTER_EDITOR_FIELD_FEATURE_VARIANTS);
    }

    // Shapes \\

    // The value a gender's preset starts a shape slider at
    void setGenderShape(CharacterDocumentInstance document, String genderName, String shapeName, float value) {
        edit(document, race -> CharacterViewUtility.requireObject(
                        CharacterViewUtility.requireObject(
                                CharacterViewUtility.requireObject(race, EditorSetting.CHARACTER_EDITOR_FIELD_GENDERS),
                                genderName),
                        EditorSetting.CHARACTER_EDITOR_FIELD_SHAPES)
                .addProperty(shapeName, value));
    }

    // One field of a slider in the race's "sliders", the entry made the first time it is given one
    void setSliderField(CharacterDocumentInstance document, String sliderName, String field, float value) {
        editAppearance(document, appearance -> CharacterViewUtility.requireObject(
                        CharacterViewUtility.requireObject(appearance, EditorSetting.CHARACTER_EDITOR_FIELD_SLIDERS),
                        sliderName)
                .addProperty(field, value));
    }

    // Whether the player's creator and NPC variation offer a slider
    void setSliderPlayer(CharacterDocumentInstance document, String sliderName, boolean player) {
        editAppearance(document, appearance -> CharacterViewUtility.requireObject(
                        CharacterViewUtility.requireObject(appearance, EditorSetting.CHARACTER_EDITOR_FIELD_SLIDERS),
                        sliderName)
                .addProperty(EditorSetting.CHARACTER_EDITOR_FIELD_PLAYER, player));
    }

    // Whether the player's creator offers a color, detail, overlay or feature, under its kind's block of "player"
    void setOffered(CharacterDocumentInstance document, String flagBlock, String memberName, boolean offered) {
        editAppearance(document, appearance -> CharacterViewUtility.requireObject(
                        CharacterViewUtility.requireObject(appearance, EditorSetting.CHARACTER_EDITOR_FIELD_PLAYER),
                        flagBlock)
                .addProperty(memberName, offered));
    }

    // Whether the game's creator offers the race at all
    void setPlayable(CharacterDocumentInstance document, boolean playable) {
        edit(document, race -> race.addProperty(EditorSetting.CHARACTER_EDITOR_FIELD_PLAYABLE, playable));
    }

    // The range a gender's player may slide a slider across, within the slider's own
    void setGenderRange(
            CharacterDocumentInstance document,
            String genderName,
            String shapeName,
            float min,
            float max) {
        edit(document, race -> {

            ArpgObjectStruct rangeArpg = new ArpgObjectStruct();

            rangeArpg.addProperty(EditorSetting.CHARACTER_EDITOR_FIELD_MIN, min);
            rangeArpg.addProperty(EditorSetting.CHARACTER_EDITOR_FIELD_MAX, max);
            ArpgObjectStruct genders = CharacterViewUtility.requireObject(
                    race, EditorSetting.CHARACTER_EDITOR_FIELD_GENDERS);

            CharacterViewUtility.requireObject(
                            CharacterViewUtility.requireObject(genders, genderName),
                            EditorSetting.CHARACTER_EDITOR_FIELD_RANGES)
                    .add(shapeName, rangeArpg);
        });
    }

    // Overlays \\

    // The style an overlay starts in on a gender's model
    void setOverlayDefault(
            CharacterDocumentInstance document,
            String genderName,
            String overlayName,
            String styleName) {
        edit(document, race -> CharacterViewUtility.requireObject(
                        CharacterViewUtility.requireObject(
                                CharacterViewUtility.requireObject(
                                        CharacterViewUtility.requireObject(
                                                race, EditorSetting.CHARACTER_EDITOR_FIELD_GENDERS),
                                        genderName),
                                EditorSetting.CHARACTER_EDITOR_FIELD_OVERLAYS),
                        overlayName)
                .addProperty(EditorSetting.CHARACTER_EDITOR_FIELD_DEFAULT, styleName));
    }

    // Colors \\

    void setColorChannel(CharacterDocumentInstance document, CharacterEditorColor color, int channel, float value) {
        editAppearance(document, appearance -> CharacterViewUtility.setArrayComponent(
                CharacterViewUtility.requireObject(appearance, EditorSetting.CHARACTER_EDITOR_FIELD_COLORS),
                color.getField(),
                channel,
                value,
                EditorSetting.CHARACTER_EDITOR_COLOR_DEFAULT));
    }

    void setToneChannel(
            CharacterDocumentInstance document,
            CharacterEditorColor color,
            int toneIndex,
            int channel,
            float value) {

        editAppearance(document, appearance -> appearance
                .getAsObject(EditorSetting.CHARACTER_EDITOR_FIELD_PALETTES)
                .getAsArray(color.getField())
                .get(toneIndex)
                .getAsArray()
                .set(channel, new ArpgValueStruct(CharacterViewUtility.round(value))));
    }

    void addTone(CharacterDocumentInstance document, CharacterEditorColor color, float r, float g, float b) {
        editAppearance(document, appearance -> CharacterViewUtility
                .requireArray(
                        CharacterViewUtility.requireObject(appearance, EditorSetting.CHARACTER_EDITOR_FIELD_PALETTES),
                        color.getField())
                .add(CharacterViewUtility.toArray(r, g, b)));
    }

    void removeTone(CharacterDocumentInstance document, CharacterEditorColor color, int toneIndex) {
        editAppearance(document, appearance -> {

            ArpgObjectStruct palettes = appearance.getAsObject(EditorSetting.CHARACTER_EDITOR_FIELD_PALETTES);
            ArpgArrayStruct palette = palettes.getAsArray(color.getField());
            palette.remove(toneIndex);

            if (palette.isEmpty())
                palettes.remove(color.getField());

            if (palettes.size() == 0)
                appearance.remove(EditorSetting.CHARACTER_EDITOR_FIELD_PALETTES);
        });
    }

    // Details \\

    void setDetail(CharacterDocumentInstance document, SkinnedDetail skinnedDetail, float value) {
        editAppearance(document, appearance -> CharacterViewUtility
                .requireObject(appearance, EditorSetting.CHARACTER_EDITOR_FIELD_DETAILS)
                .addProperty(ArpgUtility.toEnumName(skinnedDetail), CharacterViewUtility.round(value)));
    }

    // Build \\

    void setBuildFactor(CharacterDocumentInstance document, String factorField, float value) {
        editAppearance(document, appearance -> CharacterViewUtility
                .requireObject(appearance, EditorSetting.CHARACTER_EDITOR_FIELD_BUILD)
                .addProperty(factorField, CharacterViewUtility.round(value)));
    }

    void setGirth(CharacterDocumentInstance document, String boneName, float value) {
        editAppearance(document, appearance -> CharacterViewUtility
                .requireObject(
                        CharacterViewUtility.requireObject(appearance, EditorSetting.CHARACTER_EDITOR_FIELD_BUILD),
                        EditorSetting.CHARACTER_EDITOR_FIELD_BONES)
                .addProperty(boneName, CharacterViewUtility.round(value)));
    }

    // Equipment \\

    void setAnchorComponent(
            CharacterDocumentInstance document,
            int anchorIndex,
            String vectorField,
            int axis,
            float value,
            float defaultValue) {

        editAnchor(document, anchorIndex, anchor -> CharacterViewUtility.setArrayComponent(
                anchor, vectorField, axis, value, defaultValue));
    }

    void setAnchorSlot(CharacterDocumentInstance document, int anchorIndex, EquipmentSlot equipmentSlot) {
        editAnchor(document, anchorIndex, anchor -> anchor.addProperty(
                EditorSetting.CHARACTER_EDITOR_FIELD_SLOT,
                ArpgUtility.toEnumName(equipmentSlot)));
    }

    void setAnchorBone(CharacterDocumentInstance document, int anchorIndex, String boneName) {
        editAnchor(document, anchorIndex, anchor -> anchor.addProperty(
                EditorSetting.CHARACTER_EDITOR_FIELD_BONE,
                boneName));
    }

    // A held anchor says so; one that is not leaves the field out, as the default
    void setAnchorHold(CharacterDocumentInstance document, int anchorIndex, boolean hold) {
        editAnchor(document, anchorIndex, anchor -> {

            if (hold)
                anchor.addProperty(EditorSetting.CHARACTER_EDITOR_FIELD_HOLD, true);
            else
                anchor.remove(EditorSetting.CHARACTER_EDITOR_FIELD_HOLD);
        });
    }

    void addAnchor(CharacterDocumentInstance document, ArpgObjectStruct anchorArpg) {
        edit(document, race -> CharacterViewUtility
                .requireArray(race, EditorSetting.CHARACTER_EDITOR_FIELD_EQUIPMENT)
                .add(anchorArpg));
    }

    void removeAnchor(CharacterDocumentInstance document, int anchorIndex) {
        edit(document, race -> CharacterViewUtility
                .requireArray(race, EditorSetting.CHARACTER_EDITOR_FIELD_EQUIPMENT)
                .remove(anchorIndex));
    }
}
