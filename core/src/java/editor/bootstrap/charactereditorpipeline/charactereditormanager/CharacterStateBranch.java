package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.io.File;

import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.characterdocument.CharacterDocumentInstance;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterStateBranch extends BranchPackage {

    /*
     * Keeps the character worked on between sessions, in a user file in the editor's bin directory beside its layouts:
     * the race or workspace model open, the gender shown and the region picked. The first character tab opened with no
     * character open opens the one kept there, or the game's first race when none was kept or it no longer exists, so
     * no tab ever starts empty.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private InfoManager infoManager;

    // File
    private File stateFile;

    // Internal \\

    @Override
    protected void create() {

        // File
        this.stateFile = ArpgUtility.resolveFile(
                new File(internal.path, EngineSetting.BIN_DIRECTORY),
                CharacterEditorSetting.CHARACTER_STATE_FILE_NAME);
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.infoManager = get(InfoManager.class);
    }

    // Restore \\

    void restore() {

        ArpgObjectStruct stateArpg = ArpgUtility.tryLoadObject(stateFile);

        if (stateArpg != null)
            restoreCharacter(stateArpg);

        if (!characterEditorManager.hasActiveDocument())
            openFirstRace();
    }

    private void restoreCharacter(ArpgObjectStruct stateArpg) {

        String modelName = ArpgUtility.getString(stateArpg, CharacterEditorSetting.CHARACTER_STATE_KEY_MODEL, "");
        String raceName = ArpgUtility.getString(stateArpg, CharacterEditorSetting.CHARACTER_STATE_KEY_RACE, "");
        String regionKey = ArpgUtility.getString(stateArpg, CharacterEditorSetting.CHARACTER_STATE_KEY_REGION, "");
        int genderIndex = ArpgUtility.getInt(stateArpg, CharacterEditorSetting.CHARACTER_STATE_KEY_GENDER, 0);

        if (modelName.isEmpty() || !characterEditorManager.showWorkspaceModel(modelName))
            characterEditorManager.openRace(raceName);

        if (!characterEditorManager.hasActiveDocument())
            return;

        characterEditorManager.setGenderIndex(Math.max(0, genderIndex));
        characterEditorManager.pickRegion(characterEditorManager.findRegion(regionKey));
    }

    private void openFirstRace() {

        ObjectArrayList<InfoEntryStruct> raceEntries = infoManager.getEntries(InfoSetting.INFO_SCHEMA_RACES);

        if (!raceEntries.isEmpty())
            characterEditorManager.openRace(raceEntries.get(0).getEntryName());
    }

    // Save \\

    void save(CharacterDocumentInstance characterDocumentInstance, int genderIndex, String regionKey) {

        ArpgObjectStruct stateArpg = new ArpgObjectStruct();

        if (characterDocumentInstance.isModel())
            stateArpg.addProperty(
                    CharacterEditorSetting.CHARACTER_STATE_KEY_MODEL,
                    characterDocumentInstance.getModelName());
        else
            stateArpg.addProperty(
                    CharacterEditorSetting.CHARACTER_STATE_KEY_RACE,
                    characterDocumentInstance.getRaceName());

        stateArpg.addProperty(CharacterEditorSetting.CHARACTER_STATE_KEY_GENDER, genderIndex);
        stateArpg.addProperty(CharacterEditorSetting.CHARACTER_STATE_KEY_REGION, regionKey);
        ArpgUtility.tryWriteObject(stateFile, stateArpg);
    }
}
