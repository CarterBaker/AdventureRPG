package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.dialoguetrainerpipeline.DialogueTrainerSetting;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainermanager.DialogueTrainerManager;
import engine.root.BranchPackage;

public class DialogueTrainerBranch extends BranchPackage {

    /*
     * Menu event handlers for the Dialogue Trainer. Play, Stop and the Detect
     * Tags switch act on the talk held in the Preview; a verdict's button
     * hands back its name, a tag's button its word's place and its own among
     * the word's tags as one key, and Send and Edit say the line waiting or
     * hand it back. The Palette tab's rows carry a tag, typed when clicked
     * and carried while held, or a talk, listed in the Layers tab when
     * clicked; the Properties tab's choices step what the answer waiting
     * meant and the better reply. Save writes the lessons.
     */

    // Internal
    private DialogueTrainerManager dialogueTrainerManager;

    // Internal \\

    @Override
    protected void get() {
        this.dialogueTrainerManager = get(DialogueTrainerManager.class);
    }

    // Talk \\

    public void play() {
        dialogueTrainerManager.requestPlay();
    }

    public void stop() {
        dialogueTrainerManager.requestStop();
    }

    public void toggleDetecting() {
        dialogueTrainerManager.toggleDetecting();
    }

    public void judge(String verdictName) {
        dialogueTrainerManager.requestVerdict(verdictName);
    }

    // Line \\

    public void chooseOption(String optionKey) {

        int separator = optionKey.indexOf(DialogueTrainerSetting.DIALOGUE_TRAINER_KEY_SEPARATOR);

        dialogueTrainerManager.chooseOption(
                Integer.parseInt(optionKey.substring(0, separator)),
                Integer.parseInt(optionKey.substring(separator + 1)));
    }

    public void sendLine() {
        dialogueTrainerManager.sendLine();
    }

    public void editLine() {
        dialogueTrainerManager.editLine();
    }

    // Rows \\

    public void selectRow(String key) {
        dialogueTrainerManager.selectPaletteRow(key);
    }

    public void dragRow(String key, WindowInstance windowInstance) {
        dialogueTrainerManager.dragPaletteRow(key);
    }

    public void previousRow(String key) {
        dialogueTrainerManager.stepRow(key, -1);
    }

    public void nextRow(String key) {
        dialogueTrainerManager.stepRow(key, 1);
    }

    // File \\

    public void save() {
        dialogueTrainerManager.save();
    }
}
