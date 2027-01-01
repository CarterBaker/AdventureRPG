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
     * its ground is reached from and the point it makes for, all in the frame of its home's chunk, whether it wanders
     * about there and how far, and the place it is kept at, where it is kept at one. A thing of its household's the
     * activity uses is known by its entry in the ledger, with where it stands, how the activity uses it and, where one
     * rests on it, how one lies; one it keeps beside, or whatever else it is busy with there, is what it faces. The
     * station is settled on the ground once: the post it stands at, where it fetches a thing it carries, and the
     * columns it wanders among, and whether everybody it shares the place with was in the world by then.
     */

    // Span
    private long startWindow;
    private long endWindow;

    // Activity
    private ActivityHandle activityHandle;

    // Aim
    private final Vector3 origin;
    private final Vector3 aim;
    private int place;
    private int wanderBlocks;
    private boolean wandering;
    private final Vector3 faced;
    private boolean facing;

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
    private boolean whole;

    // Constructor \\

    public NpcStationStruct() {

        // Aim
        this.origin = new Vector3();
        this.aim = new Vector3();
        this.faced = new Vector3();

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
        this.place = EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;
        this.wanderBlocks = 0;
        this.wandering = false;
        this.facing = false;
        this.thingEntry = EntitySetting.NPC_LEDGER_HOLDER_NONE;
        this.use = null;
        this.settled = false;
        this.grounded = false;
        this.whole = false;
        columns.clear();
    }

    public void useThing(int thingEntry, ActivityUse use) {

        this.thingEntry = thingEntry;
        this.use = use;

        if (use == ActivityUse.BESIDE)
            face(thing);
    }

    public void face(Vector3 point) {

        faced.set(point);
        this.facing = true;
    }

    public void wander(int wanderBlocks) {

        this.wandering = true;
        this.wanderBlocks = wanderBlocks;
    }

    public void setPlace(int place) {
        this.place = place;
    }

    public void leaveThing() {

        this.thingEntry = EntitySetting.NPC_LEDGER_HOLDER_NONE;
        this.use = null;
    }

    public void settle(boolean grounded, boolean whole) {

        this.settled = true;
        this.grounded = grounded;
        this.whole = whole;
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

    public boolean isFacing() {
        return facing;
    }

    public Vector3 getFaced() {
        return faced;
    }

    public int getPlace() {
        return place;
    }

    public int getThingEntry() {
        return thingEntry;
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

    public boolean isWhole() {
        return whole;
    }
}
