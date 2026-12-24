package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.util.function.Consumer;

import application.bootstrap.entitypipeline.feature.FeatureSlot;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.characterdocument.CharacterDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorColorStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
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

    // Internal \\

    @Override
    protected void get() {
        this.infoManager = get(InfoManager.class);
    }

    // Race \\

    private void edit(CharacterDocumentInstance characterDocumentInstance, Consumer<ArpgObjectStruct> editor) {

        if (characterDocumentInstance.isModel())
            return;

        infoManager.editEntry(
                InfoSetting.INFO_SCHEMA_RACES,
                characterDocumentInstance.getRaceName(),
                characterDocumentInstance.getRaceName(),
                editor);
    }

    private void editAppearance(
            CharacterDocumentInstance characterDocumentInstance,
            Consumer<ArpgObjectStruct> editor) {
        edit(characterDocumentInstance, race -> editor.accept(
                CharacterViewUtility.requireObject(race, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_APPEARANCE)));
    }

    private void editAnchor(
            CharacterDocumentInstance characterDocumentInstance,
            int anchorIndex,
            Consumer<ArpgObjectStruct> editor) {
        edit(characterDocumentInstance, race -> editor.accept(CharacterViewUtility.findAnchor(
                CharacterViewUtility.requireArray(race, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_EQUIPMENT),
                anchorIndex)));
    }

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

    void setFeature(
            CharacterDocumentInstance characterDocumentInstance,
            String genderName,
            FeatureSlot featureSlot,
            String featureName) {
        edit(characterDocumentInstance, race -> {

            ArpgObjectStruct features = CharacterViewUtility.requireObject(
                    CharacterViewUtility.requireObject(
                            CharacterViewUtility.requireObject(
                                    race, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_GENDERS),
                            genderName),
                    CharacterEditorSetting.CHARACTER_EDITOR_FIELD_FEATURES);
            String slotKey = ArpgUtility.toEnumName(featureSlot);

            if (featureName == null)
                features.remove(slotKey);
            else
                features.addProperty(slotKey, featureName);

            removeFeatureVariant(race, genderName, slotKey);
        });
    }

    void setFeatureVariant(
            CharacterDocumentInstance characterDocumentInstance,
            String genderName,
            FeatureSlot featureSlot,
            String variantName) {
        edit(characterDocumentInstance, race -> {

            String slotKey = ArpgUtility.toEnumName(featureSlot);

            if (variantName == null) {
                removeFeatureVariant(race, genderName, slotKey);
                return;
            }

            CharacterViewUtility.requireObject(
                            CharacterViewUtility.requireObject(
                                    CharacterViewUtility.requireObject(
                                            race, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_GENDERS),
                                    genderName),
                            CharacterEditorSetting.CHARACTER_EDITOR_FIELD_FEATURE_VARIANTS)
                    .addProperty(slotKey, variantName);
        });
    }

    private void removeFeatureVariant(ArpgObjectStruct race, String genderName, String slotKey) {

        ArpgObjectStruct gender = CharacterViewUtility.findObject(
                CharacterViewUtility.findObject(race, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_GENDERS),
                genderName);
        ArpgObjectStruct variants = CharacterViewUtility.findObject(
                gender, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_FEATURE_VARIANTS);

        if (variants == null)
            return;

        variants.remove(slotKey);

        if (variants.size() == 0)
            gender.remove(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_FEATURE_VARIANTS);
    }

    // Shapes \\

    void setGenderShape(
            CharacterDocumentInstance characterDocumentInstance,
            String genderName,
            String shapeName,
            float value) {
        edit(
                characterDocumentInstance,
                race -> CharacterViewUtility.requireObject(
                        CharacterViewUtility.requireObject(
                                CharacterViewUtility.requireObject(
                                        race, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_GENDERS),
                                genderName),
                        CharacterEditorSetting.CHARACTER_EDITOR_FIELD_SHAPES).addProperty(shapeName, value));
    }

    void setSliderField(
            CharacterDocumentInstance characterDocumentInstance,
            String sliderName,
            String field,
            float value) {
        editAppearance(
                characterDocumentInstance,
                appearance -> CharacterViewUtility.requireObject(
                        CharacterViewUtility.requireObject(
                                appearance, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_SLIDERS),
                        sliderName).addProperty(field, value));
    }

    void setSliderPlayer(CharacterDocumentInstance characterDocumentInstance, String sliderName, boolean player) {
        editAppearance(
                characterDocumentInstance,
                appearance -> CharacterViewUtility.requireObject(
                        CharacterViewUtility.requireObject(
                                appearance, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_SLIDERS),
                        sliderName).addProperty(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_PLAYER, player));
    }

    void setOffered(
            CharacterDocumentInstance characterDocumentInstance,
            String flagBlock,
            String memberName,
            boolean offered) {
        editAppearance(
                characterDocumentInstance,
                appearance -> CharacterViewUtility.requireObject(
                        CharacterViewUtility.requireObject(
                                appearance, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_PLAYER),
                        flagBlock).addProperty(memberName, offered));
    }

    void setPlayable(CharacterDocumentInstance characterDocumentInstance, boolean playable) {
        edit(
                characterDocumentInstance,
                race -> race.addProperty(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_PLAYABLE, playable));
    }

    void setGenderRange(
            CharacterDocumentInstance characterDocumentInstance,
            String genderName,
            String shapeName,
            float min,
            float max) {
        edit(characterDocumentInstance, race -> {

            ArpgObjectStruct rangeArpg = new ArpgObjectStruct();

            rangeArpg.addProperty(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_MIN, min);
            rangeArpg.addProperty(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_MAX, max);

            ArpgObjectStruct genders = CharacterViewUtility.requireObject(
                    race, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_GENDERS);

            CharacterViewUtility.requireObject(
                            CharacterViewUtility.requireObject(genders, genderName),
                            CharacterEditorSetting.CHARACTER_EDITOR_FIELD_RANGES)
                    .add(shapeName, rangeArpg);
        });
    }

    // Overlays \\

    void setOverlayDefault(
            CharacterDocumentInstance characterDocumentInstance,
            String genderName,
            String overlayName,
            String styleName) {
        edit(characterDocumentInstance, race -> CharacterViewUtility.requireObject(
                        CharacterViewUtility.requireObject(
                                CharacterViewUtility.requireObject(
                                        CharacterViewUtility.requireObject(
                                                race, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_GENDERS),
                                        genderName),
                                CharacterEditorSetting.CHARACTER_EDITOR_FIELD_OVERLAYS),
                        overlayName)
                .addProperty(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_DEFAULT, styleName));
    }

    // Colors \\

    void setColorChannel(
            CharacterDocumentInstance characterDocumentInstance,
            CharacterEditorColorStruct characterEditorColorStruct,
            int channel,
            float value) {
        editAppearance(characterDocumentInstance, appearance -> CharacterViewUtility.setArrayComponent(
                CharacterViewUtility.requireObject(
                        CharacterViewUtility.requireObject(
                                appearance, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_COLORS),
                        characterEditorColorStruct.getField()),
                CharacterEditorSetting.CHARACTER_EDITOR_FIELD_DEFAULT,
                channel,
                value,
                CharacterEditorSetting.CHARACTER_EDITOR_COLOR_DEFAULT));
    }

    void setToneChannel(
            CharacterDocumentInstance characterDocumentInstance,
            CharacterEditorColorStruct characterEditorColorStruct,
            int toneIndex,
            int channel,
            float value) {
        editAppearance(characterDocumentInstance, appearance -> appearance
                .getAsObject(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_PALETTES)
                .getAsArray(characterEditorColorStruct.getField())
                .get(toneIndex)
                .getAsArray()
                .set(channel, new ArpgValueStruct(CharacterViewUtility.round(value))));
    }

    void addTone(
            CharacterDocumentInstance characterDocumentInstance,
            CharacterEditorColorStruct characterEditorColorStruct,
            float r,
            float g,
            float b) {
        editAppearance(
                characterDocumentInstance,
                appearance -> CharacterViewUtility.requireArray(
                        CharacterViewUtility.requireObject(
                                appearance, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_PALETTES),
                        characterEditorColorStruct.getField()).add(CharacterViewUtility.toArray(r, g, b)));
    }

    void removeTone(
            CharacterDocumentInstance characterDocumentInstance,
            CharacterEditorColorStruct characterEditorColorStruct,
            int toneIndex) {
        editAppearance(characterDocumentInstance, appearance -> {

            ArpgObjectStruct palettes = appearance.getAsObject(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_PALETTES);
            ArpgArrayStruct palette = palettes.getAsArray(characterEditorColorStruct.getField());

            palette.remove(toneIndex);

            if (palette.isEmpty())
                palettes.remove(characterEditorColorStruct.getField());

            if (palettes.size() == 0)
                appearance.remove(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_PALETTES);
        });
    }

    // Details \\

    void setDetail(CharacterDocumentInstance characterDocumentInstance, String detailName, float value) {
        editAppearance(characterDocumentInstance, appearance -> CharacterViewUtility.requireObject(
                CharacterViewUtility.requireObject(appearance, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_DETAILS),
                detailName).addProperty(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_DEFAULT,
                        CharacterViewUtility.round(value)));
    }

    // Body Build \\

    void setBuildFactor(CharacterDocumentInstance characterDocumentInstance, String factorField, float value) {
        editAppearance(characterDocumentInstance, appearance -> CharacterViewUtility
                .requireObject(appearance, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_BUILD)
                .addProperty(factorField, CharacterViewUtility.round(value)));
    }

    void setGirth(CharacterDocumentInstance characterDocumentInstance, String boneName, float value) {
        editAppearance(
                characterDocumentInstance,
                appearance -> CharacterViewUtility.requireObject(
                        CharacterViewUtility.requireObject(
                                appearance, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_BUILD),
                        CharacterEditorSetting.CHARACTER_EDITOR_FIELD_BONES)
                        .addProperty(boneName, CharacterViewUtility.round(value)));
    }

    // Equipment \\

    void setAnchorComponent(
            CharacterDocumentInstance characterDocumentInstance,
            int anchorIndex,
            String vectorField,
            int axis,
            float value,
            float defaultValue) {
        editAnchor(characterDocumentInstance, anchorIndex, anchor -> CharacterViewUtility.setArrayComponent(
                anchor, vectorField, axis, value, defaultValue));
    }

    void moveAnchor(CharacterDocumentInstance characterDocumentInstance, int anchorIndex, int boxIndex) {
        edit(characterDocumentInstance, race -> {

            ArpgArrayStruct boxesArpg = CharacterViewUtility.requireArray(
                    race, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_EQUIPMENT);

            CharacterViewUtility.requireArray(
                    boxesArpg.get(boxIndex).getAsObject(), CharacterEditorSetting.CHARACTER_EDITOR_FIELD_ANCHORS)
                    .add(CharacterViewUtility.removeAnchor(boxesArpg, anchorIndex));
        });
    }

    void setAnchorBone(CharacterDocumentInstance characterDocumentInstance, int anchorIndex, String boneName) {
        editAnchor(characterDocumentInstance, anchorIndex, anchor -> anchor.addProperty(
                CharacterEditorSetting.CHARACTER_EDITOR_FIELD_BONE,
                boneName));
    }

    void setAnchorHold(CharacterDocumentInstance characterDocumentInstance, int anchorIndex, boolean hold) {
        editAnchor(characterDocumentInstance, anchorIndex, anchor -> {

            if (hold)
                anchor.addProperty(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_HOLD, true);
            else
                anchor.remove(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_HOLD);
        });
    }

    void addAnchor(CharacterDocumentInstance characterDocumentInstance, int boxIndex, ArpgObjectStruct anchorArpg) {
        edit(characterDocumentInstance, race -> CharacterViewUtility.requireArray(
                CharacterViewUtility.requireArray(race, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_EQUIPMENT)
                        .get(boxIndex).getAsObject(),
                CharacterEditorSetting.CHARACTER_EDITOR_FIELD_ANCHORS).add(anchorArpg));
    }

    void removeAnchor(CharacterDocumentInstance characterDocumentInstance, int anchorIndex) {
        edit(characterDocumentInstance, race -> CharacterViewUtility.removeAnchor(
                CharacterViewUtility.requireArray(race, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_EQUIPMENT),
                anchorIndex));
    }
}
