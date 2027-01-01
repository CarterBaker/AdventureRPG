package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entitymanager.EntityManager;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.kingdompipeline.kingdommanager.KingdomManager;
import application.bootstrap.lootpipeline.loottablemanager.LootTableManager;
import application.bootstrap.progressionpipeline.socialclass.SocialClassHandle;
import application.bootstrap.progressionpipeline.socialclassmanager.SocialClassManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class NpcDressBranch extends BranchPackage {

    /*
     * Puts clothes on whoever enters the world, for NpcManager. Somebody whose trade has clothes of its own, a guard or
     * a king, wears those, in the arms of whoever holds the land when it serves in them. Everybody else dresses by
     * class: how well off the province is, strayed by a draw of its own since not everyone shares in it alike, says
     * which of the ways its class dresses somebody goes about in.
     */

    // Internal
    private EntityManager entityManager;
    private LootTableManager lootTableManager;
    private SocialClassManager socialClassManager;
    private KingdomManager kingdomManager;
    private NpcLifeBranch npcLifeBranch;

    // Dress
    private short[][][] socialClassID2DressGearTableIDs;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.entityManager = get(EntityManager.class);
        this.lootTableManager = get(LootTableManager.class);
        this.socialClassManager = get(SocialClassManager.class);
        this.kingdomManager = get(KingdomManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
    }

    @Override
    protected void awake() {

        // Dress
        this.socialClassID2DressGearTableIDs = new short[socialClassManager.getSocialClassIDCount()][][];

        for (short i = EngineSetting.REGISTRY_RESERVED_ID + 1; i < socialClassID2DressGearTableIDs.length; i++)
            socialClassID2DressGearTableIDs[i] = resolveDresses(
                    socialClassManager.getSocialClassHandleFromSocialClassID(i));
    }

    private short[][] resolveDresses(SocialClassHandle socialClassHandle) {

        short[][] dressGearTableIDs = new short[socialClassHandle.getDressCount()][];

        for (int i = 0; i < dressGearTableIDs.length; i++) {

            String[] gearTableNames = socialClassHandle.getDress(i).getGearTableNames();

            dressGearTableIDs[i] = new short[gearTableNames.length];

            for (int j = 0; j < gearTableNames.length; j++)
                dressGearTableIDs[i][j] = lootTableManager.getLootTableIDFromLootTableName(gearTableNames[j]);
        }

        return dressGearTableIDs;
    }

    // Dress \\

    void dress(EntityInstance entityInstance, NpcHandle npcHandle, ChunkInstance chunkInstance) {

        long seed = npcLifeBranch.resolveNature(entityInstance.getConductHandle().getIdentity());

        entityManager.dressEntity(
                entityInstance,
                npcHandle.hasGear() ? npcHandle.getGearTableIDs() : findDress(entityInstance, chunkInstance, seed),
                seed,
                npcHandle.wearsArms() ? kingdomManager.findArms(chunkInstance) : null);
    }

    private short[] findDress(EntityInstance entityInstance, ChunkInstance chunkInstance, long seed) {

        short socialClassID = socialClassManager.resolveSocialClassID(entityInstance);
        float means = kingdomManager.findLife(
                chunkInstance.getWorldHandle(), kingdomManager.locateProvince(chunkInstance)).getProsperity()
                + (BiomeFieldUtility.hash01(seed ^ EntitySetting.NPC_DRESS_MEANS_SALT) - EngineSetting.HALF)
                        * EntitySetting.NPC_DRESS_MEANS_STRAY;

        return socialClassID2DressGearTableIDs[socialClassID][
                socialClassManager.getSocialClassHandleFromSocialClassID(socialClassID).findDress(means)];
    }
}
