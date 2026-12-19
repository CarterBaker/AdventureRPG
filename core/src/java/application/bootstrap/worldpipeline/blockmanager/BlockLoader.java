package application.bootstrap.worldpipeline.blockmanager;

import java.io.File;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class BlockLoader extends LoaderPackage {

    /*
     * Scans the block ARPG directory, pre-registers every block name so blocks
     * can reference each other, and loads each definition into BlockManager, on
     * demand when requested early.
     */

    // Internal
    private File root;
    private BlockManager blockManager;
    private BlockBuilder blockBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> resourceName2File;
    private Object2ObjectOpenHashMap<String, String> blockName2ResourceName;

    // Internal \\

    @Override
    protected void create() {
        this.blockBuilder = create(BlockBuilder.class);
    }

    @Override
    protected void get() {
        this.blockManager = get(BlockManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.BLOCK_PATH);
        this.resourceName2File = new Object2ObjectOpenHashMap<>();
        this.blockName2ResourceName = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Block root directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            String resourceName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

            resourceName2File.put(resourceName, file);
            preRegisterBlockNames(file, resourceName);
            queueFile(file);
        }
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<BlockHandle> blocks = blockBuilder.build(file, root);

        for (int i = 0; i < blocks.size(); i++)
            blockManager.addBlock(blocks.get(i));
    }

    // On-Demand \\

    void request(String blockName) {

        String resourceName = blockName2ResourceName.get(blockName);

        if (resourceName == null)
            throwException("On-demand block load failed — no file found for: \"" + blockName + "\"");

        request(resourceName2File.get(resourceName));
    }

    // Pre-Registration \\

    private void preRegisterBlockNames(File file, String resourceName) {
        try {
            ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
            ArpgArrayStruct blocksArpg = ArpgUtility.validateArray(arpg, WorldSetting.BLOCK_KEY_BLOCKS);

            for (int i = 0; i < blocksArpg.size(); i++) {
                ArpgObjectStruct blockArpg = blocksArpg.get(i).getAsObject();
                String localName = ArpgUtility.validateString(blockArpg, WorldSetting.BLOCK_KEY_NAME);
                String blockName = resourceName + EngineSetting.PATH_SEPARATOR + localName;

                blockName2ResourceName.put(blockName, resourceName);
            }
        } catch (Exception e) {
            throwException("Failed to pre-register block names from: " + file.getPath(), e);
        }
    }
}
