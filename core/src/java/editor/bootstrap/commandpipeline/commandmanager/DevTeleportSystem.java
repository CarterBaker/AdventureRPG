package editor.bootstrap.commandpipeline.commandmanager;

import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.universepipeline.universemanager.UniverseManager;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.commandpipeline.CommandSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;

public class DevTeleportSystem extends SystemPackage {

    /*
     * Moves this Dev window's player to a chunk for testing. Driven by the
     * command console's teleport command, which names the chunk by its X and Y
     * coordinate, wrapped around the world. The player is set down in the
     * middle of the chunk and settles onto its ground once it streams in. The
     * travel command sends it to another planet of the universe instead.
     */

    // Internal
    private PlayerManager playerManager;
    private UniverseManager universeManager;
    private WorldManager worldManager;

    // Internal \\

    @Override
    protected void get() {

        this.playerManager = get(PlayerManager.class);
        this.universeManager = get(UniverseManager.class);
        this.worldManager = get(WorldManager.class);
    }

    // Management \\

    public void teleport(String chunkXText, String chunkYText) {

        WindowInstance windowInstance = context.getWindow();
        int windowID = windowInstance.getWindowID();

        if (!playerManager.hasPlayerForWindow(windowID)) {
            errorLog(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_TELEPORT_NO_PLAYER);
            return;
        }

        if (!isWholeNumber(chunkXText) || !isWholeNumber(chunkYText)) {
            errorLog(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_TELEPORT_INVALID
                    + (isWholeNumber(chunkXText) ? chunkYText : chunkXText));
            return;
        }

        long chunkCoordinate = Coordinate2Long.pack(Integer.parseInt(chunkXText), Integer.parseInt(chunkYText));
        int center = EngineSetting.CHUNK_SIZE / EngineSetting.HALVES_PER_WHOLE;

        playerManager.teleportPlayerForWindow(windowID, chunkCoordinate, center, center);
        chunkCoordinate = playerManager.getPlayerPositionForWindow(windowID).getChunkCoordinate();

        log(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_TELEPORT_MOVED
                + Coordinate2Long.unpackX(chunkCoordinate)
                + CommandSetting.COMMAND_MESSAGE_TELEPORT_SEPARATOR
                + Coordinate2Long.unpackY(chunkCoordinate));
    }

    public void travel(String planetName) {

        WindowInstance windowInstance = context.getWindow();
        int windowID = windowInstance.getWindowID();

        if (!playerManager.hasPlayerForWindow(windowID)) {
            errorLog(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_TELEPORT_NO_PLAYER);
            return;
        }

        if (!universeManager.hasPlanet(planetName) || !worldManager.hasPlanetImages(planetName)) {
            errorLog(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_TRAVEL_UNKNOWN + planetName);
            return;
        }

        playerManager.sendPlayerForWindow(windowID, worldManager.getWorldHandleFromWorldName(planetName));
        log(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_TRAVEL_SENT + planetName);
    }

    // Utility \\

    private boolean isWholeNumber(String text) {
        try {
            Integer.parseInt(text);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
