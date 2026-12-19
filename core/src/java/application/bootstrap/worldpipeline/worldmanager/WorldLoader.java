package application.bootstrap.worldpipeline.worldmanager;

import java.io.File;

import application.bootstrap.worldpipeline.util.WorldElevationUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.assets.image.Pixmap;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class WorldLoader extends LoaderPackage {

    /*
     * Scans the world map directory for PNG files and loads each one into
     * WorldManager via WorldBuilder. World name is derived from the file
     * stem. Companion ARPG and height layer are resolved by WorldBuilder; a
     * height layer image is never a world of its own. A virtual world the
     * editor asks for is built and added the same way, over its own image.
     */

    // Internal
    private File root;
    private WorldManager worldManager;
    private WorldBuilder worldBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> worldName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.WORLD_TEXTURE_PATH);
        this.worldName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "World directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.TEXTURE_FILE_EXTENSIONS)) {

            if (WorldElevationUtility.isHeightLayerFile(file))
                continue;

            String worldName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

            worldName2File.put(worldName, file);
            queueFile(file);
        }
    }

    @Override
    protected void create() {
        this.worldBuilder = create(WorldBuilder.class);
    }

    @Override
    protected void get() {
        this.worldManager = get(WorldManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        String worldName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        WorldHandle worldHandle = worldBuilder.build(file, root, worldName);

        worldManager.addWorld(worldHandle);
    }

    // On-Demand \\

    WorldHandle buildVirtual(String worldName, Pixmap world) {

        WorldHandle worldHandle = worldBuilder.buildVirtual(worldName, world);

        worldManager.addWorld(worldHandle);

        return worldHandle;
    }

    void request(String worldName) {

        File file = worldName2File.get(worldName);

        if (file == null)
            throwException("On-demand world load failed — not found in scan registry: \""
                    + worldName + "\"");

        request(file);
    }
}