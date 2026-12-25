package editor.bootstrap.commandpipeline.commandmanager;

import application.bootstrap.geometrypipeline.mesh.MeshData;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.itempipeline.util.InventoryViewUtility;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.render.MaskStruct;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.commandpipeline.CommandSetting;
import editor.bootstrap.commandpipeline.command.CommandConsoleTileGridStruct;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CommandConsoleTileRenderSystem extends SystemPackage {

    /*
     * Draws each tile's icon into this window's own target, composited over
     * the command console's menu, items and vehicles alike turned to the same
     * three-quarter view the inventory's slots show. An item draws through
     * the inventory's transforms and item material; a vehicle is fitted to
     * its model grid's bounds and drawn as it sails, every moving part at
     * rest, with a material that repeats each part's texture once per block
     * as the world does. Icons are clipped to where their grid shows inside
     * the command tree, so a scrolled tree never draws past its edges, and
     * every draw takes a model of its own from ItemModelManager.
     */

    // Internal
    private ItemModelManager itemModelManager;
    private MaterialManager materialManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;
    private CommandConsolePanelSystem commandConsolePanelSystem;
    private CommandConsoleTileGridSystem commandConsoleTileGridSystem;

    // Render Target
    private FBOInstance fboInstance;

    // Resources
    private int itemMaterialID;
    private int vehicleMaterialID;

    // Scratch
    private Matrix4 projection;
    private Matrix4 transform;
    private MaskStruct maskStruct;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.projection = new Matrix4();
        this.transform = new Matrix4();
        this.maskStruct = new MaskStruct();
    }

    @Override
    protected void get() {

        this.itemModelManager = get(ItemModelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
        this.commandConsolePanelSystem = get(CommandConsolePanelSystem.class);
        this.commandConsoleTileGridSystem = get(CommandConsoleTileGridSystem.class);
    }

    @Override
    protected void awake() {

        // Render Target
        this.fboInstance = fboManager.cloneFbo(RenderSetting.FBO_INVENTORY, context.getWindow());

        // Resources
        this.itemMaterialID = materialManager.getMaterialIDFromMaterialName(ItemSetting.INVENTORY_ITEM_MATERIAL);
        this.vehicleMaterialID = materialManager.getMaterialIDFromMaterialName(VehicleSetting.VEHICLE_MATERIAL_ICON);
    }

    // Render \\

    @Override
    protected void render() {

        ObjectArrayList<CommandConsoleTileGridStruct<ItemDefinitionHandle>> itemGrids =
                commandConsoleTileGridSystem.getItemGrids();
        ObjectArrayList<CommandConsoleTileGridStruct<VehicleHandle>> vehicleGrids =
                commandConsoleTileGridSystem.getVehicleGrids();
        WindowInstance windowInstance = context.getWindow();

        if (itemGrids.isEmpty() && vehicleGrids.isEmpty())
            return;

        InventoryViewUtility.composeProjection(windowInstance.getWidth(), windowInstance.getHeight(), projection);
        renderManager.ensureFboRendered(fboInstance, windowInstance);

        ElementInstance elementInstance = commandConsolePanelSystem.getCommandConsoleMenu()
                .getEntryPoint(CommandSetting.COMMAND_CONSOLE_ENTRY_COMMAND_TREE);

        for (int i = 0; i < itemGrids.size(); i++)
            if (clipTo(itemGrids.get(i).getGridElement(), elementInstance))
                pushItemGrid(itemGrids.get(i), windowInstance);

        for (int i = 0; i < vehicleGrids.size(); i++)
            if (clipTo(vehicleGrids.get(i).getGridElement(), elementInstance))
                pushVehicleGrid(vehicleGrids.get(i), windowInstance);

        fboRenderSystem.pushFbo(fboInstance, RenderSetting.LAYER_INVENTORY, windowInstance);
    }

    private void pushItemGrid(
            CommandConsoleTileGridStruct<ItemDefinitionHandle> commandConsoleTileGridStruct,
            WindowInstance windowInstance) {
        for (int i = 0; i < commandConsoleTileGridStruct.getTileCount(); i++) {

            ElementInstance elementInstance = commandConsoleTileGridStruct.getIconElement(i);

            if (!isVisible(elementInstance))
                continue;

            ItemDefinitionHandle itemDefinitionHandle = commandConsoleTileGridStruct.getEntry(i);

            InventoryViewUtility.composeIconMatrix(
                    elementInstance.getComputedLeft() + elementInstance.getComputedW() * EngineSetting.HALF,
                    elementInstance.getComputedTop() + elementInstance.getComputedH() * EngineSetting.HALF,
                    Math.min(elementInstance.getComputedW(), elementInstance.getComputedH()),
                    itemDefinitionHandle.getShape(),
                    transform);

            for (int mesh = 0; mesh < itemModelManager.getMeshCount(itemDefinitionHandle); mesh++)
                pushMesh(itemModelManager.getMeshHandle(itemDefinitionHandle, ItemSetting.ITEM_LOOK_DEFAULT, mesh)
                        .getMeshData(), itemMaterialID, windowInstance);
        }
    }

    private void pushVehicleGrid(
            CommandConsoleTileGridStruct<VehicleHandle> commandConsoleTileGridStruct,
            WindowInstance windowInstance) {
        for (int i = 0; i < commandConsoleTileGridStruct.getTileCount(); i++) {

            ElementInstance elementInstance = commandConsoleTileGridStruct.getIconElement(i);

            if (!isVisible(elementInstance))
                continue;

            VehicleHandle vehicleHandle = commandConsoleTileGridStruct.getEntry(i);

            InventoryViewUtility.composeIconMatrix(
                    elementInstance.getComputedLeft() + elementInstance.getComputedW() * EngineSetting.HALF,
                    elementInstance.getComputedTop() + elementInstance.getComputedH() * EngineSetting.HALF,
                    Math.min(elementInstance.getComputedW(), elementInstance.getComputedH()),
                    vehicleHandle.getMinX(),
                    vehicleHandle.getMinY(),
                    vehicleHandle.getMinZ(),
                    vehicleHandle.getMaxX() - vehicleHandle.getMinX(),
                    vehicleHandle.getMaxY() - vehicleHandle.getMinY(),
                    vehicleHandle.getMaxZ() - vehicleHandle.getMinZ(),
                    transform);

            pushVehicle(vehicleHandle, windowInstance);
        }
    }

    // Draw \\

    private void pushVehicle(VehicleHandle vehicleHandle, WindowInstance windowInstance) {

        ObjectArrayList<MeshInstance> hullMeshes = vehicleHandle.getHullMeshes();

        for (int i = 0; i < hullMeshes.size(); i++)
            pushMesh(hullMeshes.get(i).getMeshData(), vehicleMaterialID, windowInstance);

        for (int partIndex = 0; partIndex < vehicleHandle.getPartCount(); partIndex++) {

            VehiclePartStruct vehiclePartStruct = vehicleHandle.getPart(partIndex);

            if (vehiclePartStruct.getRole().isStatic())
                continue;

            ObjectArrayList<MeshInstance> meshes = vehiclePartStruct.getMeshes();

            for (int i = 0; i < meshes.size(); i++)
                pushMesh(meshes.get(i).getMeshData(), vehicleMaterialID, windowInstance);
        }
    }

    private void pushMesh(MeshData meshData, int materialID, WindowInstance windowInstance) {

        ModelInstance modelInstance = itemModelManager.acquireModel(meshData, materialID);

        modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_INVENTORY_PROJECTION, projection);
        modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_INVENTORY_MODEL, transform);
        modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_INVENTORY_TINT, ItemSetting.INVENTORY_TINT_NONE);

        renderManager.pushRenderCall(
                modelInstance, fboInstance, CommandSetting.COMMAND_CONSOLE_DEPTH_TILE_ICON, maskStruct, windowInstance);
    }

    // Utility \\

    private boolean clipTo(ElementInstance elementInstance, ElementInstance treeElementInstance) {

        int left = (int) Math.max(elementInstance.getComputedLeft(), treeElementInstance.getComputedLeft());
        int top = (int) Math.max(elementInstance.getComputedTop(), treeElementInstance.getComputedTop());
        int right = (int) Math.min(
                elementInstance.getComputedLeft() + elementInstance.getComputedW(),
                treeElementInstance.getComputedLeft() + treeElementInstance.getComputedW());
        int bottom = (int) Math.min(
                elementInstance.getComputedTop() + elementInstance.getComputedH(),
                treeElementInstance.getComputedTop() + treeElementInstance.getComputedH());

        if (right <= left || bottom <= top)
            return false;

        maskStruct.set(left, top, right - left, bottom - top);

        return true;
    }

    private boolean isVisible(ElementInstance elementInstance) {
        return elementInstance.getComputedW() > 0f
                && elementInstance.getComputedH() > 0f
                && elementInstance.getComputedLeft() < maskStruct.getX() + maskStruct.getW()
                && elementInstance.getComputedLeft() + elementInstance.getComputedW() > maskStruct.getX()
                && elementInstance.getComputedTop() < maskStruct.getY() + maskStruct.getH()
                && elementInstance.getComputedTop() + elementInstance.getComputedH() > maskStruct.getY();
    }
}
