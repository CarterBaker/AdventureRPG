package application.bootstrap.craftingpipeline.buildmaterialmanager;

import application.bootstrap.craftingpipeline.buildmaterial.BuildMaterialHandle;
import application.bootstrap.craftingpipeline.buildmaterial.BuildSurfaceStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class BuildMaterialManager extends ManagerPackage {

    /*
     * Owns the materials ships and houses are built of, every surface of a ship that stands for one of them and every
     * block that is made of one, so the drafting table that weighs and draws a ship, the shipyard that asks for its
     * timber and the house going up all read the same thing. A texture or a block no material claims is the common
     * one's, and a block sided and lined is what its side is made of. Every material is loaded in awake().
     */

    // Palette
    private Object2IntOpenHashMap<String> materialName2MaterialID;
    private ObjectArrayList<BuildMaterialHandle> materialID2MaterialHandle;

    // Surfaces
    private Object2ObjectOpenHashMap<String, BuildSurfaceStruct> textureName2Surface;
    private BuildSurfaceStruct commonBuildSurfaceStruct;

    // Blocks
    private Object2ObjectOpenHashMap<String, BuildMaterialHandle> blockName2Material;
    private BuildMaterialHandle blockBuildMaterialHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.materialName2MaterialID = RegistryUtility.createNameIndex();
        this.materialID2MaterialHandle = RegistryUtility.createPalette();

        // Surfaces
        this.textureName2Surface = new Object2ObjectOpenHashMap<>();

        // Blocks
        this.blockName2Material = new Object2ObjectOpenHashMap<>();

        create(BuildMaterialLoader.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();

        for (int i = 1; i < materialID2MaterialHandle.size(); i++)
            verifyFastening(materialID2MaterialHandle.get(i));

        if (commonBuildSurfaceStruct == null)
            throwException("No build material is the \"common\" one, which every surface no other claims is built of.");

        if (blockBuildMaterialHandle == null)
            throwException("No build material is the \"common_block\", which every block no other claims is built of.");
    }

    private void verifyFastening(BuildMaterialHandle buildMaterialHandle) {
        if (buildMaterialHandle.isFastened()
                && !materialName2MaterialID.containsKey(buildMaterialHandle.getFasteningName()))
            throwException("Build material '" + buildMaterialHandle.getMaterialName() + "' is fastened with '"
                    + buildMaterialHandle.getFasteningName() + "', which is no build material.");
    }

    // Management \\

    short registerMaterialName(String materialName) {
        return (short) RegistryUtility.registerID(
                materialName2MaterialID, materialID2MaterialHandle, materialName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addMaterialHandle(BuildMaterialHandle buildMaterialHandle) {
        RegistryUtility.registerHandle(
                materialName2MaterialID, materialID2MaterialHandle, buildMaterialHandle.getMaterialName(),
                buildMaterialHandle, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addSurface(BuildSurfaceStruct buildSurfaceStruct) {
        if (textureName2Surface.put(buildSurfaceStruct.getTextureName(), buildSurfaceStruct) != null)
            throwException("Two build materials claim the texture '" + buildSurfaceStruct.getTextureName() + "'.");
    }

    void setCommonSurface(BuildSurfaceStruct buildSurfaceStruct) {

        if (commonBuildSurfaceStruct != null)
            throwException("Build materials '" + commonBuildSurfaceStruct.getMaterial().getMaterialName() + "' and '"
                    + buildSurfaceStruct.getMaterial().getMaterialName() + "' are both the \"common\" one.");

        this.commonBuildSurfaceStruct = buildSurfaceStruct;
    }

    void addBlock(String blockName, BuildMaterialHandle buildMaterialHandle) {
        if (blockName2Material.put(blockName, buildMaterialHandle) != null)
            throwException("Two build materials claim the block '" + blockName + "'.");
    }

    void setCommonBlock(BuildMaterialHandle buildMaterialHandle) {

        if (blockBuildMaterialHandle != null)
            throwException("Build materials '" + blockBuildMaterialHandle.getMaterialName() + "' and '"
                    + buildMaterialHandle.getMaterialName() + "' are both the \"common_block\" one.");

        this.blockBuildMaterialHandle = buildMaterialHandle;
    }

    // Accessible \\

    public BuildMaterialHandle getCommonMaterial() {
        return commonBuildSurfaceStruct.getMaterial();
    }

    public BuildMaterialHandle getMaterialOfBlock(BlockHandle blockHandle) {

        String blockName = blockHandle.getBlockName();
        BuildMaterialHandle buildMaterialHandle = blockName2Material.get(blockName);

        for (int end = blockName.lastIndexOf(WorldSetting.BLOCK_SIDED_NAME_SEPARATOR);
                buildMaterialHandle == null && end > 0;
                end = blockName.lastIndexOf(WorldSetting.BLOCK_SIDED_NAME_SEPARATOR, end - 1))
            buildMaterialHandle = blockName2Material.get(blockName.substring(0, end));

        return buildMaterialHandle != null ? buildMaterialHandle : blockBuildMaterialHandle;
    }

    public BuildSurfaceStruct getSurface(String textureName) {
        return textureName2Surface.getOrDefault(textureName, commonBuildSurfaceStruct);
    }

    public int getMaterialCount() {
        return materialID2MaterialHandle.size() - 1;
    }

    public short getMaterialIDFromMaterialName(String materialName) {

        BuildMaterialHandle buildMaterialHandle = RegistryUtility.getHandle(
                materialName2MaterialID, materialID2MaterialHandle, materialName);

        if (buildMaterialHandle == null)
            throwException("There is no build material \"" + materialName + "\".");

        return buildMaterialHandle.getMaterialID();
    }

    public BuildMaterialHandle getMaterialHandleFromMaterialID(short materialID) {
        return RegistryUtility.getHandle(materialID2MaterialHandle, materialID);
    }
}
