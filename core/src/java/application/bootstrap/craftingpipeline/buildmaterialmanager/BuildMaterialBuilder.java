package application.bootstrap.craftingpipeline.buildmaterialmanager;

import java.io.File;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.buildmaterial.BuildMaterialData;
import application.bootstrap.craftingpipeline.buildmaterial.BuildMaterialHandle;
import application.bootstrap.craftingpipeline.buildmaterial.BuildSurfaceStruct;
import application.bootstrap.craftingpipeline.recipe.RecipeMaterialStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class BuildMaterialBuilder extends BuilderPackage {

    /*
     * Parses one build material ARPG file into its handle, and every surface and block it lists into what stands for
     * it. The first item listed stands for the material in pictures unless another is named.
     */

    // Internal
    private BuildMaterialManager buildMaterialManager;
    private ItemDefinitionManager itemDefinitionManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.buildMaterialManager = get(BuildMaterialManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
    }

    // Build \\

    BuildMaterialHandle build(File file, String materialName) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        ItemDefinitionHandle shownItemDefinitionHandle = parseItem(arpg, CraftingSetting.BUILD_MATERIAL_KEY_SHOWN);
        boolean fastened = ArpgUtility.hasObject(arpg, CraftingSetting.BUILD_MATERIAL_KEY_FASTENING);
        ArpgObjectStruct fasteningArpg = fastened
                ? arpg.getAsObject(CraftingSetting.BUILD_MATERIAL_KEY_FASTENING)
                : null;
        BuildMaterialHandle buildMaterialHandle = create(BuildMaterialHandle.class);

        buildMaterialHandle.constructor(new BuildMaterialData(
                materialName,
                buildMaterialManager.registerMaterialName(materialName),
                new RecipeMaterialStruct(
                        parseNames(arpg, CraftingSetting.BUILD_MATERIAL_KEY_ITEMS),
                        CraftingSetting.RECIPE_ORE_NONE,
                        true,
                        1f,
                        shownItemDefinitionHandle,
                        ArpgUtility.validateString(arpg, CraftingSetting.BUILD_MATERIAL_KEY_LABEL)),
                parseItem(arpg, CraftingSetting.BUILD_MATERIAL_KEY_ORDERED),
                fastened
                        ? ArpgUtility.validateString(fasteningArpg, CraftingSetting.BUILD_MATERIAL_KEY_MATERIAL)
                        : CraftingSetting.BUILD_MATERIAL_FASTENING_NONE,
                fastened
                        ? ArpgUtility.validateFloat(fasteningArpg, CraftingSetting.BUILD_MATERIAL_KEY_SHARE)
                        : 0f,
                ArpgUtility.getBoolean(arpg, CraftingSetting.BUILD_MATERIAL_KEY_COMMON, false),
                ArpgUtility.getFloat(arpg, CraftingSetting.BUILD_MATERIAL_KEY_BLOCK_KILOGRAMS, 0f),
                ArpgUtility.getBoolean(arpg, CraftingSetting.BUILD_MATERIAL_KEY_COMMON_BLOCK, false)));

        buildSurfaces(arpg, buildMaterialHandle);
        buildBlocks(arpg, buildMaterialHandle);

        return buildMaterialHandle;
    }

    private ItemDefinitionHandle parseItem(ArpgObjectStruct arpg, String key) {
        return itemDefinitionManager.getItemHandleFromItemName(ArpgUtility.validateString(arpg, key));
    }

    private static String[] parseNames(ArpgObjectStruct arpg, String key) {

        ArpgArrayStruct namesArpg = ArpgUtility.validateArray(arpg, key);
        String[] names = new String[namesArpg.size()];

        for (int i = 0; i < names.length; i++)
            names[i] = namesArpg.get(i).getAsString();

        return names;
    }

    // Blocks \\

    private void buildBlocks(ArpgObjectStruct arpg, BuildMaterialHandle buildMaterialHandle) {

        if (buildMaterialHandle.isCommonBlock())
            buildMaterialManager.setCommonBlock(buildMaterialHandle);

        if (!ArpgUtility.hasArray(arpg, CraftingSetting.BUILD_MATERIAL_KEY_BLOCKS))
            return;

        for (String blockName : parseNames(arpg, CraftingSetting.BUILD_MATERIAL_KEY_BLOCKS))
            buildMaterialManager.addBlock(blockName, buildMaterialHandle);
    }

    // Surfaces \\

    private void buildSurfaces(ArpgObjectStruct arpg, BuildMaterialHandle buildMaterialHandle) {

        if (buildMaterialHandle.isCommon())
            buildMaterialManager.setCommonSurface(new BuildSurfaceStruct(
                    CraftingSetting.BUILD_MATERIAL_TEXTURE_ANY, buildMaterialHandle,
                    CraftingSetting.BUILD_MATERIAL_DENSITY_DEFAULT, CraftingSetting.BUILD_MATERIAL_COLOR_DEFAULT));

        if (!ArpgUtility.hasArray(arpg, CraftingSetting.BUILD_MATERIAL_KEY_SURFACES))
            return;

        ArpgArrayStruct surfacesArpg = arpg.getAsArray(CraftingSetting.BUILD_MATERIAL_KEY_SURFACES);

        for (int i = 0; i < surfacesArpg.size(); i++) {

            ArpgObjectStruct surfaceArpg = surfacesArpg.get(i).getAsObject();

            buildMaterialManager.addSurface(new BuildSurfaceStruct(
                    ArpgUtility.validateString(surfaceArpg, CraftingSetting.BUILD_MATERIAL_KEY_TEXTURE),
                    buildMaterialHandle,
                    ArpgUtility.getFloat(surfaceArpg, CraftingSetting.BUILD_MATERIAL_KEY_TONNES,
                            CraftingSetting.BUILD_MATERIAL_DENSITY_DEFAULT),
                    ArpgUtility.hasArray(surfaceArpg, CraftingSetting.BUILD_MATERIAL_KEY_COLOR)
                            ? parseColor(surfaceArpg)
                            : CraftingSetting.BUILD_MATERIAL_COLOR_DEFAULT));
        }
    }

    private static int parseColor(ArpgObjectStruct surfaceArpg) {

        ArpgArrayStruct colorArpg = ArpgUtility.validateArray(
                surfaceArpg, CraftingSetting.BUILD_MATERIAL_KEY_COLOR, EngineSetting.COLOR_RGB_CHANNEL_COUNT);
        int color = 0;

        for (int i = 0; i < EngineSetting.COLOR_RGB_CHANNEL_COUNT; i++)
            color = color << Byte.SIZE
                    | Math.round(colorArpg.get(i).getAsFloat() * EngineSetting.UNSIGNED_BYTE_MASK);

        return color << Byte.SIZE | EngineSetting.UNSIGNED_BYTE_MASK;
    }
}
