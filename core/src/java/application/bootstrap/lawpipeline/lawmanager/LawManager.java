package application.bootstrap.lawpipeline.lawmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.lawpipeline.LawSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.ManagerPackage;

public class LawManager extends ManagerPackage {

    /*
     * The law as the people of a world hold it between them, for no court ever sits. Every LAW_WATCH_SECONDS it has
     * LawWatchBranch look at what the players carry out of other people's places, and charge() keeps a wrong somebody
     * knows of in the world's saves. Who has heard of it is a matter of where a being stands and what day it is, so
     * every question here is asked of an observer: isCharged() and isBanished() say what it holds against a being,
     * getFine() and describeCharge() what it asks to make it good and what for, isBelieved() whether a mere suspicion
     * can be talked away, and isMissed() whether it has heard that a thing was stolen. atone() pays the fine and hands
     * the goods back, dismiss() drops a suspicion, and defy() has whoever would not pay banished from wherever the
     * wrong is known.
     */

    // Internal
    private ClockManager clockManager;

    // Branches
    private LawWatchBranch lawWatchBranch;
    private LawNewsBranch lawNewsBranch;
    private LawFineBranch lawFineBranch;

    // Watch
    private float watchSeconds;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.lawNewsBranch = create(LawNewsBranch.class);
        this.lawFineBranch = create(LawFineBranch.class);
        this.lawWatchBranch = create(LawWatchBranch.class);
    }

    @Override
    protected void get() {
        this.clockManager = get(ClockManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        if (clockManager.isPaused())
            return;

        this.watchSeconds += internal.getDeltaTime();

        if (watchSeconds < LawSetting.LAW_WATCH_SECONDS)
            return;

        this.watchSeconds = 0f;
        lawWatchBranch.watch();
    }

    // Charge \\

    public void charge(
            EntityInstance offenderEntityInstance,
            long wrongedIdentity,
            short crimeID,
            float worth,
            boolean certain) {
        lawNewsBranch.charge(offenderEntityInstance, wrongedIdentity, crimeID, worth, certain);
    }

    public void report(
            EntityInstance offenderEntityInstance,
            long wrongedIdentity,
            short crimeID,
            double worldX,
            double worldZ,
            double day,
            boolean certain,
            long outfit) {
        lawNewsBranch.report(
                offenderEntityInstance, wrongedIdentity, crimeID, worldX, worldZ, day, 0f, certain, outfit);
    }

    public void silence(EntityInstance offenderEntityInstance, long wrongedIdentity, short crimeID) {
        lawNewsBranch.silence(offenderEntityInstance, wrongedIdentity, crimeID);
    }

    public void miss(WorldHandle worldHandle, long wrongedIdentity, short crimeID, double worldX, double worldZ) {
        lawNewsBranch.miss(worldHandle, wrongedIdentity, crimeID, worldX, worldZ);
    }

    public void solve(WorldHandle worldHandle, long wrongedIdentity, short crimeID) {
        lawNewsBranch.solve(worldHandle, wrongedIdentity, crimeID);
    }

    public void drop(EntityInstance offenderEntityInstance, long wrongedIdentity, short crimeID) {
        lawNewsBranch.drop(offenderEntityInstance, wrongedIdentity, crimeID);
    }

    // Heard \\

    public boolean isKnown(EntityInstance offenderEntityInstance, long wrongedIdentity, short crimeID) {
        return lawNewsBranch.isKnown(offenderEntityInstance, wrongedIdentity, crimeID);
    }

    public boolean isUnsolved(long wrongedIdentity, short crimeID, EntityInstance observerEntityInstance) {
        return lawNewsBranch.isUnsolved(wrongedIdentity, crimeID, observerEntityInstance);
    }

    public boolean isCharged(EntityInstance offenderEntityInstance, EntityInstance observerEntityInstance) {
        return !lawNewsBranch.hear(offenderEntityInstance, observerEntityInstance).isEmpty();
    }

    public boolean isHeardOf(
            EntityInstance offenderEntityInstance,
            EntityInstance observerEntityInstance,
            short crimeID) {
        return lawNewsBranch.isHeardOf(offenderEntityInstance, observerEntityInstance, crimeID);
    }

    public boolean isBanished(EntityInstance offenderEntityInstance, EntityInstance observerEntityInstance) {
        return lawFineBranch.isBanished(lawNewsBranch.hear(offenderEntityInstance, observerEntityInstance));
    }

    public boolean isWrongedBy(
            EntityInstance offenderEntityInstance,
            EntityInstance observerEntityInstance,
            long home) {
        return lawFineBranch.isWronged(
                lawNewsBranch.hear(offenderEntityInstance, observerEntityInstance),
                observerEntityInstance.getConductHandle().getIdentity(),
                home);
    }

    public boolean isMissed(ItemInstance itemInstance, EntityInstance observerEntityInstance) {
        return itemInstance.isStolen()
                && lawNewsBranch.isMissed(itemInstance.getOwnerIdentity(), observerEntityInstance);
    }

    // Fine \\

    public boolean isCertain(EntityInstance offenderEntityInstance, EntityInstance observerEntityInstance) {
        return lawFineBranch.isCertain(lawNewsBranch.hear(offenderEntityInstance, observerEntityInstance));
    }

    public boolean isBelieved(EntityInstance offenderEntityInstance, EntityInstance observerEntityInstance) {
        return lawFineBranch.isBelieved(
                lawNewsBranch.hear(offenderEntityInstance, observerEntityInstance), offenderEntityInstance,
                observerEntityInstance);
    }

    public String describeCharge(EntityInstance offenderEntityInstance, EntityInstance observerEntityInstance) {
        return lawFineBranch.describe(lawNewsBranch.hear(offenderEntityInstance, observerEntityInstance));
    }

    public int getFine(EntityInstance offenderEntityInstance, EntityInstance observerEntityInstance) {
        return lawFineBranch.resolveFine(
                lawNewsBranch.hear(offenderEntityInstance, observerEntityInstance), offenderEntityInstance);
    }

    public int getPostedFine(
            EntityInstance offenderEntityInstance,
            WorldHandle worldHandle,
            double worldX,
            double worldZ,
            boolean covered) {
        return lawFineBranch.resolveFine(
                lawNewsBranch.hearPosted(offenderEntityInstance, worldHandle, worldX, worldZ, covered),
                offenderEntityInstance);
    }

    public boolean atone(EntityInstance offenderEntityInstance, EntityInstance observerEntityInstance) {
        return lawFineBranch.atone(
                lawNewsBranch.hear(offenderEntityInstance, observerEntityInstance), offenderEntityInstance);
    }

    public void dismiss(EntityInstance offenderEntityInstance, EntityInstance observerEntityInstance) {
        lawFineBranch.dismiss(
                lawNewsBranch.hear(offenderEntityInstance, observerEntityInstance), offenderEntityInstance);
    }

    public void defy(EntityInstance offenderEntityInstance, EntityInstance observerEntityInstance) {
        lawFineBranch.defy(
                lawNewsBranch.hear(offenderEntityInstance, observerEntityInstance), offenderEntityInstance);
    }
}
