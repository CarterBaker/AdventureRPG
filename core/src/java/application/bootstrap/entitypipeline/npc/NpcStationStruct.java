package application.bootstrap.entitypipeline.npc;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.activity.ActivityHandle;
import application.bootstrap.entitypipeline.activity.ActivityUse;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.longs.LongArrayList;

public class NpcStationStruct extends StructPackage {

    /*
     * Where one resident's day has it for one stretch, as NpcRoutineBranch works it out from the clock: the windows of
     * its own day the stretch runs over, the activity it keeps there (none when it only idles about home), the point
     * its ground is reached from and the point it makes for, all in the frame of its home's chunk, and whether it
     * wanders about there, and how far. A thing of its household's the activity uses is known by its entry in the
     * ledger, with where it stands, how the activity uses it and, where one rests on it, how one lies. NpcJourneyBranch
     * settles the station on the ground once: the post it stands at, where it fetches a thing it carries, and the
     * columns it wanders among.
     */

    // Span
    private long startWindow;
    private long endWindow;

    // Activity
    private ActivityHandle activityHandle;

    // Aim
    private final Vector3 origin;
    private final Vector3 aim;
    private int wanderBlocks;
    private boolean wandering;
    private boolean spread;

    // Thing
    private int thingEntry;
    private ActivityUse use;
    private final Vector3 thing;
    private final Vector3 lie;

    // Ground
    private final Vector3 post;
    private final Vector3 fetch;
    private final LongArrayList columns;
    private boolean settled;
    private boolean grounded;

    // Constructor \\

    public NpcStationStruct() {

        // Aim
        this.origin = new Vector3();
        this.aim = new Vector3();

        // Thing
        this.thing = new Vector3();
        this.lie = new Vector3();

        // Ground
        this.post = new Vector3();
        this.fetch = new Vector3();
        this.columns = new LongArrayList();

        clear();
    }

    // Management \\

    public void clear() {
        begin(0L, 0L, null);
    }

    public void begin(long startWindow, long endWindow, ActivityHandle activityHandle) {

        this.startWindow = startWindow;
        this.endWindow = endWindow;
        this.activityHandle = activityHandle;
        this.wanderBlocks = 0;
        this.wandering = false;
        this.spread = false;
        this.thingEntry = EntitySetting.NPC_LEDGER_HOLDER_NONE;
        this.use = null;
        this.settled = false;
        this.grounded = false;
        columns.clear();
    }

    public void useThing(int thingEntry, ActivityUse use) {

        this.thingEntry = thingEntry;
        this.use = use;
    }

    public void wander(int wanderBlocks) {

        this.wandering = true;
        this.wanderBlocks = wanderBlocks;
    }

    public void setSpread(boolean spread) {
        this.spread = spread;
    }

    public void settle(boolean grounded) {

        this.settled = true;
        this.grounded = grounded;
    }

    // Accessible \\

    public boolean spans(long window) {
        return window >= startWindow && window < endWindow;
    }

    public long getStartWindow() {
        return startWindow;
    }

    public long getEndWindow() {
        return endWindow;
    }

    public ActivityHandle getActivityHandle() {
        return activityHandle;
    }

    public Vector3 getOrigin() {
        return origin;
    }

    public Vector3 getAim() {
        return aim;
    }

    public int getWanderBlocks() {
        return wanderBlocks;
    }

    public boolean isWandering() {
        return wandering;
    }

    public boolean isSpread() {
        return spread;
    }

    public boolean usesThing(ActivityUse activityUse) {
        return use == activityUse;
    }

    public int getCarriedEntry() {
        return use == ActivityUse.HAND ? thingEntry : EntitySetting.NPC_LEDGER_HOLDER_NONE;
    }

    public Vector3 getThing() {
        return thing;
    }

    public Vector3 getLie() {
        return lie;
    }

    public Vector3 getPost() {
        return post;
    }

    public Vector3 getFetch() {
        return fetch;
    }

    public LongArrayList getColumns() {
        return columns;
    }

    public boolean isSettled() {
        return settled;
    }

    public boolean isGrounded() {
        return grounded;
    }
}
