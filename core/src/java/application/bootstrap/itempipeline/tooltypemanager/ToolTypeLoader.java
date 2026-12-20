package application.bootstrap.itempipeline.tooltypemanager;

import java.io.File;

import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.tooltype.ToolTypeHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ToolTypeLoader extends LoaderPackage {

    /*
     * Scans the tool type ARPG directory and loads all tool type definitions
     * into ToolTypeManager. Pre-registers tool type names during scan so that
     * on-demand loading can resolve names to files before full load completes.
     */

    // Internal
    private File root;
    private ToolTypeManager toolTypeManager;
    private ToolTypeBuilder toolTypeBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> resourceName2File;
    private Object2ObjectOpenHashMap<String, String> toolTypeName2ResourceName;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.TOOL_TYPE_PATH);
        this.resourceName2File = new Object2ObjectOpenHashMap<>();
        this.toolTypeName2ResourceName = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Tool type directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            String resourceName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

            resourceName2File.put(resourceName, file);
            preRegisterToolTypeNames(file, resourceName);
            queueFile(file);
        }
    }

    @Override
    protected void create() {
        this.toolTypeBuilder = create(ToolTypeBuilder.class);
    }

    @Override
    protected void get() {
        this.toolTypeManager = get(ToolTypeManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<ToolTypeHandle> tools = toolTypeBuilder.build(file, root);

        for (int i = 0; i < tools.size(); i++)
            toolTypeManager.addToolType(tools.get(i));
    }

    // On-Demand \\

    void request(String toolTypeName) {

        String resourceName = toolTypeName2ResourceName.get(toolTypeName);

        if (resourceName == null)
            throwException("On-demand tool type load failed — no file found for: \"" + toolTypeName + "\"");

        request(resourceName2File.get(resourceName));
    }

    // Pre-Registration \\

    private void preRegisterToolTypeNames(File file, String resourceName) {
        try {
            ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
            ArpgArrayStruct toolArray = arpg.getAsArray(ItemSetting.TOOL_TYPE_LOADER_KEY_TOOLS);

            if (toolArray == null)
                return;

            for (int i = 0; i < toolArray.size(); i++) {
                ArpgObjectStruct toolArpg = toolArray.get(i).getAsObject();

                if (!toolArpg.has(ItemSetting.TOOL_TYPE_LOADER_KEY_NAME))
                    continue;

                String localName = toolArpg.get(ItemSetting.TOOL_TYPE_LOADER_KEY_NAME).getAsString();
                String toolTypeName = resourceName + ItemSetting.ITEM_REGISTRY_PATH_SEPARATOR + localName;

                toolTypeName2ResourceName.put(toolTypeName, resourceName);
            }
        } catch (Exception e) {
            throwException("Failed to pre-register tool type names from: " + file.getPath(), e);
        }
    }
}