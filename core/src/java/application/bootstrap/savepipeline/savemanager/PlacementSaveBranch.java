package application.bootstrap.savepipeline.savemanager;

import java.io.File;

import application.bootstrap.worldpipeline.util.WorldPlacementArpgUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class PlacementSaveBranch extends BranchPackage {

    /*
     * The structures players stood in a world, for SaveManager: kept once
     * per world in its saves, shared by every character in it, and never in
     * the world's companion file, which holds only what was authored for it.
     */

    // Internal
    private SaveManager saveManager;

    // Base \\

    @Override
    protected void get() {
        this.saveManager = get(SaveManager.class);
    }

    // Read \\

    // The structures stood in a world, none when its saves hold none or cannot be read
    WorldPlacementStruct[] read(WorldHandle worldHandle) {

        File file = resolveFile(worldHandle);

        if (!file.isFile())
            return new WorldPlacementStruct[0];

        ArpgObjectStruct placementsArpg = ArpgUtility.tryLoadObject(file);

        if (placementsArpg == null)
            return new WorldPlacementStruct[0];

        return WorldPlacementArpgUtility.parsePlacements(placementsArpg, worldHandle.getWorldName())
                .toArray(new WorldPlacementStruct[0]);
    }

    // Write \\

    boolean write(WorldHandle worldHandle, WorldPlacementStruct[] placements) {

        File file = resolveFile(worldHandle);
        ArpgObjectStruct placementsArpg = new ArpgObjectStruct();

        WorldPlacementArpgUtility.writePlacements(placementsArpg, placements);
        file.getParentFile().mkdirs();

        return ArpgUtility.tryWriteObject(file, placementsArpg);
    }

    private File resolveFile(WorldHandle worldHandle) {
        return ArpgUtility.resolveFile(
                saveManager.resolveWorldDirectory(worldHandle), EngineSetting.WORLD_SAVE_PLACEMENTS_FILE);
    }
}
