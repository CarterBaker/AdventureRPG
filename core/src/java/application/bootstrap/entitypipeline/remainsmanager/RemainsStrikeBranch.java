package application.bootstrap.entitypipeline.remainsmanager;

import application.bootstrap.combatpipeline.combat.BlowStruct;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.race.BodyPartStruct;
import application.bootstrap.entitypipeline.remains.RemainsCastStruct;
import application.bootstrap.entitypipeline.remains.RemainsInstance;
import application.bootstrap.physicspipeline.ragdoll.RagdollStruct;
import application.bootstrap.physicspipeline.ragdollmanager.RagdollManager;
import application.bootstrap.progressionpipeline.damagetypemanager.DamageTypeManager;
import application.bootstrap.progressionpipeline.util.PowerUtility;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RemainsStrikeBranch extends BranchPackage {

    /*
     * Blows on the dead. cast() finds the body and the part of it a ray meets first among those near whoever casts it.
     * strike() lands a blow there: it shoves the part and cuts into its joint by the share of the body's health the
     * blow would have taken, as far as its type of damage severs, and says whether the joint is cut through; finish()
     * does the same with the blow that felled it, at whatever its killer was facing. The part parted is then
     * getSeveredPart(), and throwPiece() sends what came away along the blow. A body that may not come apart is only
     * shoved.
     */

    // Internal
    private RemainsManager remainsManager;
    private RagdollManager ragdollManager;
    private DamageTypeManager damageTypeManager;
    private SoundCueManager soundCueManager;

    // Cues
    private int strikeCueID;
    private int severCueID;

    // Severed
    private int severedPart;
    private Vector3 severedDirection;

    // Scratch
    private Vector3 eyeScratch;
    private Vector3 originScratch;
    private Vector3 middleScratch;

    // Internal \\

    @Override
    protected void create() {

        // Severed
        this.severedDirection = new Vector3();

        // Scratch
        this.eyeScratch = new Vector3();
        this.originScratch = new Vector3();
        this.middleScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.remainsManager = get(RemainsManager.class);
        this.ragdollManager = get(RagdollManager.class);
        this.damageTypeManager = get(DamageTypeManager.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.strikeCueID = soundCueManager.getCueIDFromCueName(EntitySetting.SOUND_CUE_REMAINS_STRIKE);
        this.severCueID = soundCueManager.getCueIDFromCueName(EntitySetting.SOUND_CUE_REMAINS_SEVER);
    }

    // Cast \\

    boolean cast(
            EntityInstance entityInstance,
            Vector3 eye,
            Vector3 direction,
            float reach,
            RemainsCastStruct remainsCastStruct) {

        ObjectArrayList<RemainsInstance> remains = remainsManager.getRemains();

        remainsCastStruct.clear(reach);

        for (int i = 0; i < remains.size(); i++) {

            RemainsInstance remainsInstance = remains.get(i);

            if (remainsInstance.getFigure().getWorldHandle() == entityInstance.getWorldHandle())
                castOne(entityInstance, remainsInstance, eye, direction, remainsCastStruct);
        }

        return remainsCastStruct.isHit();
    }

    private void castOne(
            EntityInstance entityInstance,
            RemainsInstance remainsInstance,
            Vector3 eye,
            Vector3 direction,
            RemainsCastStruct remainsCastStruct) {

        RagdollStruct ragdollStruct = remainsInstance.getRagdoll();
        float reach = remainsCastStruct.getDistance() + EntitySetting.REMAINS_CAST_BODY_METERS;

        resolveOrigin(entityInstance, remainsInstance, eye);
        ragdollStruct.getPosition(ragdollStruct.getRootPart(), middleScratch).subtract(originScratch);

        if (middleScratch.lengthSquared() > reach * reach)
            return;

        int part = ragdollManager.cast(
                ragdollStruct, originScratch, direction, remainsCastStruct.getDistance(),
                EntitySetting.REMAINS_CAST_MARGIN_METERS);

        if (part != EngineSetting.INDEX_NOT_FOUND)
            remainsCastStruct.set(remainsInstance, part, ragdollManager.getCastDistance());
    }

    private void resolveOrigin(EntityInstance entityInstance, RemainsInstance remainsInstance, Vector3 eye) {

        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                entityInstance.getWorldHandle(),
                remainsInstance.getChunkCoordinate(),
                entityInstance.getWorldPositionStruct().getChunkCoordinate());

        originScratch.set(
                Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE + eye.x,
                eye.y,
                Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE + eye.z);
    }

    // Strike \\

    boolean strike(BlowStruct blowStruct, RemainsCastStruct remainsCastStruct) {

        RemainsInstance remainsInstance = remainsCastStruct.getRemains();
        float share = blowStruct.getDamage()
                * PowerUtility.toFactor(blowStruct.getSource().getLevel() - remainsInstance.getLevel())
                / Math.max(EngineSetting.DIVISION_EPSILON, remainsInstance.getHealth());

        play(strikeCueID, remainsInstance);

        return cut(
                remainsInstance, remainsCastStruct.getPart(), blowStruct.getDirection(),
                share * damageTypeManager.getDamageTypeHandleFromDamageTypeID(
                        blowStruct.getDamageTypeID()).getSevering());
    }

    boolean finish(
            RemainsInstance remainsInstance,
            EntityInstance killerEntityInstance,
            Vector3 direction,
            float severing) {

        int part = EngineSetting.INDEX_NOT_FOUND;

        if (killerEntityInstance != null) {
            resolveOrigin(killerEntityInstance, remainsInstance, killerEntityInstance.getEyePosition(eyeScratch));
            part = ragdollManager.cast(
                    remainsInstance.getRagdoll(), originScratch,
                    middleScratch.set(killerEntityInstance.getEntityInputHandle().getFacingDirection()).normalize(),
                    EntitySetting.REMAINS_FATAL_REACH_METERS, EntitySetting.REMAINS_FATAL_MARGIN_METERS);
        }

        return cut(
                remainsInstance, part != EngineSetting.INDEX_NOT_FOUND ? part
                : remainsInstance.getRagdoll().getRootPart(),
                direction, severing * EntitySetting.REMAINS_FATAL_SHARE);
    }

    private boolean cut(RemainsInstance remainsInstance, int part, Vector3 direction, float severing) {

        BodyPartStruct bodyPartStruct = remainsInstance.getBodyParts()[part];

        severedDirection.set(direction);

        if (severedDirection.lengthSquared() > 0f)
            severedDirection.normalize();

        remainsInstance.getRagdoll().push(
                part,
                severedDirection.x * EntitySetting.REMAINS_STRIKE_SPEED,
                severedDirection.y * EntitySetting.REMAINS_STRIKE_SPEED,
                severedDirection.z * EntitySetting.REMAINS_STRIKE_SPEED);

        if (!remainsInstance.isDivisible() || !bodyPartStruct.isSeverable()
                || !remainsInstance.getRagdoll().isJointed(part))
            return false;

        remainsInstance.getWounds()[part] += severing;

        if (remainsInstance.getWounds()[part] < bodyPartStruct.getToughness())
            return false;

        this.severedPart = part;
        play(severCueID, remainsInstance);

        return true;
    }

    void throwPiece(RemainsInstance pieceRemainsInstance) {
        pieceRemainsInstance.getRagdoll().push(
                severedPart,
                severedDirection.x * EntitySetting.REMAINS_SEVER_SPEED,
                EntitySetting.REMAINS_SEVER_LIFT_SPEED,
                severedDirection.z * EntitySetting.REMAINS_SEVER_SPEED);
    }

    private void play(int cueID, RemainsInstance remainsInstance) {
        soundCueManager.playCueAt(
                cueID, 1f, remainsInstance.getFigure().getWorldHandle(),
                remainsInstance.getFigure().getWorldPositionStruct());
    }

    // Accessible \\

    int getSeveredPart() {
        return severedPart;
    }
}
