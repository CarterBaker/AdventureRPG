package application.bootstrap.reputepipeline.reputemanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entitymanager.EntityManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.reputepipeline.ReputeSetting;
import application.bootstrap.reputepipeline.guise.GuiseHandle;
import application.bootstrap.reputepipeline.guisemanager.GuiseManager;
import application.bootstrap.reputepipeline.repute.PortraitStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.graphics.color.Color;
import engine.util.registry.RegistryUtility;

public class ReputeManager extends ManagerPackage {

    /*
     * Who is known where, and as whom. ReputeRenownBranch holds how well known a player is to anybody from the deeds it
     * did and how far word of them has come, ReputeLookBranch what can be told of somebody by looking, ReputeFaceBranch
     * who knows a face under what hides it and who believes a guise, and ReputeBountyBranch who is wanted where and for
     * how much. ReputeFactBranch and ReputeEffectBranch lend all of it to encounters. Everything is worked out from the
     * two beings, the place and the day; only what a player did is kept. Anybody who is not a player knows its own
     * kind, so only a player is ever a stranger.
     */

    // Internal
    private PlayerManager playerManager;
    private EntityManager entityManager;
    private GuiseManager guiseManager;

    // Branches
    private ReputeRenownBranch reputeRenownBranch;
    private ReputeLookBranch reputeLookBranch;
    private ReputeFaceBranch reputeFaceBranch;
    private ReputeBountyBranch reputeBountyBranch;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.reputeRenownBranch = create(ReputeRenownBranch.class);
        this.reputeLookBranch = create(ReputeLookBranch.class);
        this.reputeFaceBranch = create(ReputeFaceBranch.class);
        this.reputeBountyBranch = create(ReputeBountyBranch.class);
        create(ReputeFactBranch.class);
        create(ReputeEffectBranch.class);
    }

    @Override
    protected void get() {

        // Internal
        this.playerManager = get(PlayerManager.class);
        this.entityManager = get(EntityManager.class);
        this.guiseManager = get(GuiseManager.class);
    }

    // Renown \\

    public void spread(EntityInstance entityInstance, float renown) {
        if (playerManager.isPlayer(entityInstance) && renown > 0f)
            reputeRenownBranch.spread(entityInstance, renown);
    }

    public float getFame(EntityInstance playerEntityInstance, EntityInstance observerEntityInstance) {
        return reputeRenownBranch.getFame(playerEntityInstance, observerEntityInstance);
    }

    // Look \\

    public boolean isCovered(EntityInstance entityInstance) {
        return reputeLookBranch.isCovered(entityInstance);
    }

    public long resolveOutfit(EntityInstance entityInstance) {
        return reputeLookBranch.resolveOutfit(entityInstance);
    }

    public GuiseHandle findGuise(EntityInstance entityInstance) {
        return reputeLookBranch.findGuise(entityInstance);
    }

    // Face \\

    public boolean isStranger(EntityInstance entityInstance, EntityInstance observerEntityInstance) {
        return playerManager.isPlayer(entityInstance)
                && !reputeFaceBranch.isRecognized(entityInstance, observerEntityInstance);
    }

    public boolean isPlaced(EntityInstance entityInstance, EntityInstance observerEntityInstance) {
        return reputeFaceBranch.isPlaced(entityInstance, observerEntityInstance);
    }

    public boolean isBelieved(
            EntityInstance entityInstance,
            EntityInstance observerEntityInstance,
            GuiseHandle guiseHandle) {
        return reputeFaceBranch.isBelieved(entityInstance, observerEntityInstance, guiseHandle);
    }

    public String resolveAppearance(EntityInstance entityInstance) {
        return reputeFaceBranch.resolveAppearance(entityInstance);
    }

    public String resolveGuiseTitle(EntityInstance entityInstance, EntityInstance observerEntityInstance) {
        return reputeFaceBranch.resolveGuiseTitle(entityInstance, observerEntityInstance);
    }

    // Impostors \\

    public void disguise(EntityInstance entityInstance, String npcName, long seed) {
        for (short guiseID = EngineSetting.REGISTRY_RESERVED_ID + 1; guiseID < guiseManager.getGuiseIDCount();
                guiseID++) {

            GuiseHandle guiseHandle = guiseManager.getGuiseHandleFromGuiseID(guiseID);

            if (!guiseHandle.isTakenBy(npcName) || BiomeFieldUtility.hash01(
                    seed ^ RegistryUtility.toNameSeed(guiseHandle.getGuiseName()) * EngineSetting.FNV64_PRIME
                            ^ ReputeSetting.GUISE_IMPOSTOR_SALT) >= guiseHandle.getImpostorChance())
                continue;

            entityManager.dressEntity(entityInstance, guiseHandle.getOutfitTableIDs(), seed, null);
            return;
        }
    }

    // Bounty \\

    public int getBounty(EntityInstance playerEntityInstance, EntityInstance observerEntityInstance) {
        return reputeBountyBranch.getBounty(playerEntityInstance, observerEntityInstance);
    }

    public PortraitStruct findWanted(WorldHandle worldHandle, double worldX, double worldZ) {
        return reputeBountyBranch.findWanted(worldHandle, worldX, worldZ);
    }

    public PortraitStruct portray(short genderID, Color hairColor, int silver) {
        return reputeBountyBranch.portray(genderID, hairColor, false, silver);
    }

    public void earnBounty(EntityInstance entityInstance, long outlawIdentity, int silver) {
        if (playerManager.isPlayer(entityInstance))
            reputeBountyBranch.earn(entityInstance, outlawIdentity, silver);
    }

    public int getBountyDue(EntityInstance playerEntityInstance) {
        return reputeBountyBranch.getDue(playerEntityInstance);
    }

    public void payBounty(EntityInstance playerEntityInstance, float share) {
        reputeBountyBranch.pay(playerEntityInstance, share);
    }
}
