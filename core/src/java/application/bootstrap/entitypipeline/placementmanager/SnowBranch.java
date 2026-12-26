package application.bootstrap.entitypipeline.placementmanager;

import application.bootstrap.combatpipeline.combat.BlowStruct;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.weatherpipeline.snow.SnowHandle;
import application.bootstrap.weatherpipeline.snow.SnowPressStruct;
import application.bootstrap.weatherpipeline.snowmanager.SnowManager;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.particlemanager.PuffManager;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Direction3Vector;

class SnowBranch extends BranchPackage {

    /*
     * Takes up the snow lying on the ground for PlacementManager. The tool the snow's own block names digs it half a
     * block square and half a block deep at a stroke, and every half block of it dug yields one piece of that block,
     * what a stroke leaves over counting toward the next. A bare hand, or one already holding some, takes a snowball,
     * from lying snow or from a block of it, leaving a small hollow and never breaking it. Any other blow passes
     * through to the ground.
     */

    // Internal
    private SnowManager snowManager;
    private PuffManager puffManager;
    private BlockManager blockManager;
    private ItemManager itemManager;
    private ItemDefinitionManager itemDefinitionManager;
    private SoundCueManager soundCueManager;
    private BlockBranch blockBranch;

    // Target
    private SnowHandle snowHandle;
    private BlockHandle blockHandle;
    private float standing;

    // Gathered
    private EntityInstance diggerEntityInstance;
    private float gathered;

    // Scratch
    private SnowPressStruct snowPressStruct;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.snowPressStruct = new SnowPressStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.snowManager = get(SnowManager.class);
        this.puffManager = get(PuffManager.class);
        this.blockManager = get(BlockManager.class);
        this.itemManager = get(ItemManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.soundCueManager = get(SoundCueManager.class);
        this.blockBranch = get(BlockBranch.class);
    }

    // Dig \\

    boolean tryDig(BlowStruct blowStruct, BlockCastStruct blockCastStruct) {

        EntityInstance entityInstance = blowStruct.getSource();

        if (blowStruct.isThrown() || !findSnow(entityInstance.getWorldHandle(), blockCastStruct))
            return false;

        if (!digs(blowStruct.getItem()))
            return false;

        if (entityInstance != diggerEntityInstance) {
            diggerEntityInstance = entityInstance;
            gathered = 0f;
        }

        float dug = Math.min(standing, GeometrySetting.SUB_BLOCK_SIZE);

        snowPressStruct.shape(EntitySetting.SNOW_DIG_HALF_BLOCKS, EntitySetting.SNOW_DIG_HALF_BLOCKS, true,
                standing - dug);
        press(entityInstance.getWorldHandle(), blockCastStruct, EntitySetting.SNOW_DIG_FLAKES,
                EntitySetting.SNOW_DIG_FLAKE_SPEED);
        soundCueManager.playCueAt(
                snowHandle.getSoundSurface().getDigCueID(), 1f, entityInstance.getWorldHandle(),
                entityInstance.getWorldPositionStruct());

        gathered += dug;

        if (gathered >= GeometrySetting.SUB_BLOCK_SIZE - EngineSetting.SUB_VOXEL_SIZE) {
            gathered = 0f;
            blockBranch.yieldPiece(blowStruct, blockCastStruct, blockHandle);
        }

        return true;
    }

    boolean canDig(EntityInstance entityInstance, ItemInstance itemInstance, BlockCastStruct blockCastStruct) {
        return findSnow(entityInstance.getWorldHandle(), blockCastStruct) && digs(itemInstance);
    }

    private boolean digs(ItemInstance itemInstance) {
        return itemInstance != null
                && itemInstance.getItemDefinitionHandle().getToolTypeID() == blockHandle.getRequiredToolTypeID();
    }

    // Gather \\

    boolean tryGather(EntityInstance entityInstance, BlockCastStruct blockCastStruct) {

        if (!blockCastStruct.isHit())
            return false;

        WorldHandle worldHandle = entityInstance.getWorldHandle();
        boolean lying = findSnow(worldHandle, blockCastStruct);

        if (snowHandle == null || !lying && blockCastStruct.getBlock() != blockHandle)
            return false;

        ItemDefinitionHandle itemDefinitionHandle =
                itemDefinitionManager.getItemHandleFromItemName(snowHandle.getBallItemName());
        ItemInstance itemInstance = entityInstance.getInventoryHandle().getMainHand();

        if (itemInstance == null) {

            if (!entityInstance.getInventoryHandle().hold(itemManager.createItem(itemDefinitionHandle)))
                return false;
        } else if (itemInstance.getItemDefinitionHandle() == itemDefinitionHandle && itemInstance.getStackRoom() > 0)
            itemInstance.setStackCount(itemInstance.getStackCount() + 1);
        else
            return false;

        if (lying) {
            snowPressStruct.shape(EntitySetting.SNOW_GATHER_HALF_BLOCKS, EntitySetting.SNOW_GATHER_HALF_BLOCKS, false,
                    Math.max(0f, standing - EntitySetting.SNOW_GATHER_DEPTH_BLOCKS));
            press(worldHandle, blockCastStruct, EntitySetting.SNOW_GATHER_FLAKES,
                    EntitySetting.SNOW_GATHER_FLAKE_SPEED);
        }

        soundCueManager.playCueAt(
                snowHandle.getSoundSurface().getPlaceCueID(), 1f, worldHandle,
                entityInstance.getWorldPositionStruct());

        return true;
    }

    // Lying \\

    private boolean findSnow(WorldHandle worldHandle, BlockCastStruct blockCastStruct) {

        resolveSnow(snowManager.findSnowHandle(worldHandle));

        if (snowHandle == null || blockCastStruct.getHitFace() != Direction3Vector.UP)
            return false;

        int octant = blockCastStruct.getHitOctant();
        float x = blockCastStruct.getBlockX()
                + (SubBlockUtility.getOctantX(octant) + EngineSetting.HALF) * GeometrySetting.SUB_BLOCK_SIZE;
        float y = blockCastStruct.getSubChunkY() * EngineSetting.CHUNK_SIZE + blockCastStruct.getBlockY()
                + (SubBlockUtility.getOctantY(octant) + 1) * GeometrySetting.SUB_BLOCK_SIZE;
        float z = blockCastStruct.getBlockZ()
                + (SubBlockUtility.getOctantZ(octant) + EngineSetting.HALF) * GeometrySetting.SUB_BLOCK_SIZE;
        long chunkCoordinate = blockCastStruct.getChunkCoordinate();

        this.standing = Math.min(
                snowManager.getDepthAt(worldHandle, chunkCoordinate, x, y, z),
                snowManager.getStandingAt(worldHandle, chunkCoordinate, x, y, z));
        snowPressStruct.set(x, y, z, 0f, 1f);

        return standing >= EngineSetting.SUB_VOXEL_SIZE;
    }

    private void resolveSnow(SnowHandle snowHandle) {

        if (snowHandle != this.snowHandle)
            this.blockHandle = snowHandle == null ? null
                    : blockManager.getBlockHandleFromBlockName(snowHandle.getBlockName());

        this.snowHandle = snowHandle;
    }

    private void press(WorldHandle worldHandle, BlockCastStruct blockCastStruct, int flakeCount, float flakeSpeed) {

        snowManager.press(worldHandle, blockCastStruct.getChunkCoordinate(), snowPressStruct);
        puffManager.puff(
                worldHandle, snowHandle.getPuffStyle(), blockCastStruct.getChunkCoordinate(),
                snowPressStruct.getPlace().x, snowPressStruct.getPlace().y + standing, snowPressStruct.getPlace().z,
                flakeCount, flakeSpeed);
    }
}
