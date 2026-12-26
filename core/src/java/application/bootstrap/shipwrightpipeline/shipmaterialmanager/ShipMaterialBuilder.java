package application.bootstrap.shipwrightpipeline.shipmaterialmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.recipe.RecipeMaterialStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipmaterial.ShipMaterialData;
import application.bootstrap.shipwrightpipeline.shipmaterial.ShipMaterialHandle;
import application.bootstrap.shipwrightpipeline.shipmaterial.ShipSurfaceStruct;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import java.io.File;

class ShipMaterialBuilder extends BuilderPackage {

    /*
     * Parses one ship material ARPG file into its handle, and every surface it lists into a surface that stands for
     * it. The first item listed stands for the material in pictures unless another is named.
     */

    // Internal
    private ShipMaterialManager shipMaterialManager;
    private ItemDefinitionManager itemDefinitionManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.shipMaterialManager = get(ShipMaterialManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
    }

    // Build \\

    ShipMaterialHandle build(File file, String materialName) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        ItemDefinitionHandle shownItemDefinitionHandle = parseItem(arpg, ShipwrightSetting.SHIP_MATERIAL_KEY_SHOWN);
        boolean fastened = ArpgUtility.hasObject(arpg, ShipwrightSetting.SHIP_MATERIAL_KEY_FASTENING);
        ArpgObjectStruct fasteningArpg = fastened
                ? arpg.getAsObject(ShipwrightSetting.SHIP_MATERIAL_KEY_FASTENING)
                : null;
        ShipMaterialHandle shipMaterialHandle = create(ShipMaterialHandle.class);

        shipMaterialHandle.constructor(new ShipMaterialData(
                materialName,
                shipMaterialManager.registerMaterialName(materialName),
                new RecipeMaterialStruct(
                        parseItemNames(arpg),
                        CraftingSetting.RECIPE_ORE_NONE,
                        true,
                        1f,
                        shownItemDefinitionHandle,
                        ArpgUtility.validateString(arpg, ShipwrightSetting.SHIP_MATERIAL_KEY_LABEL)),
                parseItem(arpg, ShipwrightSetting.SHIP_MATERIAL_KEY_ORDERED),
                fastened
                        ? ArpgUtility.validateString(fasteningArpg, ShipwrightSetting.SHIP_MATERIAL_KEY_MATERIAL)
                        : ShipwrightSetting.SHIP_MATERIAL_FASTENING_NONE,
                fastened
                        ? ArpgUtility.validateFloat(fasteningArpg, ShipwrightSetting.SHIP_MATERIAL_KEY_SHARE)
                        : 0f,
                ArpgUtility.getBoolean(arpg, ShipwrightSetting.SHIP_MATERIAL_KEY_COMMON, false)));

        buildSurfaces(arpg, shipMaterialHandle);

        return shipMaterialHandle;
    }

    private ItemDefinitionHandle parseItem(ArpgObjectStruct arpg, String key) {
        return itemDefinitionManager.getItemHandleFromItemName(ArpgUtility.validateString(arpg, key));
    }

    private static String[] parseItemNames(ArpgObjectStruct arpg) {

        ArpgArrayStruct itemsArpg = ArpgUtility.validateArray(arpg, ShipwrightSetting.SHIP_MATERIAL_KEY_ITEMS);
        String[] itemNames = new String[itemsArpg.size()];

        for (int i = 0; i < itemNames.length; i++)
            itemNames[i] = itemsArpg.get(i).getAsString();

        return itemNames;
    }

    // Surfaces \\

    private void buildSurfaces(ArpgObjectStruct arpg, ShipMaterialHandle shipMaterialHandle) {

        if (shipMaterialHandle.isCommon())
            shipMaterialManager.setCommonSurface(new ShipSurfaceStruct(
                    ShipwrightSetting.SHIP_MATERIAL_TEXTURE_ANY, shipMaterialHandle,
                    ShipwrightSetting.SHIP_MATERIAL_DENSITY_DEFAULT, ShipwrightSetting.SHIP_MATERIAL_COLOR_DEFAULT));

        if (!ArpgUtility.hasArray(arpg, ShipwrightSetting.SHIP_MATERIAL_KEY_SURFACES))
            return;

        ArpgArrayStruct surfacesArpg = arpg.getAsArray(ShipwrightSetting.SHIP_MATERIAL_KEY_SURFACES);

        for (int i = 0; i < surfacesArpg.size(); i++) {

            ArpgObjectStruct surfaceArpg = surfacesArpg.get(i).getAsObject();

            shipMaterialManager.addSurface(new ShipSurfaceStruct(
                    ArpgUtility.validateString(surfaceArpg, ShipwrightSetting.SHIP_MATERIAL_KEY_TEXTURE),
                    shipMaterialHandle,
                    ArpgUtility.getFloat(surfaceArpg, ShipwrightSetting.SHIP_MATERIAL_KEY_TONNES,
                            ShipwrightSetting.SHIP_MATERIAL_DENSITY_DEFAULT),
                    ArpgUtility.hasArray(surfaceArpg, ShipwrightSetting.SHIP_MATERIAL_KEY_COLOR)
                            ? parseColor(surfaceArpg)
                            : ShipwrightSetting.SHIP_MATERIAL_COLOR_DEFAULT));
        }
    }

    private static int parseColor(ArpgObjectStruct surfaceArpg) {

        ArpgArrayStruct colorArpg = ArpgUtility.validateArray(
                surfaceArpg, ShipwrightSetting.SHIP_MATERIAL_KEY_COLOR, EngineSetting.COLOR_RGB_CHANNEL_COUNT);
        int color = 0;

        for (int i = 0; i < EngineSetting.COLOR_RGB_CHANNEL_COUNT; i++)
            color = color << Byte.SIZE
                    | Math.round(colorArpg.get(i).getAsFloat() * EngineSetting.UNSIGNED_BYTE_MASK);

        return color << Byte.SIZE | EngineSetting.UNSIGNED_BYTE_MASK;
    }
}
