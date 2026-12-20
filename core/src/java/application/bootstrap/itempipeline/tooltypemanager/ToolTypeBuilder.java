package application.bootstrap.itempipeline.tooltypemanager;

import java.io.File;

import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.tooltype.MaterialSource;
import application.bootstrap.itempipeline.tooltype.ToolTypeData;
import application.bootstrap.itempipeline.tooltype.ToolTypeHandle;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ToolTypeBuilder extends BuilderPackage {

    /*
     * Parses tool type ARPG files and builds ToolTypeHandle instances. Each
     * ARPG file may contain multiple tool entries under a 'tools' array, each
     * under the ID ToolTypeManager assigns its name, with the model it is drawn
     * with and the "source" a settlement gets blocks needing it from (bought
     * when it names none). Bootstrap-only.
     */

    // Internal
    private ToolTypeManager toolTypeManager;

    // Internal \\

    @Override
    protected void get() {
        this.toolTypeManager = get(ToolTypeManager.class);
    }

    // Build \\

    ObjectArrayList<ToolTypeHandle> build(File arpgFile, File root) {

        String pathPrefix = FileUtility.getPathWithFileNameWithoutExtension(root, arpgFile);
        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(arpgFile);
        ArpgArrayStruct toolArray = ArpgUtility.validateArray(rootArpg, ItemSetting.TOOL_TYPE_KEY_TOOLS);
        ObjectArrayList<ToolTypeHandle> tools = new ObjectArrayList<>();

        for (int i = 0; i < toolArray.size(); i++) {
            ArpgObjectStruct toolArpg = toolArray.get(i).getAsObject();
            ToolTypeHandle toolTypeHandle = parseTool(toolArpg, pathPrefix);

            if (toolTypeHandle != null)
                tools.add(toolTypeHandle);
        }

        return tools;
    }

    // Parse \\

    private ToolTypeHandle parseTool(ArpgObjectStruct toolArpg, String pathPrefix) {

        String localName = ArpgUtility.validateString(toolArpg, ItemSetting.TOOL_TYPE_KEY_NAME);
        String toolTypeName = pathPrefix + ItemSetting.ITEM_REGISTRY_PATH_SEPARATOR + localName;
        short toolTypeID = toolTypeManager.registerToolTypeName(toolTypeName);
        String defaultModelPath = ArpgUtility.getString(toolArpg, ItemSetting.TOOL_TYPE_KEY_MODEL, "");

        ToolTypeData toolTypeData = new ToolTypeData(
                toolTypeName,
                localName,
                toolTypeID,
                defaultModelPath,
                ArpgUtility.getEnum(toolArpg, ItemSetting.TOOL_TYPE_KEY_SOURCE, MaterialSource.class,
                MaterialSource.BOUGHT));

        ToolTypeHandle toolTypeHandle = create(ToolTypeHandle.class);

        toolTypeHandle.constructor(toolTypeData);

        return toolTypeHandle;
    }
}