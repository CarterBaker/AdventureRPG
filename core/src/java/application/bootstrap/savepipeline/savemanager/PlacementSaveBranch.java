package application.bootstrap.savepipeline.savemanager;

import java.io.File;

import application.bootstrap.savepipeline.SaveSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.WorldPlacementArpgUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class PlacementSaveBranch extends BranchPackage {

    /*
     * The structures players stood in a world, for SaveManager: kept once per world in its saves, shared by every
     * character in it, and never in the world's companion file, which holds only what was authored for it. One still
     * going up is kept with what was put into it so far, written again whenever the world is left.
     */

    // Internal
    private SaveManager saveManager;
    private BuildArpgBranch buildArpgBranch;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.saveManager = get(SaveManager.class);
        this.buildArpgBranch = get(BuildArpgBranch.class);
    }

    // Read \\

    WorldPlacementStruct[] read(WorldHandle worldHandle) {

        File file = resolveFile(worldHandle);

        if (!file.isFile())
            return new WorldPlacementStruct[0];

        ArpgObjectStruct placementsArpg = ArpgUtility.tryLoadObject(file);

        if (placementsArpg == null)
            return new WorldPlacementStruct[0];

        WorldPlacementStruct[] placements = WorldPlacementArpgUtility.parsePlacements(
                placementsArpg, worldHandle.getWorldName()).toArray(new WorldPlacementStruct[0]);

        for (int i = 0; i < placements.length; i++) {

            ArpgObjectStruct placementArpg = resolvePlacement(placementsArpg, i);

            if (ArpgUtility.hasObject(placementArpg, SaveSetting.PLACEMENT_KEY_BUILD))
                placements[i] = placements[i].withBuildStore(buildArpgBranch.restoreStore(
                        placementArpg.getAsObject(SaveSetting.PLACEMENT_KEY_BUILD)));
        }

        return placements;
    }

    // Write \\

    boolean write(WorldHandle worldHandle, WorldPlacementStruct[] placements) {

        File file = resolveFile(worldHandle);
        ArpgObjectStruct placementsArpg = new ArpgObjectStruct();

        WorldPlacementArpgUtility.writePlacements(placementsArpg, placements);

        for (int i = 0; i < placements.length; i++)
            if (placements[i].isBuilding())
                resolvePlacement(placementsArpg, i).add(SaveSetting.PLACEMENT_KEY_BUILD,
                        buildArpgBranch.buildStore(placements[i].getBuildStore()));

        file.getParentFile().mkdirs();

        return ArpgUtility.tryWriteObject(file, placementsArpg);
    }

    void keepBuilds(WorldHandle worldHandle, WorldPlacementStruct[] placements) {
        for (int i = 0; i < placements.length; i++) {

            if (!placements[i].isBuilding())
                continue;

            write(worldHandle, placements);
            return;
        }
    }

    // Utility \\

    private static ArpgObjectStruct resolvePlacement(ArpgObjectStruct placementsArpg, int index) {
        return placementsArpg.getAsArray(WorldSetting.WORLD_PLACEMENT_KEY_PLACEMENTS).get(index).getAsObject();
    }

    private File resolveFile(WorldHandle worldHandle) {
        return ArpgUtility.resolveFile(
                saveManager.resolveWorldDirectory(worldHandle), EngineSetting.WORLD_SAVE_PLACEMENTS_FILE);
    }
}
