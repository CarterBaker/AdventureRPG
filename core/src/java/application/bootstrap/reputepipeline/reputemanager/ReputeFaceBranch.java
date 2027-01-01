package application.bootstrap.reputepipeline.reputemanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.lawpipeline.lawmanager.LawManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.reputepipeline.ReputeSetting;
import application.bootstrap.reputepipeline.guise.GuiseHandle;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class ReputeFaceBranch extends BranchPackage {

    /*
     * Who knows whom, for ReputeManager. Somebody is known by those it has had dealings with, by more people the more
     * is told of it, and by anybody who has read its poster; the less of its face shows, the fewer of them it is known
     * to. Whether one being knows it is a draw by the two of them, what it hides its face with and the day, so the same
     * being knows it or does not the whole day long, and a change of mask is another chance. A guise is believed the
     * same way, more by those who know nothing of whoever wears it, less by those whose work it is to doubt, and never
     * by one who knows the face or has heard of the lie.
     */

    // Internal
    private ClockManager clockManager;
    private LawManager lawManager;
    private ProgressionManager progressionManager;
    private ProfessionManager professionManager;
    private ReputeRenownBranch reputeRenownBranch;
    private ReputeLookBranch reputeLookBranch;
    private ReputeBountyBranch reputeBountyBranch;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.lawManager = get(LawManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.reputeRenownBranch = get(ReputeRenownBranch.class);
        this.reputeLookBranch = get(ReputeLookBranch.class);
        this.reputeBountyBranch = get(ReputeBountyBranch.class);
    }

    // Face \\

    boolean isRecognized(EntityInstance playerEntityInstance, EntityInstance observerEntityInstance) {

        float unknown = (1f - resolveFamiliarity(playerEntityInstance, observerEntityInstance))
                * (1f - reputeRenownBranch.getFame(playerEntityInstance, observerEntityInstance))
                * (1f - (reputeBountyBranch.getBounty(playerEntityInstance, observerEntityInstance) > 0
                        ? ReputeSetting.FACE_POSTER_KNOWN : 0f));
        float shown = 1f - reputeLookBranch.getConcealment(playerEntityInstance) * ReputeSetting.FACE_COVER_SHARE;

        return draw(playerEntityInstance, observerEntityInstance, ReputeSetting.FACE_SALT) < (1f - unknown) * shown;
    }

    private static float resolveFamiliarity(
            EntityInstance playerEntityInstance,
            EntityInstance observerEntityInstance) {

        long playerIdentity = playerEntityInstance.getConductHandle().getIdentity();

        return observerEntityInstance.getDispositionHandle().getCalledName(playerIdentity) != null
                || observerEntityInstance.getDispositionHandle().getRelationID(playerIdentity)
                        != EngineSetting.REGISTRY_RESERVED_ID
                                ? 1f
                                : Math.min(1f, Math.abs(observerEntityInstance.getConductHandle()
                                        .getAffinity(playerIdentity)) / ReputeSetting.FACE_FAMILIAR_AFFINITY);
    }

    private float draw(EntityInstance playerEntityInstance, EntityInstance observerEntityInstance, long salt) {
        return (float) BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                observerEntityInstance.getConductHandle().getIdentity()
                        ^ playerEntityInstance.getConductHandle().getIdentity() * EngineSetting.FNV64_PRIME
                        ^ reputeLookBranch.resolveOutfit(playerEntityInstance) ^ salt,
                (int) Math.floor(clockManager.getCalendarDay()), 0));
    }

    boolean isPlaced(EntityInstance playerEntityInstance, EntityInstance observerEntityInstance) {
        return !reputeLookBranch.isCovered(playerEntityInstance)
                || isRecognized(playerEntityInstance, observerEntityInstance);
    }

    // Guise \\

    boolean isBelieved(
            EntityInstance playerEntityInstance,
            EntityInstance observerEntityInstance,
            GuiseHandle guiseHandle) {

        if (guiseHandle.isRightful(playerEntityInstance.getCareerHandle()))
            return true;

        if (lawManager.isHeardOf(playerEntityInstance, observerEntityInstance, guiseHandle.getCrimeID())
                || isRecognized(playerEntityInstance, observerEntityInstance))
            return false;

        return draw(playerEntityInstance, observerEntityInstance, ReputeSetting.GUISE_SALT ^ guiseHandle.getGuiseID())
                < guiseHandle.getTrust() * (isDoubting(observerEntityInstance) ? ReputeSetting.GUISE_DOUBT_SCALE : 1f);
    }

    private boolean isDoubting(EntityInstance observerEntityInstance) {
        return progressionManager.getMoralityShade(observerEntityInstance) > 0f
                && observerEntityInstance.getLevel() >= ReputeSetting.GUISE_DOUBT_LEVEL;
    }

    // Address \\

    String resolveAppearance(EntityInstance playerEntityInstance) {
        return resolveTitle(playerEntityInstance, reputeLookBranch.findGuise(playerEntityInstance));
    }

    String resolveGuiseTitle(EntityInstance playerEntityInstance, EntityInstance observerEntityInstance) {

        GuiseHandle guiseHandle = reputeLookBranch.findGuise(playerEntityInstance);

        return guiseHandle != null && isBelieved(playerEntityInstance, observerEntityInstance, guiseHandle)
                ? resolveTitle(playerEntityInstance, guiseHandle)
                : DialogueSetting.DIALOGUE_TEXT_NONE;
    }

    private String resolveTitle(EntityInstance playerEntityInstance, GuiseHandle guiseHandle) {
        return guiseHandle != null
                ? professionManager.getProfessionHandleFromProfessionID(guiseHandle.getProfessionID())
                        .getTitle(playerEntityInstance.getGenderID())
                : DialogueSetting.DIALOGUE_TEXT_NONE;
    }
}
