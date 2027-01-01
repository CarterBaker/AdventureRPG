package application.bootstrap.entitypipeline.placementmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.lootpipeline.loottablemanager.LootTableManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.skillmanager.SkillManager;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockPlacementSystem;
import application.bootstrap.worldpipeline.covering.CoveringHandle;
import application.bootstrap.worldpipeline.coveringmanager.CoveringManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.CoverageUtility;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CoverageBranch extends BranchPackage {

    /*
     * Tends coverings for PlacementManager. A sower in the main hand lays its covering over the block it is used on
     * when the block hosts it and is bare, or grows the same covering already there, by the levels it nurtures; an item
     * that only nurtures, a moisture pouch, grows whatever already covers the block. Either takes one of the held item,
     * but only once the coverage has changed, so a fully grown cell costs nothing. A whole block broken under a fully
     * grown covering yields the covering's drop, which resolveDrop() names. tryGather() takes by hand what grows in one
     * tall enough, drawn from the loot table it names, and cuts it short, so it has to grow back. Every coverage edit
     * goes through BlockPlacementSystem.
     */

    // Internal
    private BlockPlacementSystem blockPlacementSystem;
    private CoveringManager coveringManager;
    private LootTableManager lootTableManager;
    private ProjectileManager projectileManager;
    private ProgressionManager progressionManager;
    private SkillManager skillManager;
    private SoundCueManager soundCueManager;
    private ClockManager clockManager;

    // Gather
    private short foragingSkillID;
    private ObjectArrayList<ItemInstance> gathered;

    // Internal \\

    @Override
    protected void create() {

        // Gather
        this.gathered = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.blockPlacementSystem = get(BlockPlacementSystem.class);
        this.coveringManager = get(CoveringManager.class);
        this.lootTableManager = get(LootTableManager.class);
        this.projectileManager = get(ProjectileManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.skillManager = get(SkillManager.class);
        this.soundCueManager = get(SoundCueManager.class);
        this.clockManager = get(ClockManager.class);
    }

    @Override
    protected void awake() {

        // Gather
        this.foragingSkillID = skillManager.getSkillIDFromSkillName(ProgressionSetting.SKILL_FORAGING);
    }

    // Tend \\

    boolean tryTend(EntityInstance entityInstance, BlockCastStruct blockCastStruct) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();
        ItemDefinitionHandle itemDefinitionHandle = inventoryHandle.getMainHand().getItemDefinitionHandle();
        short coverage = blockPlacementSystem.getCoverage(blockCastStruct);
        short tended = itemDefinitionHandle.isSower()
                ? resolveSown(itemDefinitionHandle, blockCastStruct, coverage)
                : resolveNurtured(itemDefinitionHandle, coverage);

        if (tended == coverage || !blockPlacementSystem.editCoverage(blockCastStruct, tended))
            return false;

        inventoryHandle.takeOneFromMainHand();

        return true;
    }

    private short resolveSown(
            ItemDefinitionHandle itemDefinitionHandle,
            BlockCastStruct blockCastStruct,
            short coverage) {

        CoveringHandle coveringHandle =
                coveringManager.getCoveringHandleFromCoveringName(itemDefinitionHandle.getSowsCoveringName());

        if (!coveringHandle.canHost(blockCastStruct.getBlock().getBlockID()))
            return coverage;

        if (CoverageUtility.isCovered(coverage)
                && CoverageUtility.getCoveringID(coverage) != coveringHandle.getCoveringID())
            return coverage;

        return CoverageUtility.pack(
                coveringHandle.getCoveringID(), CoverageUtility.getLevel(coverage)
                + itemDefinitionHandle.getNurtureLevels());
    }

    private short resolveNurtured(ItemDefinitionHandle itemDefinitionHandle, short coverage) {

        if (!CoverageUtility.isCovered(coverage))
            return coverage;

        return CoverageUtility.addLevels(coverage, itemDefinitionHandle.getNurtureLevels());
    }

    // Gather \\

    boolean tryGather(EntityInstance entityInstance, BlockCastStruct blockCastStruct) {

        ItemInstance itemInstance = entityInstance.getInventoryHandle().getMainHand();
        short coverage = blockPlacementSystem.getCoverage(blockCastStruct);
        CoveringHandle coveringHandle = coveringManager.getCoveringHandleFromCoverage(coverage);

        if (coveringHandle == null || !coveringHandle.isGathered()
                || CoverageUtility.getLevel(coverage) < EntitySetting.COVERAGE_GATHER_LEVEL
                || itemInstance != null && itemInstance.getItemDefinitionHandle().isGear()
                || !blockPlacementSystem.editCoverage(blockCastStruct,
                        CoverageUtility.addLevels(coverage, -EntitySetting.COVERAGE_GATHER_LEVELS_CUT)))
            return false;

        lootTableManager.drawLoot(
                lootTableManager.getLootTableIDFromLootTableName(coveringHandle.getGathersLootTableName()),
                BiomeFieldUtility.hashCell(
                        EntitySetting.COVERAGE_GATHER_SALT ^ clockManager.getElapsedMillis(),
                        blockCastStruct.getBlockX(), blockCastStruct.getBlockZ()),
                entityInstance.getLevel(), 0f, gathered);

        for (int i = 0; i < gathered.size(); i++)
            if (!entityInstance.getInventoryHandle().give(gathered.get(i)))
                projectileManager.dropAround(entityInstance, gathered.get(i), i, gathered.size());

        gathered.clear();
        progressionManager.practiceSkill(entityInstance, foragingSkillID, ProgressionSetting.SKILL_PRACTICE_PER_WORK);

        if (coveringHandle.hasSoundSurface())
            soundCueManager.playCueAt(
                    coveringHandle.getSoundSurface().getBreakCueID(), entityInstance.getWorldHandle(),
                    entityInstance.getWorldPositionStruct());

        return true;
    }

    // Drop \\

    String resolveDrop(BlockCastStruct blockCastStruct) {

        short coverage = blockPlacementSystem.getCoverage(blockCastStruct);
        CoveringHandle coveringHandle = coveringManager.getCoveringHandleFromCoverage(coverage);

        if (coveringHandle == null || !coveringHandle.hasDrop() || !CoverageUtility.isFull(coverage))
            return WorldSetting.COVERING_DROP_NONE;

        return coveringHandle.getDropItemName();
    }
}
