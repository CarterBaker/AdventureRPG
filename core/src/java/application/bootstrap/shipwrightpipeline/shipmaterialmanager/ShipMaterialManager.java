package application.bootstrap.shipwrightpipeline.shipmaterialmanager;

import application.bootstrap.shipwrightpipeline.shipmaterial.ShipMaterialHandle;
import application.bootstrap.shipwrightpipeline.shipmaterial.ShipSurfaceStruct;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShipMaterialManager extends ManagerPackage {

    /*
     * Owns the materials ships are built of and every surface that stands for one of them, so the drafting table that
     * weighs and draws a ship and the shipyard that asks for its timber read the same thing. A texture no material
     * claims is the common material's. Every material is loaded in awake(), before any ship is compiled.
     */

    // Palette
    private Object2IntOpenHashMap<String> materialName2MaterialID;
    private ObjectArrayList<ShipMaterialHandle> materialID2MaterialHandle;

    // Surfaces
    private Object2ObjectOpenHashMap<String, ShipSurfaceStruct> textureName2Surface;
    private ShipSurfaceStruct commonShipSurfaceStruct;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.materialName2MaterialID = RegistryUtility.createNameIndex();
        this.materialID2MaterialHandle = RegistryUtility.createPalette();

        // Surfaces
        this.textureName2Surface = new Object2ObjectOpenHashMap<>();

        create(ShipMaterialLoader.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();

        for (int i = 1; i < materialID2MaterialHandle.size(); i++)
            verifyFastening(materialID2MaterialHandle.get(i));

        if (commonShipSurfaceStruct == null)
            throwException("No ship material is the \"common\" one, which every surface no other claims is built of.");
    }

    private void verifyFastening(ShipMaterialHandle shipMaterialHandle) {
        if (shipMaterialHandle.isFastened()
                && !materialName2MaterialID.containsKey(shipMaterialHandle.getFasteningName()))
            throwException("Ship material '" + shipMaterialHandle.getMaterialName() + "' is fastened with '"
                    + shipMaterialHandle.getFasteningName() + "', which is no ship material.");
    }

    // Management \\

    short registerMaterialName(String materialName) {
        return (short) RegistryUtility.registerID(
                materialName2MaterialID, materialID2MaterialHandle, materialName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addMaterialHandle(ShipMaterialHandle shipMaterialHandle) {
        RegistryUtility.registerHandle(
                materialName2MaterialID, materialID2MaterialHandle, shipMaterialHandle.getMaterialName(),
                shipMaterialHandle, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addSurface(ShipSurfaceStruct shipSurfaceStruct) {
        if (textureName2Surface.put(shipSurfaceStruct.getTextureName(), shipSurfaceStruct) != null)
            throwException("Two ship materials claim the texture '" + shipSurfaceStruct.getTextureName() + "'.");
    }

    void setCommonSurface(ShipSurfaceStruct shipSurfaceStruct) {

        if (commonShipSurfaceStruct != null)
            throwException("Ship materials '" + commonShipSurfaceStruct.getMaterial().getMaterialName() + "' and '"
                    + shipSurfaceStruct.getMaterial().getMaterialName() + "' are both the \"common\" one.");

        this.commonShipSurfaceStruct = shipSurfaceStruct;
    }

    // Accessible \\

    public ShipSurfaceStruct getSurface(String textureName) {
        return textureName2Surface.getOrDefault(textureName, commonShipSurfaceStruct);
    }

    public int getMaterialCount() {
        return materialID2MaterialHandle.size() - 1;
    }

    public ShipMaterialHandle getMaterialHandleFromMaterialID(short materialID) {
        return RegistryUtility.getHandle(materialID2MaterialHandle, materialID);
    }
}
