package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.npc.NpcTripStruct;
import application.bootstrap.kingdompipeline.kingdommanager.KingdomManager;
import application.bootstrap.shoppipeline.ShopSetting;
import application.bootstrap.shoppipeline.shop.ShopInstance;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcKeeperBranch extends BranchPackage {

    /*
     * Keeps the shops of the world in the hands of its people, for NpcManager. stand() stands the shop of a home that
     * is one, once its household's own things stand and for as long as anybody lives there, and appoints the first in
     * the household, its head before the rest, to keep it; arrive() and leave() pass it on as they come and go, and
     * open and close the pack a peddler, or one of a household away on a trip to trade, carries. A shop whose people
     * are all away stands with nobody minding it, and nobody visiting a home keeps its shop. keep() has whoever keeps a
     * shop come over to what a customer set down in it, look it over, say what it makes of it and wait on the customer
     * a while before going back to its day, and watch() has it look up at a customer every so often while it stands
     * about. brief() writes the business between a keeper and whoever speaks to it into a talk before every turn, and
     * settle() carries out what a reply to it does.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private ShopManager shopManager;
    private KingdomManager kingdomManager;
    private IntentManager intentManager;
    private NpcManager npcManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcPerceptionBranch npcPerceptionBranch;
    private NpcPossessionBranch npcPossessionBranch;
    private NpcRoutineBranch npcRoutineBranch;
    private NpcSteerBranch npcSteerBranch;
    private NpcSpeechBranch npcSpeechBranch;

    // Scratch
    private ObjectArrayList<EntityInstance> playerScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.playerScratch = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.shopManager = get(ShopManager.class);
        this.kingdomManager = get(KingdomManager.class);
        this.intentManager = get(IntentManager.class);
        this.npcManager = get(NpcManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
        this.npcPossessionBranch = get(NpcPossessionBranch.class);
        this.npcRoutineBranch = get(NpcRoutineBranch.class);
        this.npcSteerBranch = get(NpcSteerBranch.class);
        this.npcSpeechBranch = get(NpcSpeechBranch.class);
    }

    // Stand \\

    void stand(
            int place,
            long placeIdentity,
            ChunkInstance chunkInstance,
            WorldSpawnStruct worldSpawnStruct,
            boolean kept) {

        short[] shopIDs = worldSpawnStruct.getConstruct().getShopIDs();

        if (shopIDs.length == 0 || !worldSpawnStruct.getDwelling().isMain() || !npcPossessionBranch.isStood(place)
                || !npcPossessionBranch.isHomeLoaded(
                        chunkInstance.getWorldHandle(), chunkInstance.getCoordinate(), worldSpawnStruct))
            return;

        boolean unseen = !npcPerceptionBranch.isWatchedAt(
                chunkInstance.getWorldHandle(), chunkInstance.getCoordinate(), worldSpawnStruct.getBlockX(),
                worldSpawnStruct.getBlockY() + EntitySetting.NPC_SEEN_EYE_BLOCKS, worldSpawnStruct.getBlockZ());

        if (kept) {

            int drawn = Math.min(shopIDs.length - 1, (int) (BiomeFieldUtility.hash01(
                    placeIdentity ^ EntitySetting.NPC_KEEPER_SHOP_SALT) * shopIDs.length));

            shopManager.stand(shopIDs[drawn], placeIdentity, chunkInstance, worldSpawnStruct, unseen);
            appoint(placeIdentity, EntitySetting.NPC_TABLE_SLOT_NONE);
        }
        else if (unseen)
            shopManager.close(placeIdentity);
    }

    void close(long placeIdentity) {
        shopManager.close(placeIdentity);
    }

    // Appoint \\

    void arrive(int resident) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        long identity = entityInstance.getConductHandle().getIdentity();
        short packID = resolvePackID(resident);

        if (packID != ShopSetting.SHOP_NONE) {
            shopManager.open(packID, identity, entityInstance, kingdomManager.locateProvince(entityInstance));
            return;
        }

        shopManager.close(identity);
        appoint(npcTableStruct.getHomeIdentity(resident), EntitySetting.NPC_TABLE_SLOT_NONE);
    }

    void leave(int resident) {
        if (resolvePackID(resident) != ShopSetting.SHOP_NONE)
            shopManager.close(npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity());
        else
            stepDown(resident);
    }

    void stepDown(int resident) {

        ShopInstance shopInstance = findShop(resident);

        if (shopInstance == null || resolvePackID(resident) != ShopSetting.SHOP_NONE
                || shopInstance.getKeeper() != npcTableStruct.getEntityInstance(resident))
            return;

        shopInstance.setKeeper(null);
        appoint(npcTableStruct.getHomeIdentity(resident), resident);
    }

    private short resolvePackID(int resident) {

        NpcTripStruct npcTripStruct = npcTableStruct.getTrip(resident);
        NpcHandle npcHandle = npcTableStruct.getNpcHandle(resident);

        if (npcHandle.hasShop())
            return npcHandle.getShopID();

        return npcTripStruct != null && (npcTableStruct.isRoaming(resident)
                || npcTableStruct.getRole(resident) == NpcHouseholdRole.VISITOR)
                ? npcTripStruct.getTripHandle().getShopID() : ShopSetting.SHOP_NONE;
    }

    private void appoint(long placeIdentity, int leaving) {

        ShopInstance shopInstance = shopManager.findShop(placeIdentity);

        if (shopInstance == null)
            return;

        int appointed = EntitySetting.NPC_TABLE_SLOT_NONE;

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int resident = npcTableStruct.get(i);

            if (resident == leaving || npcTableStruct.getHomeIdentity(resident) != placeIdentity
                    || npcTableStruct.getRole(resident) == NpcHouseholdRole.VISITOR
                    || npcTableStruct.isYoung(resident) || npcTableStruct.isFallen(resident))
                continue;

            if (appointed == EntitySetting.NPC_TABLE_SLOT_NONE || outranks(resident, appointed))
                appointed = resident;
        }

        if (appointed != EntitySetting.NPC_TABLE_SLOT_NONE)
            shopInstance.setKeeper(npcTableStruct.getEntityInstance(appointed));
    }

    private boolean outranks(int resident, int otherResident) {

        int order = npcTableStruct.getRole(resident).compareTo(npcTableStruct.getRole(otherResident));

        return order < 0 || order == 0
                && npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity()
                        < npcTableStruct.getEntityInstance(otherResident).getConductHandle().getIdentity();
    }

    // Keep \\

    boolean keep(int resident, float deltaTime) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        ShopInstance shopInstance = findShop(resident);

        if (shopInstance == null || shopInstance.getKeeper() != entityInstance
                || !shopManager.isLookDue(shopInstance) || (shopInstance.isLooked() && !shopInstance.isWaiting()))
            return false;

        npcRoutineBranch.release(resident);
        shopInstance.advanceWait(deltaTime);

        if (shopInstance.isLooked()) {
            npcSteerBranch.face(entityInstance, shopInstance.getSeller());
            return true;
        }

        if (shopInstance.isWaiting() && walkTo(resident, shopInstance.getOffered(), deltaTime))
            return true;

        shopManager.look(shopInstance);
        npcSpeechBranch.bark(resident, shopInstance.getSeller(), intentManager.getAppraisedIntentID());

        return true;
    }

    private boolean walkTo(int resident, WorldItemInstance worldItemInstance, float deltaTime) {

        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        boolean walking = npcSteerBranch.steer(
                resident,
                worldItemInstance.getChunkCoordinate(),
                (worldItemInstance.getMinX() + worldItemInstance.getMaxX()) * EngineSetting.HALF / resolution,
                worldItemInstance.getMinY() / resolution,
                (worldItemInstance.getMinZ() + worldItemInstance.getMaxZ()) * EngineSetting.HALF / resolution,
                EntitySetting.NPC_KEEPER_REACH_BLOCKS,
                deltaTime);

        if (walking)
            npcTableStruct.getEntityInstance(resident).getEntityInputHandle().setWalk(true);

        return walking;
    }

    // Watch \\

    boolean watch(int resident) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        ShopInstance shopInstance = findShop(resident);

        if (shopInstance == null || shopInstance.getKeeper() != entityInstance || !shopInstance.isBuilding()
                || npcPerceptionBranch.isAsleep(resident)
                || npcLifeBranch.drawAt(
                        shopInstance.getIdentity(), EntitySetting.NPC_KEEPER_WATCH_SALT,
                        npcLifeBranch.resolveWindow(EntitySetting.NPC_KEEPER_WATCH_SECONDS))
                        >= EntitySetting.NPC_KEEPER_WATCH_SHARE)
            return false;

        npcPerceptionBranch.collectPlayers(playerScratch);

        for (int i = 0; i < playerScratch.size(); i++)
            if (npcManager.findHome(playerScratch.get(i)) == shopInstance.getIdentity()) {
                npcSteerBranch.face(entityInstance, playerScratch.get(i));
                return true;
            }

        return false;
    }

    // Talk \\

    void brief(int resident, EntityInstance entityInstance, DialogueExchangeInstance dialogueExchangeInstance) {

        ShopInstance shopInstance = findShop(resident);

        if (shopInstance != null && !npcTableStruct.isYoung(resident))
            shopManager.brief(
                    shopInstance, entityInstance, dialogueExchangeInstance.getHeard(),
                    dialogueExchangeInstance.getMatters());
    }

    void settle(int resident, EntityInstance entityInstance, DialogueExchangeInstance dialogueExchangeInstance) {

        ShopInstance shopInstance = findShop(resident);

        if (shopInstance == null)
            return;

        switch (dialogueExchangeInstance.getAction()) {
            case PAY -> shopManager.pay(shopInstance, entityInstance);
            case HAGGLE -> shopManager.haggle(shopInstance, entityInstance, dialogueExchangeInstance.getHeard());
            case ACCEPT -> shopManager.accept(shopInstance, entityInstance);
            case REFUSE -> shopManager.refuse(shopInstance);
            default -> {
            }
        }
    }

    ShopInstance findShop(int resident) {
        return shopManager.findShop(resolvePackID(resident) != ShopSetting.SHOP_NONE
                ? npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity()
                : npcTableStruct.getHomeIdentity(resident));
    }
}
