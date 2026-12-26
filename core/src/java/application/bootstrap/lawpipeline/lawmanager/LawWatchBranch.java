package application.bootstrap.lawpipeline.lawmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityState;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.lawpipeline.LawSetting;
import application.bootstrap.lawpipeline.crime.CrimeVisitStruct;
import application.bootstrap.lawpipeline.crimemanager.CrimeManager;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class LawWatchBranch extends BranchPackage {

    /*
     * Watches what players do in other people's places, for LawManager. A thing that is somebody's may be handled in
     * its owner's place, as a shop's goods are, and becomes stolen the moment it is carried out unpaid. Each player's
     * stay in a place is held while it lasts: whether anybody noticed it there, and whether with something of the
     * place in hand, which outside an open shop has whoever saw it call out. Carried out seen, the wrong is known on
     * the spot; noticed there and then missing something, the place comes to suspect the visitor in a day or so;
     * neither, and nobody ever learns of it. Walking softly past people who would hear a runner is practice for
     * whoever does it.
     */

    // Internal
    private NpcManager npcManager;
    private ShopManager shopManager;
    private CrimeManager crimeManager;
    private DeedManager deedManager;
    private ProgressionManager progressionManager;
    private LawNewsBranch lawNewsBranch;

    // Visits
    private ObjectArrayList<CrimeVisitStruct> visits;

    // Scratch
    private ObjectArrayList<EntityInstance> playerScratch;
    private ObjectArrayList<ItemInstance> itemScratch;

    // Internal \\

    @Override
    protected void create() {

        // Visits
        this.visits = new ObjectArrayList<>();

        // Scratch
        this.playerScratch = new ObjectArrayList<>();
        this.itemScratch = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.npcManager = get(NpcManager.class);
        this.shopManager = get(ShopManager.class);
        this.crimeManager = get(CrimeManager.class);
        this.deedManager = get(DeedManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.lawNewsBranch = get(LawNewsBranch.class);
    }

    // Watch \\

    void watch() {

        npcManager.collectPlayers(playerScratch);

        for (int i = visits.size() - 1; i >= 0; i--)
            if (!playerScratch.contains(visits.get(i).getVisitor()))
                visits.remove(i);

        for (int i = 0; i < playerScratch.size(); i++)
            watch(playerScratch.get(i));

        playerScratch.clear();
        itemScratch.clear();
    }

    private void watch(EntityInstance entityInstance) {

        CrimeVisitStruct crimeVisitStruct = resolveVisit(entityInstance);

        shopManager.collectUnpaid(entityInstance, itemScratch);

        long placeIdentity = resolvePlace(entityInstance);

        carryOut(crimeVisitStruct, placeIdentity);

        if (placeIdentity != crimeVisitStruct.getPlaceIdentity())
            crimeVisitStruct.begin(placeIdentity);

        int noticing = npcManager.findNoticing(entityInstance);

        if (noticing != EntitySetting.NPC_TABLE_SLOT_NONE)
            notice(crimeVisitStruct, noticing);
        else if (entityInstance.getEntityStateHandle().getMovementState() == EntityState.WALKING
                && npcManager.isSomeoneAbout(entityInstance))
            progressionManager.perform(entityInstance, deedManager.getSlippedByDeedID(), 1f);
    }

    private CrimeVisitStruct resolveVisit(EntityInstance entityInstance) {

        for (int i = 0; i < visits.size(); i++)
            if (visits.get(i).getVisitor() == entityInstance)
                return visits.get(i);

        CrimeVisitStruct crimeVisitStruct = new CrimeVisitStruct(entityInstance);

        visits.add(crimeVisitStruct);

        return crimeVisitStruct;
    }

    private long resolvePlace(EntityInstance entityInstance) {

        for (int i = 0; i < itemScratch.size(); i++)
            if (shopManager.isAtPeddler(itemScratch.get(i).getOwnerIdentity(), entityInstance))
                return itemScratch.get(i).getOwnerIdentity();

        return npcManager.findHome(entityInstance);
    }

    // Notice \\

    private void notice(CrimeVisitStruct crimeVisitStruct, int noticing) {

        if (crimeVisitStruct.getPlaceIdentity() == LawSetting.LAW_PLACE_NONE)
            return;

        boolean holding = false;

        for (int i = 0; i < itemScratch.size(); i++)
            holding |= itemScratch.get(i).getOwnerIdentity() == crimeVisitStruct.getPlaceIdentity();

        if (holding && !crimeVisitStruct.isSeen() && !shopManager.isTrading(crimeVisitStruct.getPlaceIdentity()))
            npcManager.catchTaking(noticing, crimeVisitStruct.getVisitor());

        crimeVisitStruct.notice(holding);
    }

    // Carry \\

    private void carryOut(CrimeVisitStruct crimeVisitStruct, long placeIdentity) {

        EntityInstance entityInstance = crimeVisitStruct.getVisitor();
        float worth = 0f;

        for (int i = 0; i < itemScratch.size(); i++) {

            ItemInstance itemInstance = itemScratch.get(i);

            if (itemInstance.getOwnerIdentity() == placeIdentity)
                continue;

            if (itemInstance.getOwnerIdentity() == crimeVisitStruct.getPlaceIdentity())
                worth += shopManager.getWorth(itemInstance);

            itemInstance.setStolen(true);
            entityInstance.getInventoryHandle().markChanged();
            progressionManager.perform(entityInstance, deedManager.getTheftDeedID(), 1f);
        }

        if (worth > 0f && crimeVisitStruct.isNoticed())
            lawNewsBranch.charge(entityInstance, crimeVisitStruct.getPlaceIdentity(), crimeManager.getTheftCrimeID(),
                    worth, crimeVisitStruct.isSeen());
    }
}
