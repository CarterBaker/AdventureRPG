package application.bootstrap.entitypipeline.remainsmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.combatpipeline.combat.BlowStruct;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entitymanager.EntityManager;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.remains.RemainsCastStruct;
import application.bootstrap.entitypipeline.remains.RemainsInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.physicspipeline.ragdollmanager.RagdollManager;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RemainsManager extends ManagerPackage {

    /*
     * Owns the dead. A being that falls stays where it fell: lay() takes over its figure, still wearing and carrying
     * all it had on it, and from then on it falls, lies and is dragged as a ragdoll, and everything on it is searched
     * as a container is. finish() lets the blow that felled it tell on it, strike() any blow after, and a part whose
     * joint is cut through comes away as a body of its own with what was worn on it. cast() is the one place that
     * decides which body a ray meets, drag() takes hold of one and lets it go again. A body whose ground is dug away
     * falls on, one nobody has come for by its last day is gone, and one whose chunk leaves the world is kept by
     * SaveManager as it lies until the chunk comes back. While residents are held, a recording playing back in their
     * stead, or the game is paused, bodies lie as they are.
     */

    // Internal
    private EntityManager entityManager;
    private NpcManager npcManager;
    private RagdollManager ragdollManager;
    private ClockManager clockManager;
    private SaveManager saveManager;
    private WorldStreamManager worldStreamManager;

    // Branches
    private RemainsBodyBranch remainsBodyBranch;
    private RemainsContentBranch remainsContentBranch;
    private RemainsStrikeBranch remainsStrikeBranch;
    private RemainsHoldBranch remainsHoldBranch;

    // Bodies
    private ObjectArrayList<RemainsInstance> remains;
    private int checkIndex;

    // Scratch
    private Vector3 positionScratch;
    private float timeStep;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.remainsBodyBranch = create(RemainsBodyBranch.class);
        this.remainsContentBranch = create(RemainsContentBranch.class);
        this.remainsStrikeBranch = create(RemainsStrikeBranch.class);
        this.remainsHoldBranch = create(RemainsHoldBranch.class);
        create(RemainsRenderSystem.class);

        // Bodies
        this.remains = new ObjectArrayList<>();
        this.timeStep = EngineSetting.FIXED_TIME_STEP;

        // Scratch
        this.positionScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.entityManager = get(EntityManager.class);
        this.npcManager = get(NpcManager.class);
        this.ragdollManager = get(RagdollManager.class);
        this.clockManager = get(ClockManager.class);
        this.saveManager = get(SaveManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    @Override
    protected void update() {

        if (isHeld())
            return;

        for (int i = 0; i < remains.size(); i++)
            if (remains.get(i).isContentChanged())
                remainsContentBranch.refresh(remains.get(i));

        for (int i = Math.min(remains.size(), EntitySetting.REMAINS_CHECKS_PER_FRAME); i > 0; i--)
            checkNext();
    }

    @Override
    protected void fixedUpdate() {

        if (isHeld())
            return;

        remainsHoldBranch.pull();

        for (int i = 0; i < remains.size(); i++) {

            RemainsInstance remainsInstance = remains.get(i);

            if (remainsInstance.getRagdoll().isAsleep())
                continue;

            ragdollManager.step(
                    remainsInstance.getRagdoll(),
                    remainsInstance.getFigure().getWorldHandle(),
                    remainsInstance.getChunkCoordinate(),
                    timeStep);
            remainsBodyBranch.pose(remainsInstance);
        }
    }

    private boolean isHeld() {
        return remains.isEmpty() || npcManager.isHeld() || clockManager.isPaused();
    }

    private void checkNext() {

        this.checkIndex = (checkIndex + 1) % remains.size();

        RemainsInstance remainsInstance = remains.get(checkIndex);

        if (clockManager.getCalendarDay() >= remainsInstance.getClearDay()
                && !remainsHoldBranch.isHeld(remainsInstance) && !isWatched(remainsInstance)) {
            remove(remainsInstance);
            return;
        }

        if (remainsInstance.getRagdoll().isAsleep() && !ragdollManager.isSupported(
                remainsInstance.getRagdoll(),
                remainsInstance.getFigure().getWorldHandle(),
                remainsInstance.getChunkCoordinate()))
            remainsInstance.getRagdoll().wake();
    }

    private boolean isWatched(RemainsInstance remainsInstance) {
        return npcManager.isWatchedAt(
                remainsInstance.getFigure().getWorldHandle(),
                remainsInstance.getChunkCoordinate(),
                remainsInstance.getRagdoll().getPosition(
                        remainsInstance.getRagdoll().getRootPart(), positionScratch));
    }

    // Lay \\

    public RemainsInstance lay(
            EntityInstance entityInstance,
            long killerIdentity,
            boolean lawful,
            boolean divisible,
            float health,
            ObjectArrayList<ItemInstance> loot) {

        RemainsInstance remainsInstance = remainsBodyBranch.lay(entityInstance);
        double day = clockManager.getCalendarDay();

        remainsInstance.remember(
                entityInstance.getConductHandle().getIdentity(), killerIdentity, lawful, divisible, day,
                entityInstance.getLevel(), health);
        remainsInstance.setFound(false, day + EntitySetting.REMAINS_LIFE_DAYS);
        remainsContentBranch.fill(remainsInstance, loot);
        add(remainsInstance);

        return remainsInstance;
    }

    public RemainsInstance restore(
            EntityInstance entityInstance,
            boolean[] present,
            float[] positions,
            float[] turns) {
        return remainsBodyBranch.restore(entityInstance, present, positions, turns);
    }

    private void add(RemainsInstance remainsInstance) {

        remains.add(remainsInstance);
        entityManager.registerTextures(remainsInstance.getFigure());
    }

    private void remove(RemainsInstance remainsInstance) {

        remainsHoldBranch.forget(remainsInstance);
        entityManager.releaseTextures(remainsInstance.getFigure());
        remains.remove(remainsInstance);
        this.checkIndex = 0;
    }

    // Strike \\

    public boolean cast(
            EntityInstance entityInstance,
            Vector3 eye,
            Vector3 direction,
            float reach,
            RemainsCastStruct remainsCastStruct) {
        return remainsStrikeBranch.cast(entityInstance, eye, direction, reach, remainsCastStruct);
    }

    public void strike(BlowStruct blowStruct, RemainsCastStruct remainsCastStruct) {

        npcManager.witnessButchery(blowStruct.getSource(), remainsCastStruct.getRemains());
        part(remainsCastStruct.getRemains(), remainsStrikeBranch.strike(blowStruct, remainsCastStruct));
    }

    public void finish(
            RemainsInstance remainsInstance,
            EntityInstance killerEntityInstance,
            Vector3 direction,
            float severing) {
        part(remainsInstance, remainsStrikeBranch.finish(remainsInstance, killerEntityInstance, direction, severing));
    }

    private void part(RemainsInstance remainsInstance, boolean severed) {

        if (!severed)
            return;

        RemainsInstance pieceRemainsInstance =
                remainsBodyBranch.divide(remainsInstance, remainsStrikeBranch.getSeveredPart());

        remainsContentBranch.divide(remainsInstance, pieceRemainsInstance);
        remainsStrikeBranch.throwPiece(pieceRemainsInstance);
        add(pieceRemainsInstance);
    }

    // Hold \\

    public boolean drag(EntityInstance entityInstance, Vector3 eye, Vector3 direction) {
        return remainsHoldBranch.toggle(entityInstance, eye, direction);
    }

    public void release(EntityInstance entityInstance) {
        remainsHoldBranch.release(entityInstance);
    }

    public RemainsInstance getDragged(EntityInstance entityInstance) {
        return remainsHoldBranch.getHeld(entityInstance);
    }

    public EntityInstance getHolder(RemainsInstance remainsInstance) {
        return remainsHoldBranch.getHolder(remainsInstance);
    }

    public boolean isDragSlowed(EntityInstance entityInstance) {
        return remainsHoldBranch.isSlowed(entityInstance);
    }

    // Keep \\

    public void unfoldRemains(ChunkInstance chunkInstance) {

        int first = remains.size();

        saveManager.restoreRemains(chunkInstance, remains);

        for (int i = first; i < remains.size(); i++) {
            remainsContentBranch.refresh(remains.get(i));
            entityManager.registerTextures(remains.get(i).getFigure());
        }
    }

    public void foldRemains(ChunkInstance chunkInstance) {
        for (int i = remains.size() - 1; i >= 0; i--) {

            RemainsInstance remainsInstance = remains.get(i);

            if (remainsInstance.getChunkCoordinate() != chunkInstance.getCoordinate())
                continue;

            saveManager.keepRemains(remainsInstance, chunkInstance);
            remove(remainsInstance);
        }
    }

    public void keepRemains(WorldHandle worldHandle) {
        for (int i = 0; i < remains.size(); i++) {

            RemainsInstance remainsInstance = remains.get(i);
            ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(remainsInstance.getChunkCoordinate());

            if (chunkInstance != null && remainsInstance.getFigure().getWorldHandle() == worldHandle)
                saveManager.noteRemains(remainsInstance, chunkInstance);
        }
    }

    // Accessible \\

    public ObjectArrayList<RemainsInstance> getRemains() {
        return remains;
    }

    public boolean isLying(RemainsInstance remainsInstance) {
        return remains.contains(remainsInstance);
    }
}
