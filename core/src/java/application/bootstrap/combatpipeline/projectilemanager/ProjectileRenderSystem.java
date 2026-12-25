package application.bootstrap.combatpipeline.projectilemanager;

import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.combatpipeline.projectile.ProjectileInstance;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ProjectileRenderSystem extends SystemPackage {

    /*
     * Draws every projectile still in flight or waiting to settle into a
     * window's world target, each with its own pooled item model. A
     * projectile is placed relative to the viewer's chunk, its shape's centre
     * on its position and turned by its tumble, and one beyond the viewer's
     * neighbouring chunks is skipped. pushItem() is the one way a loose item
     * is drawn, so a recording's thrown items look just as they flew. Held
     * projectiles are not drawn.
     */

    // Internal
    private RenderManager renderManager;
    private MaterialManager materialManager;
    private ItemModelManager itemModelManager;
    private ProjectileManager projectileManager;

    // Material
    private int equipmentMaterialID;

    // Scratch
    private Matrix4 modelScratch;
    private Matrix4 rotationScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.modelScratch = new Matrix4();
        this.rotationScratch = new Matrix4();
    }

    @Override
    protected void get() {

        // Internal
        this.renderManager = get(RenderManager.class);
        this.materialManager = get(MaterialManager.class);
        this.itemModelManager = get(ItemModelManager.class);
        this.projectileManager = get(ProjectileManager.class);
    }

    @Override
    protected void awake() {

        // Material
        this.equipmentMaterialID = materialManager.getMaterialIDFromMaterialName(
                ItemSetting.EQUIPMENT_ITEM_MATERIAL);
    }

    // Render \\

    public void pushProjectiles(
            WorldHandle worldHandle,
            long viewerChunkCoordinate,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {

        if (projectileManager.isHeld())
            return;

        ObjectArrayList<ProjectileInstance> projectiles = projectileManager.getProjectiles();

        for (int i = 0; i < projectiles.size(); i++) {

            ProjectileInstance projectileInstance = projectiles.get(i);

            if (projectileInstance.getWorldHandle() != worldHandle)
                continue;

            pushItem(
                    projectileInstance.getItemInstance().getItemDefinitionHandle(),
                    projectileInstance.getItemInstance().getLook(),
                    worldHandle,
                    viewerChunkCoordinate,
                    projectileInstance.getWorldPositionStruct().getChunkCoordinate(),
                    projectileInstance.getWorldPositionStruct().getPosition(),
                    projectileInstance.getOrientation(),
                    fboInstance,
                    windowInstance);
        }
    }

    public void pushItem(
            ItemDefinitionHandle itemDefinitionHandle,
            long look,
            WorldHandle worldHandle,
            long viewerChunkCoordinate,
            long chunkCoordinate,
            Vector3 position,
            Quaternion orientation,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {

        if (!composeModelMatrix(itemDefinitionHandle, worldHandle, viewerChunkCoordinate, chunkCoordinate, position,
                orientation))
            return;

        for (int mesh = 0; mesh < itemModelManager.getMeshCount(itemDefinitionHandle); mesh++) {

            ModelInstance modelInstance = itemModelManager.acquireModel(
                    itemDefinitionHandle, look, mesh, equipmentMaterialID);

            modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_ITEM_MODEL, modelScratch);
            renderManager.pushRenderCall(
                    modelInstance, fboInstance, ItemSetting.EQUIPMENT_RENDER_DEPTH, windowInstance);
        }
    }

    private boolean composeModelMatrix(
            ItemDefinitionHandle itemDefinitionHandle,
            WorldHandle worldHandle,
            long viewerChunkCoordinate,
            long chunkCoordinate,
            Vector3 position,
            Quaternion orientation) {

        long delta = WorldWrapUtility.unwrapToGridCoordinate(worldHandle, viewerChunkCoordinate, chunkCoordinate);
        int deltaX = Coordinate2Long.unpackX(delta);
        int deltaZ = Coordinate2Long.unpackY(delta);

        if (Math.abs(deltaX) > CombatSetting.PROJECTILE_RENDER_CHUNK_RADIUS
                || Math.abs(deltaZ) > CombatSetting.PROJECTILE_RENDER_CHUNK_RADIUS)
            return false;

        ItemShapeStruct itemShapeStruct = itemDefinitionHandle.getShape();
        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        modelScratch.set(
                1, 0, 0, deltaX * EngineSetting.CHUNK_SIZE + position.x,
                0, 1, 0, position.y,
                0, 0, 1, deltaZ * EngineSetting.CHUNK_SIZE + position.z,
                0, 0, 0, 1)
                .multiply(orientation.toMatrix(rotationScratch))
                .multiply(
                        1, 0, 0, -(itemShapeStruct.getOffsetX() + itemShapeStruct.getSizeX()
                        * EngineSetting.HALF) / resolution,
                        0, 1, 0, -(itemShapeStruct.getOffsetY() + itemShapeStruct.getSizeY()
                        * EngineSetting.HALF) / resolution,
                        0, 0, 1, -(itemShapeStruct.getOffsetZ() + itemShapeStruct.getSizeZ()
                        * EngineSetting.HALF) / resolution,
                        0, 0, 0, 1);

        return true;
    }
}
