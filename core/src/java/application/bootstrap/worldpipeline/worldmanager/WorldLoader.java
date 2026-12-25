package application.bootstrap.worldpipeline.worldmanager;

import java.io.File;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.assets.image.Pixmap;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class WorldLoader extends LoaderPackage {

    /*
     * Scans the planet directory for planet files and loads one into
     * WorldManager via WorldBuilder when it is asked for, named by its file
     * stem. The images the planet is painted on lie in the folder beside its
     * file that shares its name, and are read only once the planet is visited
     * or edited. A virtual world the editor asks for is built and added the
     * same way, over its own image.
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

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {

            String worldName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

            worldName2File.put(worldName, file);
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
        WorldHandle worldHandle = worldBuilder.build(file, worldName);

        worldManager.addWorld(worldHandle);
    }

    // On-Demand \\

    WorldHandle buildVirtual(String worldName, Pixmap world) {

        WorldHandle worldHandle = worldBuilder.buildVirtual(worldName, world);

        worldManager.addWorld(worldHandle);

        return worldHandle;
    }

    boolean hasFile(String worldName) {
        return findFile(worldName) != null;
    }

    private File findFile(String worldName) {

        File file = worldName2File.get(worldName);

        if (file != null)
            return file;

        file = ArpgUtility.resolveFile(root, worldName);

        if (!file.isFile())
            return null;

        worldName2File.put(worldName, file);

        return file;
    }

    File[] resolveMapFiles(String worldName, int faceCount) {
        return worldBuilder.resolveFaceFiles(
                worldBuilder.resolveFolder(findFile(worldName)), WorldSetting.WORLD_MAP_FILE_PREFIX, faceCount);
    }

    void request(String worldName) {

        File file = findFile(worldName);

        if (file == null)
            throwException("On-demand world load failed — not found in scan registry: \""
                    + worldName + "\"");

        request(file);
    }
}
