package application.bootstrap.entitypipeline.remainsmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.remains.RemainsCastStruct;
import application.bootstrap.entitypipeline.remains.RemainsInstance;
import application.bootstrap.physicspipeline.ragdoll.RagdollStruct;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RemainsHoldBranch extends BranchPackage {

    /*
     * Who drags which of the dead. toggle() has a being take hold of the part of a body it is looking at, or let go of
     * the one it has; pull() then draws that part to just ahead of its hands every step, and the rest trails after it.
     * A body caught behind something slips from the hand once it is too far off, and one heavier than an arm carries
     * slows whoever drags it to a walk.
     */

    // Internal
    private RemainsManager remainsManager;
    private SoundCueManager soundCueManager;

    // Cues
    private int grabCueID;

    // Holds
    private ObjectArrayList<EntityInstance> holders;
    private ObjectArrayList<RemainsInstance> heldRemains;

    // Scratch
    private RemainsCastStruct remainsCastStruct;
    private Vector3 targetScratch;
    private Vector3 partScratch;

    // Internal \\

    @Override
    protected void create() {

        // Holds
        this.holders = new ObjectArrayList<>();
        this.heldRemains = new ObjectArrayList<>();

        // Scratch
        this.remainsCastStruct = new RemainsCastStruct();
        this.targetScratch = new Vector3();
        this.partScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.remainsManager = get(RemainsManager.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.grabCueID = soundCueManager.getCueIDFromCueName(EntitySetting.SOUND_CUE_REMAINS_GRAB);
    }

    // Toggle \\

    boolean toggle(EntityInstance entityInstance, Vector3 eye, Vector3 direction) {

        if (holders.contains(entityInstance)) {
            release(entityInstance);
            return true;
        }

        if (!remainsManager.cast(
                entityInstance, eye, direction, EntitySetting.REMAINS_HOLD_REACH_METERS, remainsCastStruct))
            return false;

        RemainsInstance remainsInstance = remainsCastStruct.getRemains();

        forget(remainsInstance);
        holders.add(entityInstance);
        heldRemains.add(remainsInstance);
        resolveTarget(entityInstance, remainsInstance);
        remainsInstance.getRagdoll().hold(remainsCastStruct.getPart(), targetScratch);
        soundCueManager.playCueAt(
                grabCueID, 1f, entityInstance.getWorldHandle(), entityInstance.getWorldPositionStruct());

        return true;
    }

    void release(EntityInstance entityInstance) {

        int index = holders.indexOf(entityInstance);

        if (index != EngineSetting.INDEX_NOT_FOUND)
            releaseAt(index);
    }

    void forget(RemainsInstance remainsInstance) {

        int index = heldRemains.indexOf(remainsInstance);

        if (index != EngineSetting.INDEX_NOT_FOUND)
            releaseAt(index);
    }

    private void releaseAt(int index) {

        heldRemains.get(index).getRagdoll().release();
        heldRemains.remove(index);
        holders.remove(index);
    }

    // Pull \\

    void pull() {
        for (int i = holders.size() - 1; i >= 0; i--) {

            RagdollStruct ragdollStruct = heldRemains.get(i).getRagdoll();
            int part = ragdollStruct.getHeldPart();

            if (part == EngineSetting.INDEX_NOT_FOUND || holders.get(i).getStatisticsHandle().isDefeated()
                    || holders.get(i).getWorldHandle() != heldRemains.get(i).getFigure().getWorldHandle()) {
                releaseAt(i);
                continue;
            }

            resolveTarget(holders.get(i), heldRemains.get(i));
            ragdollStruct.getPosition(part, partScratch).subtract(targetScratch);

            if (partScratch.lengthSquared() > EntitySetting.REMAINS_HOLD_BREAK_METERS
                    * EntitySetting.REMAINS_HOLD_BREAK_METERS)
                releaseAt(i);
            else
                ragdollStruct.hold(part, targetScratch);
        }
    }

    private void resolveTarget(EntityInstance entityInstance, RemainsInstance remainsInstance) {

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = entityInstance.getSize();
        Vector3 facing = entityInstance.getEntityInputHandle().getFacingDirection();
        float length = Math.max(
                EngineSetting.DIVISION_EPSILON, (float) Math.sqrt(facing.x * facing.x + facing.z * facing.z));
        float ahead = EntitySetting.REMAINS_HOLD_AHEAD_METERS / length;
        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                entityInstance.getWorldHandle(),
                remainsInstance.getChunkCoordinate(),
                entityInstance.getWorldPositionStruct().getChunkCoordinate());

        targetScratch.set(
                Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE + position.x + size.x * EngineSetting.HALF
                        + facing.x * ahead,
                position.y + EntitySetting.REMAINS_HOLD_HEIGHT_METERS,
                Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE + position.z + size.z * EngineSetting.HALF
                        + facing.z * ahead);
    }

    // Accessible \\

    boolean isHeld(RemainsInstance remainsInstance) {
        return heldRemains.contains(remainsInstance);
    }

    RemainsInstance getHeld(EntityInstance entityInstance) {

        int index = holders.indexOf(entityInstance);

        return index != EngineSetting.INDEX_NOT_FOUND ? heldRemains.get(index) : null;
    }

    EntityInstance getHolder(RemainsInstance remainsInstance) {

        int index = heldRemains.indexOf(remainsInstance);

        return index != EngineSetting.INDEX_NOT_FOUND ? holders.get(index) : null;
    }

    boolean isSlowed(EntityInstance entityInstance) {

        RemainsInstance remainsInstance = getHeld(entityInstance);

        return remainsInstance != null
                && remainsInstance.getRagdoll().getPresentMass() > EntitySetting.REMAINS_HOLD_HEAVY_KILOGRAMS;
    }
}
