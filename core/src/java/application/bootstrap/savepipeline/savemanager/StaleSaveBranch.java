package application.bootstrap.savepipeline.savemanager;

import java.io.File;

import application.bootstrap.savepipeline.SaveSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.io.FileUtility;

class StaleSaveBranch extends BranchPackage {

    /*
     * Clears away saves this game cannot load, before anything reads one. Saves are stale when there are any and the
     * universe's file does not say they are current. The player is asked once, as the game or the editor starts: yes
     * deletes the whole saves folder and the start carries on as on a new computer, no closes with every file as it
     * was.
     */

    // Internal
    private UniverseSaveBranch universeSaveBranch;
    private File saveDirectory;

    // Internal \\

    @Override
    protected void create() {
        this.saveDirectory = new File(internal.path, EngineSetting.SAVE_DIRECTORY);
    }

    @Override
    protected void get() {
        this.universeSaveBranch = get(UniverseSaveBranch.class);
    }

    // Management \\

    void clear() {

        if (!isStale())
            return;

        if (!internal.windowPlatform.ask(SaveSetting.STALE_SAVE_TITLE, SaveSetting.STALE_SAVE_QUESTION))
            internal.abandonStart();

        FileUtility.deleteDirectory(saveDirectory);
    }

    private boolean isStale() {
        return saveDirectory.isDirectory()
                && !universeSaveBranch.isCurrent()
                && !FileUtility.collectFiles(saveDirectory).isEmpty();
    }
}
