package application.bootstrap.entitypipeline.npc;

import java.util.Arrays;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.activity.ActivityPlace;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NpcJourneyStruct extends StructPackage {

    /*
     * One resident's way through its day as NpcJourneyBranch keeps it: how far its own clock runs from the calendar's,
     * the station it is kept at and the one before it, and the leg it is on now — the windows the leg covers, the
     * seconds it sets out and arrives at, and the way there as points in one chunk's frame, each with its distance
     * along, so where it is at any moment is read off its clock. The way is laid a stretch at a time, and how far that
     * has come is kept too, and whether it squeezes past what stands in the way for want of any other. Along it a
     * resident may go through doors, set a thing back and take another up, each at a distance of its own. A leg whose
     * ground is not in the world yet is asked for again a little later. How far along it has been shown to walk is
     * kept beside that, so one held up catches up on foot. The place its identity draws for each kind of place it goes
     * to is kept too, once drawn. A resident is placed once it stands in the world at all, followed while it keeps to
     * its way, and strayed from the moment a player's doing took it off until it stands where its day has it again.
     */

    // Clock
    private double leadSeconds;
    private boolean clocked;

    // Visited
    private final int[] visitedPlaces;

    // Station
    private NpcStationStruct npcStationStruct;
    private NpcStationStruct previousNpcStationStruct;
    private long leadEndWindow;
    private float leadSpanSeconds;

    // Leg
    private long startWindow;
    private long endWindow;
    private boolean leading;
    private double retrySeconds;
    private double departSeconds;
    private double arriveSeconds;

    // Way
    private final Vector3 goal;
    private long frameChunkCoordinate;
    private final FloatArrayList points;
    private int segment;
    private float walked;

    // Laying
    private NpcJourneyStage npcJourneyStage;
    private float leftBlocks;
    private boolean squeezing;

    // Doors
    private final ObjectArrayList<WorldItemInstance> doors;
    private final FloatArrayList doorBlocks;
    private int door;

    // Things
    private int putEntry;
    private float putBlocks;
    private int takeEntry;
    private float takeBlocks;

    // Facing
    private float facing;

    // State
    private boolean reached;
    private boolean placed;
    private boolean followed;
    private boolean strayed;
    private boolean stale;
    private boolean wary;

    // Constructor \\

    public NpcJourneyStruct() {

        // Visited
        this.visitedPlaces = new int[ActivityPlace.VALUES.length];

        // Station
        this.npcStationStruct = new NpcStationStruct();
        this.previousNpcStationStruct = new NpcStationStruct();

        // Way
        this.goal = new Vector3();
        this.points = new FloatArrayList();

        // Doors
        this.doors = new ObjectArrayList<>();
        this.doorBlocks = new FloatArrayList();

        clear();
    }

    // Management \\

    public void clear() {

        npcStationStruct.clear();
        previousNpcStationStruct.clear();
        retrySeconds = 0.0;
        clocked = false;
        startWindow = 0L;
        endWindow = 0L;
        reached = false;
        placed = false;
        followed = false;
        strayed = false;
        stale = false;
        wary = false;
        forgetVisited();
        beginWay(0L);
    }

    public void forgetVisited() {
        Arrays.fill(visitedPlaces, EntitySetting.NPC_PLACE_TABLE_INDEX_UNRESOLVED);
    }

    public void setVisited(ActivityPlace activityPlace, int place) {
        visitedPlaces[activityPlace.ordinal()] = place;
    }

    public void moveHouse() {

        this.clocked = false;
        this.stale = true;
        forgetVisited();
    }

    public void setClock(double leadSeconds) {

        this.leadSeconds = leadSeconds;
        this.clocked = true;
    }

    public NpcStationStruct turnStation() {

        NpcStationStruct leftNpcStationStruct = npcStationStruct;

        this.npcStationStruct = previousNpcStationStruct;
        this.previousNpcStationStruct = leftNpcStationStruct;

        return npcStationStruct;
    }

    public void lead(long leadEndWindow, float leadSpanSeconds) {

        this.leadEndWindow = leadEndWindow;
        this.leadSpanSeconds = leadSpanSeconds;
    }

    public void span(long startWindow, long endWindow, boolean leading) {

        this.startWindow = startWindow;
        this.endWindow = endWindow;
        this.leading = leading;
        this.stale = false;
    }

    public void schedule(double departSeconds, double arriveSeconds) {

        this.departSeconds = departSeconds;
        this.arriveSeconds = arriveSeconds;
    }

    public void postpone(double retrySeconds) {
        this.retrySeconds = retrySeconds;
    }

    public void retryAt(double retrySeconds) {

        this.retrySeconds = retrySeconds;
        this.stale = true;
    }

    // Way \\

    public void setGoal(Vector3 goal) {
        this.goal.set(goal);
    }

    public void beginWay(long frameChunkCoordinate) {

        this.frameChunkCoordinate = frameChunkCoordinate;
        this.npcJourneyStage = NpcJourneyStage.LAID;
        this.door = 0;
        this.segment = 0;
        this.walked = 0f;
        this.putEntry = EntitySetting.NPC_LEDGER_HOLDER_NONE;
        this.putBlocks = 0f;
        this.takeEntry = EntitySetting.NPC_LEDGER_HOLDER_NONE;
        this.takeBlocks = 0f;
        points.clear();
        doors.clear();
        doorBlocks.clear();
    }

    public void lay(NpcJourneyStage npcJourneyStage) {

        this.npcJourneyStage = npcJourneyStage;
        this.leftBlocks = Float.POSITIVE_INFINITY;
        this.squeezing = false;
    }

    public void squeeze() {

        this.leftBlocks = Float.POSITIVE_INFINITY;
        this.squeezing = true;
    }

    public boolean comeNearer(float blocks) {

        boolean nearer = blocks <= leftBlocks - EntitySetting.NPC_JOURNEY_STRETCH_MIN_BLOCKS;

        this.leftBlocks = blocks;

        return nearer;
    }

    public void addPoint(Vector3 point) {
        addPoint(point.x, point.y, point.z);
    }

    public void addPoint(float x, float y, float z) {

        int last = points.size() - EntitySetting.NPC_JOURNEY_POINT_STRIDE;
        float blocks = 0f;

        if (last >= 0) {

            float stepX = x - points.getFloat(last + EngineSetting.AXIS_X);
            float stepY = y - points.getFloat(last + EngineSetting.AXIS_Y);
            float stepZ = z - points.getFloat(last + EngineSetting.AXIS_Z);

            blocks = points.getFloat(last + EntitySetting.NPC_JOURNEY_POINT_BLOCKS)
                    + (float) Math.sqrt(stepX * stepX + stepY * stepY + stepZ * stepZ);
        }

        points.add(x);
        points.add(y);
        points.add(z);
        points.add(blocks);
    }

    public void addDoor(WorldItemInstance worldItemInstance) {

        doors.add(worldItemInstance);
        doorBlocks.add(getBlocks());
    }

    public void passDoor() {
        door++;
    }

    public void putDown(int entry) {

        this.putEntry = entry;
        this.putBlocks = getBlocks();
    }

    public void takeUp(int entry, float blocks) {

        this.takeEntry = entry;
        this.takeBlocks = blocks;
    }

    public void walk(float walked) {

        this.walked = walked;

        while (segment + EntitySetting.NPC_JOURNEY_POINT_STRIDE < points.size() - EntitySetting.NPC_JOURNEY_POINT_STRIDE
                && points.getFloat(segment + EntitySetting.NPC_JOURNEY_POINT_STRIDE
                        + EntitySetting.NPC_JOURNEY_POINT_BLOCKS) < walked)
            segment += EntitySetting.NPC_JOURNEY_POINT_STRIDE;
    }

    public Vector3 resolveLast(Vector3 out) {

        int last = points.size() - EntitySetting.NPC_JOURNEY_POINT_STRIDE;

        return out.set(points.getFloat(last + EngineSetting.AXIS_X), points.getFloat(last + EngineSetting.AXIS_Y),
                points.getFloat(last + EngineSetting.AXIS_Z));
    }

    public Vector3 resolvePlace(Vector3 out) {

        int next = segment + EntitySetting.NPC_JOURNEY_POINT_STRIDE;

        if (next >= points.size())
            return resolveLast(out);

        float from = points.getFloat(segment + EntitySetting.NPC_JOURNEY_POINT_BLOCKS);
        float span = points.getFloat(next + EntitySetting.NPC_JOURNEY_POINT_BLOCKS) - from;
        float share = span <= 0f ? 1f : Math.clamp((walked - from) / span, 0f, 1f);
        float x = points.getFloat(segment + EngineSetting.AXIS_X);
        float y = points.getFloat(segment + EngineSetting.AXIS_Y);
        float z = points.getFloat(segment + EngineSetting.AXIS_Z);
        float rise = points.getFloat(next + EngineSetting.AXIS_Y) - y;
        float risen = Math.clamp(
                (rise > 0f ? share : share - EntitySetting.NPC_JOURNEY_RISE_SPAN) / EntitySetting.NPC_JOURNEY_RISE_SPAN,
                0f, 1f);

        return out.set(
                x + (points.getFloat(next + EngineSetting.AXIS_X) - x) * share,
                y + rise * risen,
                z + (points.getFloat(next + EngineSetting.AXIS_Z) - z) * share);
    }

    // State \\

    public void setFacing(float facing) {
        this.facing = facing;
    }

    public void setReached(boolean reached) {
        this.reached = reached;
    }

    public void setPlaced(boolean placed) {
        this.placed = placed;
    }

    public void setFollowed(boolean followed) {
        this.followed = followed;
    }

    public void setStrayed(boolean strayed) {
        this.strayed = strayed;
    }

    public void setStale() {
        this.stale = true;
    }

    public void freshen() {
        this.stale = false;
    }

    public void setWary() {
        this.wary = true;
    }

    // Accessible \\

    public boolean isClocked() {
        return clocked;
    }

    public double getLeadSeconds() {
        return leadSeconds;
    }

    public int getVisited(ActivityPlace activityPlace) {
        return visitedPlaces[activityPlace.ordinal()];
    }

    public NpcStationStruct getStation() {
        return npcStationStruct;
    }

    public NpcStationStruct getPreviousStation() {
        return previousNpcStationStruct;
    }

    public long getLeadEndWindow() {
        return leadEndWindow;
    }

    public float getLeadSpanSeconds() {
        return leadSpanSeconds;
    }

    public boolean spans(long window) {
        return !stale && window >= startWindow && window < endWindow;
    }

    public long getStartWindow() {
        return startWindow;
    }

    public long getEndWindow() {
        return endWindow;
    }

    public boolean isLeading() {
        return leading;
    }

    public boolean isDue(double seconds) {
        return seconds >= retrySeconds;
    }

    public NpcJourneyStage getStage() {
        return npcJourneyStage;
    }

    public boolean isSqueezing() {
        return squeezing;
    }

    public boolean isLaid() {
        return npcJourneyStage == NpcJourneyStage.LAID;
    }

    public double getDepartSeconds() {
        return departSeconds;
    }

    public double getArriveSeconds() {
        return arriveSeconds;
    }

    public long getFrameChunkCoordinate() {
        return frameChunkCoordinate;
    }

    public Vector3 getGoal() {
        return goal;
    }

    public float getBlocks() {
        return points.isEmpty() ? 0f : points.getFloat(points.size() - EntitySetting.NPC_JOURNEY_POINT_STRIDE
                + EntitySetting.NPC_JOURNEY_POINT_BLOCKS);
    }

    public float getWalked() {
        return walked;
    }

    public boolean hasDoor() {
        return door < doors.size();
    }

    public WorldItemInstance getDoor() {
        return doors.get(door);
    }

    public float getDoorBlocks() {
        return doorBlocks.getFloat(door);
    }

    public int getWantedEntry() {

        if (putEntry != EntitySetting.NPC_LEDGER_HOLDER_NONE && walked < putBlocks)
            return putEntry;

        return walked >= takeBlocks ? takeEntry : EntitySetting.NPC_LEDGER_HOLDER_NONE;
    }

    public float getFacing() {
        return facing;
    }

    public boolean isReached() {
        return reached;
    }

    public boolean isArrived() {
        return isLaid() && !points.isEmpty() && walked >= getBlocks();
    }

    public boolean isSettled() {
        return placed && followed && !strayed && isArrived();
    }

    public boolean isPlaced() {
        return placed;
    }

    public boolean isFollowed() {
        return followed;
    }

    public boolean isStrayed() {
        return strayed;
    }

    public boolean isStale() {
        return stale;
    }

    public boolean isWary() {
        return wary;
    }
}
