package lwjgl3;

import engine.root.EditorEngine;
import engine.root.EngineSetting;

public class Lwjgl3LauncherEditor {

    /*
     * Entry point for the editor. Every editor window opens without the OS
     * border and draws its own frame from the editor's colors. Output goes to
     * the session log, readable in the editor's Console tab and written to the
     * log directory on any error.
     */

    // Entry \\

    public static void main(String[] args) {

        Lwjgl3LauncherUtility.configureAwtForEngineRasterization();

        if (StartupUtility.startNewJvmIfRequired())
            return;

        Lwjgl3LauncherUtility.launchFramed(
                EngineSetting.LOG_SESSION_EDITOR,
                EngineSetting.EDITOR_SETTINGS_FILE_NAME,
                EngineSetting.LAUNCHER_EDITOR_WINDOW_TITLE,
                EditorEngine::new,
                EngineSetting.BIN_DIRECTORY + EngineSetting.PATH_SEPARATOR + EngineSetting.EDITOR_LAYOUT_DIRECTORY,
                EngineSetting.MEDIA_USER_DIRECTORY);
    }
}
