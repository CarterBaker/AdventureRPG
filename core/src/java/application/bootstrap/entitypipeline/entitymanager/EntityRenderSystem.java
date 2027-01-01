package application.bootstrap.entitypipeline.entitymanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.animationtree.AnimationFollowerStruct;
import application.bootstrap.entitypipeline.appearance.AppearanceHandle;
import application.bootstrap.entitypipeline.appearance.AppearanceIsolationStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.entitypipeline.feature.FeatureHandle;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.entitypipeline.inventory.EquipmentAnchorStruct;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.race.BodyPartStruct;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.entitypipeline.race.RaceGenderStruct;
import application.bootstrap.entitypipeline.remains.RemainsInstance;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedAppearanceStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedBoneMaskStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedMaskMode;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedOverlayStruct;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemWornModelStruct;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.physicspipeline.ragdoll.RagdollStruct;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texture.TextureTileSetStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

public class EntityRenderSystem extends SystemPackage {

    /*
     * The single entry point for drawing animated characters. Resets the shared skinned buffers once per frame, then
     * pushCharacter() builds a character's model matrix from its footprint, yaw and size, placed relative to the chunk
     * the viewer stands in across the world's wrap, plays its face, packs its appearance and the overlays its model
     * places into its palette row, and submits its body, worn features and equipment as skinned and rigid draws, the
     * body and its material those of the gender it wears, each feature with its own material when it names one. Gear
     * with a model worn on the character's rig is skinned by the body's own bones, its morphs following the body's, and
     * the body bones it covers are cut from the body beneath it; any other gear rides its anchor rigidly. A feature or
     * worn model on a rig of its own that follows the body's is skinned by its follower's pose instead, the mask and
     * the bones its springs carry laid onto that rig. Seen from its own eyes, its head and everything the head carries
     * is masked away. pushRemains() draws one of the dead the same way, as much of it as is still there, with the
     * places it was cut told to its shader. pushPreview() draws a posed character outside any world for editors, as
     * much of it as the editor isolates, every feature material swapped for the viewport's own copy so no two viewports
     * share a skinned batch. Runtime code never touches the skinned buffers directly.
     */

    // Internal
    private RenderManager renderManager;
    private MaterialManager materialManager;
    private ItemModelManager itemModelManager;
    private TextureManager textureManager;

    // Equipment
    private int equipmentMaterialID;
    private Vector3 unitScale;

    // Scratch
    private Vector3 positionScratch;
    private Vector3 rotationScratch;
    private Vector3 scaleScratch;
    private Matrix4 modelMatrixScratch;
    private Matrix4 matrixScratchA;
    private Matrix4 matrixScratchB;
    private SkinnedAppearanceStruct skinnedAppearanceStruct;
    private SkinnedBoneMaskStruct noSkinnedBoneMaskStruct;
    private AppearanceIsolationStruct wholeAppearanceIsolationStruct;
    private AppearanceIsolationStruct headlessAppearanceIsolationStruct;
    private SkinnedBoneMaskStruct bodyScratchSkinnedBoneMaskStruct;
    private SkinnedBoneMaskStruct followerScratchSkinnedBoneMaskStruct;
    private Matrix4 anchorScratch;
    private Matrix4 equipmentScratch;

    // Texture
    private TextureTileSetStruct scratchTextureTileSetStruct;
    private TextureTileSetStruct previewTilesTextureTileSetStruct;
    private int previewUser;
    private int frame;
    private int previewFrame;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.positionScratch = new Vector3();
        this.rotationScratch = new Vector3();
        this.scaleScratch = new Vector3();
        this.modelMatrixScratch = new Matrix4();
        this.matrixScratchA = new Matrix4();
        this.matrixScratchB = new Matrix4();
        this.skinnedAppearanceStruct = new SkinnedAppearanceStruct();
        this.noSkinnedBoneMaskStruct = new SkinnedBoneMaskStruct();
        this.wholeAppearanceIsolationStruct = new AppearanceIsolationStruct();
        this.headlessAppearanceIsolationStruct = new AppearanceIsolationStruct();
        this.bodyScratchSkinnedBoneMaskStruct = new SkinnedBoneMaskStruct();
        this.followerScratchSkinnedBoneMaskStruct = new SkinnedBoneMaskStruct();

        for (FeatureSlot featureSlot : FeatureSlot.VALUES)
            headlessAppearanceIsolationStruct.setFeature(featureSlot, true, true);

        this.anchorScratch = new Matrix4();
        this.equipmentScratch = new Matrix4();

        // Texture
        this.scratchTextureTileSetStruct = new TextureTileSetStruct();
        this.previewTilesTextureTileSetStruct = new TextureTileSetStruct();
        this.previewUser = EngineSetting.INDEX_NOT_FOUND;

        // Equipment
        this.unitScale = new Vector3(1f, 1f, 1f);
    }

    @Override
    protected void get() {

        this.renderManager = get(RenderManager.class);
        this.materialManager = get(MaterialManager.class);
        this.itemModelManager = get(ItemModelManager.class);
        this.textureManager = get(TextureManager.class);
    }

    @Override
    protected void awake() {
        this.equipmentMaterialID = materialManager.getMaterialIDFromMaterialName(
                ItemSetting.EQUIPMENT_ITEM_MATERIAL);
    }

    @Override
    protected void render() {

        renderManager.clearSkinnedBuffers();
        frame++;

        if (previewUser != EngineSetting.INDEX_NOT_FOUND && previewFrame < frame - 1) {
            textureManager.removeTextureUser(previewUser);
            this.previewUser = EngineSetting.INDEX_NOT_FOUND;
        }
    }

    // Character Push \\

    public void pushCharacter(
            EntityInstance entityInstance,
            boolean hideHead,
            long viewerChunkCoordinate,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {

        RaceData raceData = entityInstance.getRaceData();
        RaceGenderStruct raceGenderStruct = entityInstance.getRaceGender();
        AppearanceHandle appearanceHandle = entityInstance.getAppearanceHandle();
        Matrix4[] skinningMatrices = entityInstance.getAnimationStateHandle().getSkinningMatrices();

        boolean headless = hideHead && entityInstance.hasAppearance();
        SkinnedBoneMaskStruct skinnedBoneMaskStruct = headless ? raceData.getAppearanceData().getHeadMask()
                : noSkinnedBoneMaskStruct;

        composeModelMatrix(entityInstance, viewerChunkCoordinate);
        refreshTextureUser(entityInstance);
        resolveAppearance(raceGenderStruct, appearanceHandle);
        pushBody(
                raceGenderStruct,
                appearanceHandle,
                raceGenderStruct.getMaterial(),
                resolveBodyMask(skinnedBoneMaskStruct, appearanceHandle),
                skinnedBoneMaskStruct,
                headless ? headlessAppearanceIsolationStruct : wholeAppearanceIsolationStruct,
                null,
                skinningMatrices,
                fboInstance,
                windowInstance);
        pushWorn(
                raceGenderStruct,
                appearanceHandle,
                raceGenderStruct.getMaterial(),
                skinnedBoneMaskStruct,
                headless ? headlessAppearanceIsolationStruct : wholeAppearanceIsolationStruct,
                null,
                skinningMatrices,
                fboInstance,
                windowInstance);
        pushEquipment(entityInstance, skinnedBoneMaskStruct, skinningMatrices, fboInstance, windowInstance);
    }

    public void pushRemains(
            RemainsInstance remainsInstance,
            long viewerChunkCoordinate,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {

        EntityInstance entityInstance = remainsInstance.getFigure();
        RaceGenderStruct raceGenderStruct = entityInstance.getRaceGender();
        AppearanceHandle appearanceHandle = entityInstance.getAppearanceHandle();
        Matrix4[] skinningMatrices = entityInstance.getAnimationStateHandle().getSkinningMatrices();
        SkinnedBoneMaskStruct skinnedBoneMaskStruct = remainsInstance.getBoneMask();
        AppearanceIsolationStruct appearanceIsolationStruct = remainsInstance.isWhole()
                ? wholeAppearanceIsolationStruct : headlessAppearanceIsolationStruct;

        composeModelMatrix(entityInstance, viewerChunkCoordinate);
        refreshTextureUser(entityInstance);
        resolveAppearance(raceGenderStruct, appearanceHandle);
        resolveCuts(remainsInstance, viewerChunkCoordinate);
        pushBody(
                raceGenderStruct,
                appearanceHandle,
                raceGenderStruct.getMaterial(),
                resolveBodyMask(skinnedBoneMaskStruct, appearanceHandle),
                skinnedBoneMaskStruct,
                appearanceIsolationStruct,
                null,
                skinningMatrices,
                fboInstance,
                windowInstance);
        pushWorn(
                raceGenderStruct,
                appearanceHandle,
                raceGenderStruct.getMaterial(),
                skinnedBoneMaskStruct,
                appearanceIsolationStruct,
                null,
                skinningMatrices,
                fboInstance,
                windowInstance);
        pushEquipment(entityInstance, skinnedBoneMaskStruct, skinningMatrices, fboInstance, windowInstance);
    }

    private void resolveCuts(RemainsInstance remainsInstance, long viewerChunkCoordinate) {

        if (remainsInstance.isWhole())
            return;

        RagdollStruct ragdollStruct = remainsInstance.getRagdoll();
        BodyPartStruct[] bodyParts = remainsInstance.getBodyParts();
        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                remainsInstance.getFigure().getWorldHandle(),
                viewerChunkCoordinate,
                remainsInstance.getChunkCoordinate());

        for (int i = 0; i < bodyParts.length; i++) {

            if (!bodyParts[i].isSeverable() || remainsInstance.hasPart(i)
                    == remainsInstance.hasPart(bodyParts[i].getParentIndex()))
                continue;

            boolean onParent = !remainsInstance.hasPart(i);

            ragdollStruct.getJoint(i, onParent, positionScratch).add(
                    Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE,
                    0f,
                    Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE);
            skinnedAppearanceStruct.addCut(
                    positionScratch,
                    ragdollStruct.getCutFacing(i, onParent, rotationScratch),
                    bodyParts[i].getCutRadius() * ragdollStruct.getScale());
        }
    }

    public void pushPreview(
            RaceGenderStruct raceGenderStruct,
            AppearanceHandle appearanceHandle,
            Matrix4[] skinningMatrices,
            Matrix4 modelMatrix,
            MaterialInstance materialInstance,
            AppearanceIsolationStruct appearanceIsolationStruct,
            Object2ObjectOpenHashMap<MaterialInstance, MaterialInstance> featureMaterial2ViewMaterial,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {

        modelMatrixScratch.set(modelMatrix);
        refreshPreviewTiles(raceGenderStruct, appearanceHandle);
        resolveAppearance(raceGenderStruct, appearanceHandle);
        pushBody(
                raceGenderStruct,
                appearanceHandle,
                materialInstance,
                resolveBodyMask(appearanceIsolationStruct.getBoneMask(), appearanceHandle),
                appearanceIsolationStruct.getBoneMask(),
                appearanceIsolationStruct,
                featureMaterial2ViewMaterial,
                skinningMatrices,
                fboInstance,
                windowInstance);
        pushWorn(
                raceGenderStruct,
                appearanceHandle,
                materialInstance,
                appearanceIsolationStruct.getBoneMask(),
                appearanceIsolationStruct,
                featureMaterial2ViewMaterial,
                skinningMatrices,
                fboInstance,
                windowInstance);
    }

    private void pushBody(
            RaceGenderStruct raceGenderStruct,
            AppearanceHandle appearanceHandle,
            MaterialInstance materialInstance,
            SkinnedBoneMaskStruct bodySkinnedBoneMaskStruct,
            SkinnedBoneMaskStruct skinnedBoneMaskStruct,
            AppearanceIsolationStruct appearanceIsolationStruct,
            Object2ObjectOpenHashMap<MaterialInstance, MaterialInstance> featureMaterial2ViewMaterial,
            Matrix4[] skinningMatrices,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {

        skinnedAppearanceStruct.setBoneMask(bodySkinnedBoneMaskStruct);
        skinnedAppearanceStruct.setVariant(null, EngineSetting.INDEX_NOT_FOUND);

        if (appearanceIsolationStruct.isBodyShown())
            pushCharacterPart(raceGenderStruct.getMeshHandle(), materialInstance, skinningMatrices, fboInstance,
                    windowInstance);

        if (appearanceHandle == null)
            return;

        for (FeatureSlot featureSlot : FeatureSlot.VALUES) {

            FeatureHandle featureHandle = appearanceHandle.getShownFeature(featureSlot);

            if (featureHandle == null || !appearanceIsolationStruct.isFeatureShown(featureSlot))
                continue;

            skinnedAppearanceStruct.setVariant(featureHandle.getVariants(),
                    appearanceHandle.getShownFeatureVariant(featureSlot));
            pushWornPart(
                    featureHandle.getMeshHandle(),
                    featureHandle.hasMaterial()
                            ? resolveFeatureMaterial(featureHandle.getMaterial(), featureMaterial2ViewMaterial)
                            : materialInstance,
                    appearanceIsolationStruct.isFeatureMasked(featureSlot) ? skinnedBoneMaskStruct
                    : noSkinnedBoneMaskStruct,
                    appearanceHandle.getFeatureFollower(featureSlot),
                    raceGenderStruct.getRigHandle(),
                    skinningMatrices,
                    fboInstance,
                    windowInstance);
        }
    }

    private SkinnedBoneMaskStruct resolveBodyMask(
            SkinnedBoneMaskStruct skinnedBoneMaskStruct,
            AppearanceHandle appearanceHandle) {

        if (appearanceHandle == null || !appearanceHandle.isBodyCovered()
                || skinnedBoneMaskStruct.getMode() == SkinnedMaskMode.SHOW)
            return skinnedBoneMaskStruct;

        bodyScratchSkinnedBoneMaskStruct.set(skinnedBoneMaskStruct);

        if (skinnedBoneMaskStruct.getMode() == SkinnedMaskMode.SEVERED) {
            bodyScratchSkinnedBoneMaskStruct.removeBones(appearanceHandle.getCoveredBones());
            return bodyScratchSkinnedBoneMaskStruct;
        }

        bodyScratchSkinnedBoneMaskStruct.setMode(SkinnedMaskMode.HIDE);
        bodyScratchSkinnedBoneMaskStruct.addBones(appearanceHandle.getCoveredBones());

        return bodyScratchSkinnedBoneMaskStruct;
    }

    private void pushWorn(
            RaceGenderStruct raceGenderStruct,
            AppearanceHandle appearanceHandle,
            MaterialInstance materialInstance,
            SkinnedBoneMaskStruct skinnedBoneMaskStruct,
            AppearanceIsolationStruct appearanceIsolationStruct,
            Object2ObjectOpenHashMap<MaterialInstance, MaterialInstance> featureMaterial2ViewMaterial,
            Matrix4[] skinningMatrices,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {

        if (appearanceHandle == null || !appearanceIsolationStruct.isBodyShown())
            return;

        for (int boxIndex = 0; boxIndex < appearanceHandle.getWornModelCount(); boxIndex++) {

            ItemWornModelStruct itemWornModelStruct = appearanceHandle.getWornModel(boxIndex);

            if (itemWornModelStruct == null)
                continue;

            skinnedAppearanceStruct.setTileSwaps(appearanceHandle.getWornTileSwaps(boxIndex));
            skinnedAppearanceStruct.setMorphSources(
                    itemWornModelStruct.getMeshHandle(),
                    itemWornModelStruct.getMorphSources(raceGenderStruct.getMeshHandle()));
            pushWornPart(
                    itemWornModelStruct.getMeshHandle(),
                    itemWornModelStruct.hasMaterial()
                            ? resolveFeatureMaterial(itemWornModelStruct.getMaterial(), featureMaterial2ViewMaterial)
                            : materialInstance,
                    skinnedBoneMaskStruct,
                    appearanceHandle.getWornFollower(boxIndex),
                    raceGenderStruct.getRigHandle(),
                    skinningMatrices,
                    fboInstance,
                    windowInstance);
        }
    }

    private void pushWornPart(
            MeshHandle meshHandle,
            MaterialInstance materialInstance,
            SkinnedBoneMaskStruct skinnedBoneMaskStruct,
            AnimationFollowerStruct animationFollowerStruct,
            RigHandle rigHandle,
            Matrix4[] skinningMatrices,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {

        if (animationFollowerStruct == null) {
            skinnedAppearanceStruct.setBoneMask(skinnedBoneMaskStruct);
            pushCharacterPart(meshHandle, materialInstance, skinningMatrices, fboInstance, windowInstance);
            return;
        }

        followerScratchSkinnedBoneMaskStruct.follow(skinnedBoneMaskStruct, animationFollowerStruct.getRigHandle());
        skinnedAppearanceStruct.setBoneMask(followerScratchSkinnedBoneMaskStruct);
        skinnedAppearanceStruct.setSpringBones(animationFollowerStruct.getRigHandle().getSpringBoneMask());
        pushCharacterPart(meshHandle, materialInstance, animationFollowerStruct.getSkinningMatrices(), fboInstance,
                windowInstance);
        skinnedAppearanceStruct.setSpringBones(rigHandle.getSpringBoneMask());
    }

    private MaterialInstance resolveFeatureMaterial(
            MaterialInstance featureMaterialInstance,
            Object2ObjectOpenHashMap<MaterialInstance, MaterialInstance> featureMaterial2ViewMaterial) {

        if (featureMaterial2ViewMaterial == null)
            return featureMaterialInstance;

        MaterialInstance viewMaterialInstance = featureMaterial2ViewMaterial.get(featureMaterialInstance);

        if (viewMaterialInstance == null) {
            viewMaterialInstance = materialManager.cloneMaterial(featureMaterialInstance.getMaterialID());
            featureMaterial2ViewMaterial.put(featureMaterialInstance, viewMaterialInstance);
        }

        return viewMaterialInstance;
    }

    private void pushCharacterPart(
            MeshHandle meshHandle,
            MaterialInstance materialInstance,
            Matrix4[] skinningMatrices,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {
        renderManager.pushSkinnedCall(
                meshHandle,
                materialInstance,
                modelMatrixScratch,
                skinnedAppearanceStruct,
                skinningMatrices,
                fboInstance,
                windowInstance);
    }

    // Equipment \\

    private void pushEquipment(
            EntityInstance entityInstance,
            SkinnedBoneMaskStruct skinnedBoneMaskStruct,
            Matrix4[] skinningMatrices,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();
        EquipmentBoxStruct[] equipmentBoxes = inventoryHandle.getEquipmentBoxes();

        for (int i = 0; i < equipmentBoxes.length; i++) {

            EquipmentBoxStruct equipmentBoxStruct = equipmentBoxes[i];

            if (!isAnchored(entityInstance, equipmentBoxStruct))
                continue;

            ItemInstance itemInstance = inventoryHandle.getItem(equipmentBoxStruct);
            EquipmentAnchorStruct[] anchors = equipmentBoxStruct.getAnchors();

            for (int j = 0; j < anchors.length; j++) {

                EquipmentAnchorStruct equipmentAnchorStruct = anchors[j];

                if (skinnedBoneMaskStruct.isHidden(equipmentAnchorStruct.getBoneIndex()))
                    continue;

                composeAnchorMatrix(equipmentAnchorStruct, itemInstance.getItemDefinitionHandle(),
                        skinningMatrices[equipmentAnchorStruct.getBoneIndex()]);
                pushItem(itemInstance, fboInstance, windowInstance);
            }
        }
    }

    private void pushItem(ItemInstance itemInstance, FBOInstance fboInstance, WindowInstance windowInstance) {

        ItemDefinitionHandle itemDefinitionHandle = itemInstance.getItemDefinitionHandle();

        for (int mesh = 0; mesh < itemModelManager.getMeshCount(itemDefinitionHandle); mesh++) {

            ModelInstance modelInstance = itemModelManager.acquireModel(
                    itemDefinitionHandle, itemInstance.getLook(), mesh, equipmentMaterialID);

            modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_ITEM_MODEL, equipmentScratch);
            renderManager.pushRenderCall(modelInstance, fboInstance, ItemSetting.EQUIPMENT_RENDER_DEPTH,
                    windowInstance);
        }
    }

    private boolean isAnchored(EntityInstance entityInstance, EquipmentBoxStruct equipmentBoxStruct) {
        return entityInstance.getInventoryHandle().isShown(equipmentBoxStruct)
                && (!entityInstance.hasAppearance()
                || entityInstance.getAppearanceHandle().getWornModel(equipmentBoxStruct.getBoxIndex()) == null);
    }

    private void composeAnchorMatrix(
            EquipmentAnchorStruct equipmentAnchorStruct,
            ItemDefinitionHandle itemDefinitionHandle,
            Matrix4 skinningMatrix) {

        TransformUtility.composeLocal(
                equipmentAnchorStruct.getPosition(), equipmentAnchorStruct.getRotation(), equipmentAnchorStruct.isHeld()
                ? unitScale : equipmentAnchorStruct.getSize(),
                anchorScratch, matrixScratchA, matrixScratchB);

        if (!equipmentAnchorStruct.isHeld())
            multiplyFitPlacement(anchorScratch, itemDefinitionHandle.getShape());
        else if (itemDefinitionHandle.hasItemPattern())
            anchorScratch.multiply(itemDefinitionHandle.getItemPatternHandle().getGripMatrix());
        else
            multiplyGripPlacement(anchorScratch, itemDefinitionHandle.getShape());

        equipmentScratch
                .set(modelMatrixScratch)
                .multiply(skinningMatrix)
                .multiply(anchorScratch);
    }

    private void multiplyGripPlacement(Matrix4 out, ItemShapeStruct itemShapeStruct) {

        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        float largest = Math.max(itemShapeStruct.getSizeX(),
                Math.max(itemShapeStruct.getSizeY(), itemShapeStruct.getSizeZ()));
        float scale = Math.min(1f, resolution / largest) / resolution;

        out.multiply(
                scale * resolution, 0, 0,
                -(itemShapeStruct.getOffsetX() + itemShapeStruct.getSizeX() * EngineSetting.HALF) * scale,
                0, scale * resolution, 0,
                -(itemShapeStruct.getOffsetY() + itemShapeStruct.getSizeY() * EngineSetting.HALF) * scale,
                0, 0, scale * resolution, -itemShapeStruct.getOffsetZ() * scale,
                0, 0, 0, 1);
    }

    private void multiplyFitPlacement(Matrix4 out, ItemShapeStruct itemShapeStruct) {

        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        float scaleX = resolution / itemShapeStruct.getSizeX();
        float scaleY = resolution / itemShapeStruct.getSizeY();
        float scaleZ = resolution / itemShapeStruct.getSizeZ();

        out.multiply(
                scaleX, 0, 0,
                -(itemShapeStruct.getOffsetX() + itemShapeStruct.getSizeX()
                * EngineSetting.HALF) / itemShapeStruct.getSizeX(),
                0, scaleY, 0,
                -(itemShapeStruct.getOffsetY() + itemShapeStruct.getSizeY()
                * EngineSetting.HALF) / itemShapeStruct.getSizeY(),
                0, 0, scaleZ,
                -(itemShapeStruct.getOffsetZ() + itemShapeStruct.getSizeZ()
                * EngineSetting.HALF) / itemShapeStruct.getSizeZ(),
                0, 0, 0, 1);
    }

    // Model Matrix \\

    private void composeModelMatrix(EntityInstance entityInstance, long viewerChunkCoordinate) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = entityInstance.getSize();
        float scale = size.y / entityInstance.getRaceData().getModelHeight();
        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                entityInstance.getWorldHandle(),
                viewerChunkCoordinate,
                entityInstance.getWorldPositionStruct().getChunkCoordinate());

        positionScratch.set(
                Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE + position.x + size.x * EngineSetting.HALF,
                position.y + entityStateHandle.getGroundOffset(),
                Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE + position.z + size.z * EngineSetting.HALF);
        rotationScratch.set(0f, entityStateHandle.getBodyYaw(), 0f);
        scaleScratch.set(scale, scale, scale);

        TransformUtility.composeLocal(
                positionScratch, rotationScratch, scaleScratch,
                modelMatrixScratch, matrixScratchA, matrixScratchB);
    }

    // Texture \\

    private void refreshTextureUser(EntityInstance entityInstance) {

        int user = entityInstance.getTextureUser();

        if (user == EngineSetting.INDEX_NOT_FOUND)
            return;

        scratchTextureTileSetStruct.clear();
        collectCharacterTiles(entityInstance.getRaceGender(), entityInstance.getAppearanceHandle(),
                scratchTextureTileSetStruct);
        collectEquipmentTiles(entityInstance, scratchTextureTileSetStruct);

        TextureTileSetStruct textureTileSetStruct = entityInstance.getTextureTiles();

        if (!scratchTextureTileSetStruct.getTileIDs().equals(textureTileSetStruct.getTileIDs())) {
            textureTileSetStruct.clear();
            textureTileSetStruct.addAll(scratchTextureTileSetStruct);
            textureManager.setTextureUserTiles(user, textureTileSetStruct.getTileIDs());
        }

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        float reach = EntitySetting.TEXTURE_ENTITY_REACH_BLOCKS;
        float x = Coordinate2Long.unpackX(worldPositionStruct.getChunkCoordinate()) * (float) EngineSetting.CHUNK_SIZE
                + worldPositionStruct.getPosition().x;
        float z = Coordinate2Long.unpackY(worldPositionStruct.getChunkCoordinate()) * (float) EngineSetting.CHUNK_SIZE
                + worldPositionStruct.getPosition().z;

        textureManager.setTextureUserBounds(user, x - reach, z - reach, x + reach, z + reach);
    }

    private void refreshPreviewTiles(RaceGenderStruct raceGenderStruct, AppearanceHandle appearanceHandle) {

        if (previewFrame != frame)
            previewTilesTextureTileSetStruct.clear();

        this.previewFrame = frame;
        scratchTextureTileSetStruct.clear();
        scratchTextureTileSetStruct.addAll(previewTilesTextureTileSetStruct);
        collectCharacterTiles(raceGenderStruct, appearanceHandle, scratchTextureTileSetStruct);

        if (previewUser == EngineSetting.INDEX_NOT_FOUND) {
            previewTilesTextureTileSetStruct.addAll(scratchTextureTileSetStruct);
            this.previewUser = textureManager.registerScreenTextureUser(previewTilesTextureTileSetStruct.getTileIDs());
            return;
        }

        if (scratchTextureTileSetStruct.getTileIDs().equals(previewTilesTextureTileSetStruct.getTileIDs()))
            return;

        previewTilesTextureTileSetStruct.clear();
        previewTilesTextureTileSetStruct.addAll(scratchTextureTileSetStruct);
        textureManager.setTextureUserTiles(previewUser, previewTilesTextureTileSetStruct.getTileIDs());
    }

    private void collectCharacterTiles(
            RaceGenderStruct raceGenderStruct,
            AppearanceHandle appearanceHandle,
            TextureTileSetStruct textureTileSetStruct) {

        textureTileSetStruct.addAll(raceGenderStruct.getMeshHandle().getTiles());

        if (appearanceHandle == null)
            return;

        for (int i = 0; i < appearanceHandle.getAppearanceData().getLayerCount(); i++) {

            SkinnedOverlayStruct skinnedOverlayStruct = raceGenderStruct.getOverlay(i);

            if (skinnedOverlayStruct != null)
                textureTileSetStruct.add(skinnedOverlayStruct.getTile(appearanceHandle.getOverlayStyle(i)));
        }

        for (FeatureSlot featureSlot : FeatureSlot.VALUES) {

            FeatureHandle featureHandle = appearanceHandle.getShownFeature(featureSlot);

            if (featureHandle == null)
                continue;

            textureTileSetStruct.addAll(featureHandle.getMeshHandle().getTiles());

            if (featureHandle.getVariants() != null)
                textureTileSetStruct.add(
                        featureHandle.getVariants().getTile(appearanceHandle.getShownFeatureVariant(featureSlot)));
        }

        for (int boxIndex = 0; boxIndex < appearanceHandle.getWornModelCount(); boxIndex++)
            if (appearanceHandle.getWornModel(boxIndex) != null) {
                textureTileSetStruct.addAll(appearanceHandle.getWornModel(boxIndex).getMeshHandle().getTiles());
                appearanceHandle.getWornTileSwaps(boxIndex).collectTiles(textureTileSetStruct);
            }
    }

    private void collectEquipmentTiles(EntityInstance entityInstance, TextureTileSetStruct textureTileSetStruct) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();
        EquipmentBoxStruct[] equipmentBoxes = inventoryHandle.getEquipmentBoxes();

        for (int i = 0; i < equipmentBoxes.length; i++) {

            if (equipmentBoxes[i].getAnchors().length == 0 || !isAnchored(entityInstance, equipmentBoxes[i]))
                continue;

            ItemInstance itemInstance = inventoryHandle.getItem(equipmentBoxes[i]);

            itemModelManager.collectTiles(
                    itemInstance.getItemDefinitionHandle(), itemInstance.getLook(), textureTileSetStruct);
        }
    }

    // Appearance \\

    private void resolveAppearance(RaceGenderStruct raceGenderStruct, AppearanceHandle appearanceHandle) {

        skinnedAppearanceStruct.reset();
        skinnedAppearanceStruct.setSpringBones(raceGenderStruct.getRigHandle().getSpringBoneMask());

        if (appearanceHandle != null)
            appearanceHandle.writeAppearance(skinnedAppearanceStruct, raceGenderStruct);
    }
}
