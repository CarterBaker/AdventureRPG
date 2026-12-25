package editor.bootstrap.commandpipeline.commandmanager;

import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.entitypipeline.speciesmanager.SpeciesManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.commandpipeline.CommandSetting;
import engine.root.SystemPackage;

public class DevSpeciesSystem extends SystemPackage {

    /*
     * Gives this Dev window's player the breath and the limits of another
     * species, for trying what lives where. Driven by the command console's
     * species command. Its body and its race stay as they are.
     */

    // Internal
    private PlayerManager playerManager;
    private SpeciesManager speciesManager;

    // Internal \\

    @Override
    protected void get() {

        this.playerManager = get(PlayerManager.class);
        this.speciesManager = get(SpeciesManager.class);
    }

    // Management \\

    public void become(String speciesName) {

        WindowInstance windowInstance = context.getWindow();
        int windowID = windowInstance.getWindowID();

        if (!playerManager.hasPlayerForWindow(windowID)) {
            errorLog(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_SPECIES_NO_PLAYER);
            return;
        }

        if (!speciesManager.hasSpecies(speciesName)) {
            errorLog(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_SPECIES_UNKNOWN + speciesName);
            return;
        }

        playerManager.getPlayerForWindow(windowID).setSpeciesHandle(
                speciesManager.getSpeciesHandleFromSpeciesID(speciesManager.getSpeciesIDFromSpeciesName(speciesName)));
        log(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_SPECIES_CHANGED + speciesName);
    }
}
