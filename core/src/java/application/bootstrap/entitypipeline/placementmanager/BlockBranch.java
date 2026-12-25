package application.bootstrap.entitypipeline.placementmanager;

import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.combatpipeline.combat.BlowOutcome;
import application.bootstrap.combatpipeline.combat.BlowStruct;
import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.contentpipeline.content.ContentHandle;
import application.bootstrap.contentpipeline.contentmanager.ContentManager;
import application.bootstrap.contentpipeline.util.ContentUtility;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.placement.PlacementPreviewKind;
import application.bootstrap.entitypipeline.placement.PlacementPreviewStruct;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.soundpipeline.soundcue.SoundSurfaceStruct;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.blockmanager.BlockPlacementSystem;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate3Int;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;

class BlockBranch extends BranchPackage {

    /*
     * Handles block breaking and placement for PlacementManager. Every blow,
     * swung or thrown, breaks by one rule: its work — the momentum it drives
     * in — counts against the block's durability, so a stronger arm or a
     * heavier tool breaks a block in fewer strokes, the current break target
     * tracked from one stroke to the next. A block that names a tool takes
     * work only from that tool, at a tier at least its own and its content's,
     * and turns every other blow, however hard; a block that names no tool
     * takes work from anything. A block subdivided into sub-blocks breaks one
     * sub-block at a time — the one the blow met — each taking the block's
     * full durability, and yields one block piece; a whole block breaks whole
     * and yields a piece for each of its eight sub-blocks. A whole block
     * holding a content needs a tool of the content's tier too, takes the
     * content's durability on top of its own, and yields a piece of the
     * content for each it held beside its own pieces; a whole block broken
     * under a fully grown covering also yields the covering's drop through
     * CoverageBranch. A blow struck by hand hands what it yields to its
     * striker, and whatever does not fit, or anything a thrown blow breaks
     * loose, is let fall from where it stood through ProjectileManager,
     * carrying a share of the blow's speed. A blow that breaks through spends
     * the share of its work the break took. A held piece is placed back as a
     * sub-block of its block. Every world edit it makes goes through
     * BlockPlacementSystem. Its previews answer by the same rules: a held
     * tool frames what its blow would break or turn, a held piece the cell it
     * would be built into.
     */

    // Internal
    private BlockManager blockManager;
    private BlockPlacementSystem blockPlacementSystem;
    private ItemDefinitionManager itemDefinitionManager;
    private ItemManager itemManager;
    private CoverageBranch coverageBranch;
    private SnowBranch snowBranch;
    private ContentManager contentManager;
    private ProjectileManager projectileManager;
    private SoundCueManager soundCueManager;

    // Cues
    private int turnedCueID;

    // Block IDs
    private short airBlockID;

    // Scratch
    private Vector3 pieceScratch;
    private Vector3 velocityScratch;
    private Vector3 spinAxisScratch;
    private Quaternion orientationScratch;

    // Break Tracking
    private float currentHits;
    private long targetChunkCoord;
    private int targetPackedBlock;
    private int targetSubChunkY;
    private int targetOctant;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.pieceScratch = new Vector3();
        this.velocityScratch = new Vector3();
        this.spinAxisScratch = new Vector3();
        this.orientationScratch = new Quaternion();

        resetBreakTarget();
    }

    @Override
    protected void get() {

        // Internal
        this.blockManager = get(BlockManager.class);
        this.blockPlacementSystem = get(BlockPlacementSystem.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.itemManager = get(ItemManager.class);
        this.coverageBranch = get(CoverageBranch.class);
        this.snowBranch = get(SnowBranch.class);
        this.contentManager = get(ContentManager.class);
        this.projectileManager = get(ProjectileManager.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.turnedCueID = soundCueManager.getCueIDFromCueName(SoundSetting.SOUND_CUE_TURNED);

        // Block IDs
        this.airBlockID = (short) blockManager.getBlockIDFromBlockName(WorldSetting.AIR_BLOCK_NAME);
    }

    // Break \\

    BlowOutcome tryBreak(BlowStruct blowStruct, BlockCastStruct blockCastStruct) {

        BlockHandle blockHandle = blockCastStruct.getBlock();
        short contained = blockPlacementSystem.getContent(blockCastStruct);
        ContentHandle contentHandle = contentManager.getContentHandleFromContent(contained);

        if (blockHandle == null)
            return BlowOutcome.TURNED;

        WorldHandle worldHandle = blowStruct.getSource().getWorldHandle();

        if (!canBreak(blowStruct.getItem(), blockHandle, contentHandle)) {
            playAt(turnedCueID, worldHandle, blockCastStruct);
            return BlowOutcome.TURNED;
        }

        boolean subdivided = SubBlockUtility.isSubdivided(blockPlacementSystem.getSubBlockMask(blockCastStruct));

        float durability = resolveDurability(blockHandle, contentHandle);
        float work = blowStruct.getWork();
        float prior = resolvePriorWork(blockCastStruct, subdivided);

        if (prior + work < durability) {
            currentHits = prior + work;
            playSurfaceAt(blockHandle.getSoundSurface(), false, worldHandle, blockCastStruct);
            return BlowOutcome.WORKED;
        }

        String coveringDrop = subdivided
                ? WorldSetting.COVERING_DROP_NONE
                : coverageBranch.resolveDrop(blockCastStruct);

        boolean broken = subdivided
                ? blockPlacementSystem.removeSubBlock(blockCastStruct)
                : blockPlacementSystem.replaceBlock(blockCastStruct, airBlockID);

        if (!broken)
            return BlowOutcome.WORKED;

        blowStruct.spend(durability - prior);
        playSurfaceAt(blockHandle.getSoundSurface(), true, worldHandle, blockCastStruct);
        yieldContentPieces(blowStruct, blockCastStruct, contentHandle, ContentUtility.getAmount(contained));
        yieldPieces(blowStruct, blockCastStruct, blockHandle, subdivided);

        if (!coveringDrop.equals(WorldSetting.COVERING_DROP_NONE))
            yieldItem(blowStruct, itemManager.createItem(coveringDrop), blockCastStruct,
                EngineSetting.CELL_CENTER_OFFSET,
                EngineSetting.CELL_CENTER_OFFSET,
                EngineSetting.CELL_CENTER_OFFSET);

        resetBreakTarget();

        return BlowOutcome.BROKEN;
    }

    private float resolvePriorWork(BlockCastStruct blockCastStruct, boolean subdivided) {

        int packedTarget = Coordinate3Int.pack(
                blockCastStruct.getBlockX(),
                blockCastStruct.getBlockY(),
                blockCastStruct.getBlockZ());
        int octantTarget = subdivided ? blockCastStruct.getHitOctant() : EngineSetting.INDEX_NOT_FOUND;

        boolean sameTarget = blockCastStruct.getChunkCoordinate() == targetChunkCoord
                && packedTarget == targetPackedBlock
                && blockCastStruct.getSubChunkY() == targetSubChunkY
                && octantTarget == targetOctant;

        if (!sameTarget) {
            currentHits = 0f;
            targetChunkCoord = blockCastStruct.getChunkCoordinate();
            targetPackedBlock = packedTarget;
            targetSubChunkY = blockCastStruct.getSubChunkY();
            targetOctant = octantTarget;
        }

        return currentHits;
    }

    // Pieces \\

    private void yieldContentPieces(
            BlowStruct blowStruct,
            BlockCastStruct blockCastStruct,
            ContentHandle contentHandle,
            int amount) {

        if (contentHandle == null || !contentHandle.hasPiece())
            return;

        ItemDefinitionHandle itemDefinitionHandle =
                itemDefinitionManager.getContentPieceHandle(contentHandle.getContentID());

        for (int i = 0; i < amount; i++)
            yieldItem(blowStruct, itemManager.createItem(itemDefinitionHandle), blockCastStruct,
                EngineSetting.CELL_CENTER_OFFSET,
                EngineSetting.CELL_CENTER_OFFSET,
                EngineSetting.CELL_CENTER_OFFSET);
    }

    private void yieldPieces(
            BlowStruct blowStruct,
            BlockCastStruct blockCastStruct,
            BlockHandle blockHandle,
            boolean subdivided) {

        if (!blockHandle.hasPiece())
            return;

        ItemDefinitionHandle itemDefinitionHandle = itemDefinitionManager.getBlockPieceHandle(blockHandle.getBlockID());
        int first = subdivided ? blockCastStruct.getHitOctant() : 0;
        int last = subdivided ? first + 1 : GeometrySetting.SUB_BLOCK_OCTANT_COUNT;

        for (int octant = first; octant < last; octant++)
            yieldItem(
                    blowStruct,
                    itemManager.createItem(itemDefinitionHandle),
                    blockCastStruct,
                    (SubBlockUtility.getOctantX(octant) + EngineSetting.CELL_CENTER_OFFSET)
                    * GeometrySetting.SUB_BLOCK_SIZE,
                    (SubBlockUtility.getOctantY(octant) + EngineSetting.CELL_CENTER_OFFSET)
                    * GeometrySetting.SUB_BLOCK_SIZE,
                    (SubBlockUtility.getOctantZ(octant) + EngineSetting.CELL_CENTER_OFFSET)
                    * GeometrySetting.SUB_BLOCK_SIZE);
    }

    void yieldPiece(BlowStruct blowStruct, BlockCastStruct blockCastStruct, BlockHandle blockHandle) {
        yieldItem(
                blowStruct,
                itemManager.createItem(itemDefinitionManager.getBlockPieceHandle(blockHandle.getBlockID())),
                blockCastStruct,
                EngineSetting.CELL_CENTER_OFFSET,
                1f + GeometrySetting.SUB_BLOCK_SIZE * EngineSetting.HALF,
                EngineSetting.CELL_CENTER_OFFSET);
    }

    private void yieldItem(
            BlowStruct blowStruct,
            ItemInstance itemInstance,
            BlockCastStruct blockCastStruct,
            float offsetX,
            float offsetY,
            float offsetZ) {

        EntityInstance entityInstance = blowStruct.getSource();

        if (!blowStruct.isThrown() && entityInstance.getInventoryHandle().give(itemInstance))
            return;

        Vector3 velocity = blowStruct.getVelocity();
        float share = CombatSetting.PROJECTILE_DEBRIS_SPEED_SHARE;
        float scatter = CombatSetting.PROJECTILE_DEBRIS_SCATTER;

        pieceScratch.set(
                blockCastStruct.getBlockX() + offsetX,
                blockCastStruct.getSubChunkY() * EngineSetting.CHUNK_SIZE + blockCastStruct.getBlockY() + offsetY,
                blockCastStruct.getBlockZ() + offsetZ);
        velocityScratch.set(
                velocity.x * share + resolveScatter(scatter),
                velocity.y * share + Math.abs(resolveScatter(scatter)),
                velocity.z * share + resolveScatter(scatter));
        spinAxisScratch.set(resolveScatter(1f), resolveScatter(1f), resolveScatter(1f));

        if (spinAxisScratch.lengthSquared() <= EngineSetting.DIVISION_EPSILON)
            spinAxisScratch.set(1f, 0f, 0f);

        spinAxisScratch.normalize();
        orientationScratch.set(1f, 0f, 0f, 0f);

        projectileManager.drop(
                entityInstance,
                itemInstance,
                blockCastStruct.getChunkCoordinate(),
                pieceScratch,
                velocityScratch,
                spinAxisScratch,
                CombatSetting.PROJECTILE_DEBRIS_SPIN_RATE,
                orientationScratch);
    }

    private float resolveScatter(float scatter) {
        return (float) (Math.random() * EngineSetting.SIGNED_UNIT_SPAN_DOUBLE - 1.0) * scatter;
    }

    // Preview \\

    void previewBreak(
            EntityInstance entityInstance,
            ItemInstance itemInstance,
            BlockCastStruct blockCastStruct,
            PlacementPreviewStruct placementPreviewStruct) {

        BlockHandle blockHandle = blockCastStruct.getBlock();

        if (blockHandle == null) {
            placementPreviewStruct.clear();
            return;
        }

        if (snowBranch.canDig(entityInstance, itemInstance, blockCastStruct)) {
            placementPreviewStruct.setCell(
                    PlacementPreviewKind.BREAK,
                    true,
                    blockCastStruct.getChunkCoordinate(),
                    blockCastStruct.getBlockX(),
                    blockCastStruct.getSubChunkY() * EngineSetting.CHUNK_SIZE + blockCastStruct.getBlockY()
                            + SubBlockUtility.getOctantY(blockCastStruct.getHitOctant()),
                    blockCastStruct.getBlockZ(),
                    SubBlockUtility.stepOctant(blockCastStruct.getHitOctant(), Direction3Vector.UP));
            return;
        }

        ContentHandle contentHandle =
                contentManager.getContentHandleFromContent(blockPlacementSystem.getContent(blockCastStruct));
        boolean subdivided = SubBlockUtility.isSubdivided(blockPlacementSystem.getSubBlockMask(blockCastStruct));

        placementPreviewStruct.setCell(
                PlacementPreviewKind.BREAK,
                canBreak(itemInstance, blockHandle, contentHandle),
                blockCastStruct.getChunkCoordinate(),
                blockCastStruct.getBlockX(),
                blockCastStruct.getSubChunkY() * EngineSetting.CHUNK_SIZE + blockCastStruct.getBlockY(),
                blockCastStruct.getBlockZ(),
                subdivided ? blockCastStruct.getHitOctant() : EngineSetting.INDEX_NOT_FOUND);
    }

    void previewPiece(
            ItemDefinitionHandle itemDefinitionHandle,
            BlockCastStruct blockCastStruct,
            PlacementPreviewStruct placementPreviewStruct) {
        blockPlacementSystem.previewAgainstFace(blockCastStruct, itemDefinitionHandle.getBlockID(), true,
                placementPreviewStruct);
    }

    // Place \\

    boolean tryPlacePiece(EntityInstance entityInstance, Vector3 direction, BlockCastStruct blockCastStruct) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();
        ItemDefinitionHandle itemDefinitionHandle = inventoryHandle.getMainHand().getItemDefinitionHandle();

        if (!blockPlacementSystem.placeSubBlockAgainstFace(blockCastStruct, itemDefinitionHandle.getBlockID(),
                direction))
            return false;

        inventoryHandle.takeOneFromMainHand();

        SoundSurfaceStruct soundSurfaceStruct =
                blockManager.getBlockHandleFromBlockID(itemDefinitionHandle.getBlockID()).getSoundSurface();

        if (soundSurfaceStruct != null)
            playAt(soundSurfaceStruct.getPlaceCueID(), entityInstance.getWorldHandle(), blockCastStruct);

        return true;
    }

    // Sound \\

    private void playSurfaceAt(
            SoundSurfaceStruct soundSurfaceStruct,
            boolean broken,
            WorldHandle worldHandle,
            BlockCastStruct blockCastStruct) {
        if (soundSurfaceStruct != null)
            playAt(broken ? soundSurfaceStruct.getBreakCueID() : soundSurfaceStruct.getDigCueID(), worldHandle,
                    blockCastStruct);
    }

    private void playAt(int cueID, WorldHandle worldHandle, BlockCastStruct blockCastStruct) {
        soundCueManager.playCueAt(
                cueID,
                1f,
                worldHandle,
                blockCastStruct.getChunkCoordinate(),
                blockCastStruct.getBlockX() + EngineSetting.CELL_CENTER_OFFSET,
                blockCastStruct.getSubChunkY() * EngineSetting.CHUNK_SIZE + blockCastStruct.getBlockY()
                + EngineSetting.CELL_CENTER_OFFSET,
                blockCastStruct.getBlockZ() + EngineSetting.CELL_CENTER_OFFSET);
    }

    // Break Target \\

    void resetBreakTarget() {

        currentHits = 0f;
        targetChunkCoord = Long.MIN_VALUE;
        targetPackedBlock = Integer.MIN_VALUE;
        targetSubChunkY = Integer.MIN_VALUE;
        targetOctant = Integer.MIN_VALUE;
    }

    // Tool Helpers \\

    private float resolveDurability(BlockHandle blockHandle, ContentHandle contentHandle) {
        return blockHandle.getDurability() + (contentHandle != null ? contentHandle.getDurability() : 0);
    }

    private boolean canBreak(ItemInstance itemInstance, BlockHandle blockHandle, ContentHandle contentHandle) {
        return !blockHandle.isUnbreakable() && canWork(itemInstance, blockHandle, contentHandle);
    }

    private boolean canWork(ItemInstance itemInstance, BlockHandle blockHandle, ContentHandle contentHandle) {

        if (blockHandle.getRequiredToolTypeID() == ItemSetting.TOOL_NONE)
            return true;

        if (itemInstance == null)
            return false;

        ItemDefinitionHandle itemDefinitionHandle = itemInstance.getItemDefinitionHandle();

        int breakTier = contentHandle != null
                ? Math.max(blockHandle.getBreakTier(), contentHandle.getBreakTier())
                : blockHandle.getBreakTier();

        return itemDefinitionHandle.getToolTypeID() == blockHandle.getRequiredToolTypeID()
                && itemDefinitionHandle.getToolTier() >= breakTier;
    }
}
