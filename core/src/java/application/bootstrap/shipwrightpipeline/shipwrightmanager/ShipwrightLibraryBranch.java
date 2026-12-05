package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import java.io.File;

import application.bootstrap.craftingpipeline.drafting.DraftAssetWriter;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.savepipeline.library.SaveLibrary;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.util.ShipBlueprintArpgUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShipwrightLibraryBranch extends BranchPackage {

    /*
     * Reads and writes ship files where a drafting table keeps them: in the
     * game's assets for the editor, every player's to sail, and in the
     * player's saves for a table in the game, shared by every character on
     * the machine and read and written through SaveManager. A ship's resource name is its display name run together
     * into one PascalCase word (DraftNameUtility), its file that name. A ship in the assets that
     * cannot be read stops the game, as any broken content does; one in the
     * saves is logged and passed over, and writing one never stops the game.
     * A ship for the assets goes to the asset writer when one is set, which
     * may refuse it with the reason why.
     */

    // Internal
    private SaveManager saveManager;

    // Directory
    private File assetRoot;

    // Writer
    private DraftAssetWriter assetWriter;

    // Base \\

    @Override
    protected void create() {

        // Directory
        this.assetRoot = new File(EngineSetting.VEHICLE_PATH);
    }

    @Override
    protected void get() {
        this.saveManager = get(SaveManager.class);
    }

    // Every ship kept in a storage, by resource name, sorted
    ObjectArrayList<String> listShips(DraftStorage storage) {

        if (storage == DraftStorage.SAVES)
            return saveManager.listLibrary(SaveLibrary.VEHICLES);

        ObjectArrayList<String> shipNames = new ObjectArrayList<>();

        if (!assetRoot.isDirectory())
            return shipNames;

        for (File file : FileUtility.collectFiles(assetRoot, EngineSetting.ARPG_FILE_EXTENSIONS))
            shipNames.add(FileUtility.getPathWithFileNameWithoutExtension(assetRoot, file));

        shipNames.sort(null);

        return shipNames;
    }

    boolean hasShip(DraftStorage storage, String shipName) {
        return storage == DraftStorage.SAVES
                ? saveManager.hasLibraryEntry(SaveLibrary.VEHICLES, shipName)
                : resolveAssetFile(shipName).isFile();
    }

    // Load \\

    // A ship read from its storage, null when a ship in the saves cannot be read
    ShipBlueprintStruct load(DraftStorage storage, String shipName) {

        if (storage == DraftStorage.ASSETS)
            return ShipBlueprintArpgUtility.parseContent(ArpgUtility.loadObject(resolveAssetFile(shipName)), shipName);

        ArpgObjectStruct arpg = saveManager.readLibraryEntry(SaveLibrary.VEHICLES, shipName);

        if (arpg == null)
            return null;

        String problem = ShipBlueprintArpgUtility.findProblem(arpg);

        if (!problem.isEmpty()) {
            errorLog("Saved ship '" + shipName + "' was skipped: " + problem + ": "
                    + saveManager.resolveLibraryFile(SaveLibrary.VEHICLES, shipName).getAbsolutePath());
            return null;
        }

        return ShipBlueprintArpgUtility.parse(arpg, shipName);
    }

    // Save \\

    void setAssetWriter(DraftAssetWriter assetWriter) {
        this.assetWriter = assetWriter;
    }

    // Only the writer still set is cleared, so a table closing never takes away another's
    void clearAssetWriter(DraftAssetWriter clearedWriter) {
        if (assetWriter == clearedWriter)
            this.assetWriter = null;
    }

    // Why the ship could not be written to its storage under its resource name, empty once it is
    String save(DraftStorage storage, ShipBlueprintStruct blueprint) {

        ArpgObjectStruct arpg = ShipBlueprintArpgUtility.write(blueprint);

        if (storage == DraftStorage.ASSETS && assetWriter != null)
            return assetWriter.write(blueprint.getShipName(), arpg);

        if (storage == DraftStorage.ASSETS) {
            ArpgUtility.writeObject(resolveAssetFile(blueprint.getShipName()), arpg);
            return EngineSetting.DRAFTING_STATUS_NONE;
        }

        return saveManager.writeLibraryEntry(SaveLibrary.VEHICLES, blueprint.getShipName(), arpg)
                ? EngineSetting.DRAFTING_STATUS_NONE
                : EngineSetting.SHIPWRIGHT_STATUS_SAVE_FAILED;
    }

    // Utility \\

    // The path of the file a ship is kept in, as it is shown
    String describeFile(DraftStorage storage, String shipName) {
        return storage == DraftStorage.SAVES
                ? saveManager.resolveLibraryFile(SaveLibrary.VEHICLES, shipName).getPath()
                : resolveAssetFile(shipName).getPath();
    }

    private File resolveAssetFile(String shipName) {
        return ArpgUtility.resolveFile(assetRoot, shipName);
    }
}
