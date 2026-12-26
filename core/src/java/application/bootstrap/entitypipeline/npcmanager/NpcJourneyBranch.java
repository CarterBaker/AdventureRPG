package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.combatpipeline.combatmanager.CombatManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.activity.ActivityUse;
import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcJourneyStage;
import application.bootstrap.entitypipeline.npc.NpcJourneyStruct;
import application.bootstrap.entitypipeline.npc.NpcMind;
import application.bootstrap.entitypipeline.npc.NpcStationStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.pathfinding.PathStruct;
import application.bootstrap.entitypipeline.pathfindingmanager.PathfindingManager;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.physicspipeline.movementmanager.MovementManager;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate3Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcJourneyBranch extends BranchPackage {

    /*
     * Walks a resident through its day for NpcManager without running it: where it is at any moment is read off its
     * clock, so one just come into the world stands exactly where it would be had it been here all along, partway down
     * the street if that is where its day has it. A day is a chain of legs. Each leg starts from where the one before
     * left it and ends at its next post, and follows the way PathfindingManager finds between the two, laid once, a
     * search a frame at most, and the same for the same ground whoever looks; when it sets out and arrives follows from
     * how long that way is. Where furniture leaves no way it squeezes past it, never through a wall. The doors on it
     * are opened by NpcDoorBranch as it comes to them. So between legs a resident does nothing at all, and on one it is
     * only carried along its way. A station it wanders at is a leg to every window, to a column drawn among those it
     * can reach there, setting out a drawn while into the window; one it stands at is a single leg; one that carries a
     * thing goes by where the thing stands, and sets back what it had from the station before on its way. A roamer's
     * legs join the points its way passes at each window. keep() is the one way a resident is moved while calm. Only
     * what a player does takes one off its way: whatever else moves it lets it go through NpcRoutineBranch.release(),
     * and once it is calm again it walks a leg of its own from wherever it was left to where its day has it now, or is
     * stood there by resync() once nobody can see it. The clock moved by hand stands everybody afresh. Ground not all
     * in the world yet, with everything that stands on it, keeps a resident out of it until it is.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private ClockManager clockManager;
    private CombatManager combatManager;
    private MovementManager movementManager;
    private PathfindingManager pathfindingManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcPerceptionBranch npcPerceptionBranch;
    private NpcPossessionBranch npcPossessionBranch;
    private NpcRoutineBranch npcRoutineBranch;
    private NpcRoamBranch npcRoamBranch;
    private NpcKeeperBranch npcKeeperBranch;
    private NpcChatBranch npcChatBranch;
    private NpcSteerBranch npcSteerBranch;
    private NpcDoorBranch npcDoorBranch;

    // Clock
    private ObjectArrayList<EntityInstance> players;
    private double secondsPerDay;
    private double windowSeconds;
    private double clockSeconds;

    // Scratch
    private PathStruct pathStruct;
    private LongArrayList columns;
    private Vector3 fromScratch;
    private Vector3 goalScratch;
    private Vector3 placeScratch;
    private Vector3 offsetScratch;
    private Vector3 originScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.pathStruct = new PathStruct();
        this.columns = new LongArrayList();
        this.fromScratch = new Vector3();
        this.goalScratch = new Vector3();
        this.placeScratch = new Vector3();
        this.offsetScratch = new Vector3();
        this.originScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.clockManager = get(ClockManager.class);
        this.combatManager = get(CombatManager.class);
        this.movementManager = get(MovementManager.class);
        this.pathfindingManager = get(PathfindingManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
        this.npcPossessionBranch = get(NpcPossessionBranch.class);
        this.npcRoutineBranch = get(NpcRoutineBranch.class);
        this.npcRoamBranch = get(NpcRoamBranch.class);
        this.npcKeeperBranch = get(NpcKeeperBranch.class);
        this.npcChatBranch = get(NpcChatBranch.class);
        this.npcSteerBranch = get(NpcSteerBranch.class);
        this.npcDoorBranch = get(NpcDoorBranch.class);
    }

    // Keep \\

    void readClock(ObjectArrayList<EntityInstance> players) {

        double seconds = clockManager.getCalendarDay() * npcLifeBranch.resolveSecondsPerDay();
        boolean turned = Math.abs(seconds - clockSeconds) > EntitySetting.NPC_JOURNEY_CLOCK_JUMP_SECONDS;

        this.players = players;
        this.secondsPerDay = npcLifeBranch.resolveSecondsPerDay();
        this.windowSeconds = npcRoutineBranch.resolveWindowSeconds();
        this.clockSeconds = seconds;

        if (!turned)
            return;

        for (int i = 0; i < npcTableStruct.getCount(); i++)
            if (npcTableStruct.getMind(npcTableStruct.get(i)) == NpcMind.CALM
                    && !npcTableStruct.isTalking(npcTableStruct.get(i)))
                hide(npcTableStruct.get(i));
    }

    void keep(int resident, float deltaTime) {

        NpcJourneyStruct npcJourneyStruct = npcTableStruct.getJourney(resident);

        if (!npcJourneyStruct.isClocked())
            npcJourneyStruct.setClock(
                    npcTableStruct.isRoaming(resident) ? 0.0 : npcRoutineBranch.resolveLeadSeconds(resident));

        double seconds = clockSeconds + npcJourneyStruct.getLeadSeconds();
        long window = (long) Math.floor(seconds / windowSeconds);

        if (npcJourneyStruct.isPlaced() && !npcJourneyStruct.isFollowed())
            resume(resident, npcJourneyStruct);

        npcJourneyStruct.setFollowed(true);

        if (!npcJourneyStruct.spans(window) && npcJourneyStruct.isDue(seconds) && pathfindingManager.canSearch())
            begin(resident, npcJourneyStruct, seconds, window);

        while (!npcJourneyStruct.isLaid() && pathfindingManager.canSearch())
            lay(resident, npcJourneyStruct, seconds);

        if (npcJourneyStruct.isPlaced() && npcJourneyStruct.isLaid())
            advance(resident, npcJourneyStruct, seconds, deltaTime);
    }

    private void resume(int resident, NpcJourneyStruct npcJourneyStruct) {

        if (npcJourneyStruct.isLaid()) {

            Vector3 offset = resolvePlaceOffset(resident, npcJourneyStruct);

            if (offset.x * offset.x + offset.z * offset.z
                    <= EntitySetting.NPC_JOURNEY_STRAY_BLOCKS * EntitySetting.NPC_JOURNEY_STRAY_BLOCKS)
                return;
        }

        npcJourneyStruct.setStrayed(true);
        npcJourneyStruct.setStale();
    }

    void regain(int resident, float deltaTime) {

        npcTableStruct.advanceWalk(resident, deltaTime);
        keep(resident, deltaTime);

        if (!npcTableStruct.getJourney(resident).isStrayed()
                || npcTableStruct.getWalkSeconds(resident) >= EntitySetting.NPC_RETURN_MAX_SECONDS)
            npcTableStruct.setMind(resident, NpcMind.CALM);
    }

    void resync(int resident) {

        NpcJourneyStruct npcJourneyStruct = npcTableStruct.getJourney(resident);

        if (!npcJourneyStruct.isPlaced()) {
            npcJourneyStruct.setStale();
            return;
        }

        boolean strayed = npcJourneyStruct.isStrayed() && !isWatchedAt(
                resident, npcJourneyStruct.getFrameChunkCoordinate(), npcJourneyStruct.getGoal());

        if ((strayed || !npcTableStruct.isRoaming(resident) && isAway(resident, npcJourneyStruct))
                && npcLifeBranch.isUnseen(resident))
            hide(resident);
    }

    void hide(int resident) {

        NpcJourneyStruct npcJourneyStruct = npcTableStruct.getJourney(resident);

        npcRoutineBranch.release(resident);
        npcJourneyStruct.setPlaced(false);
        npcJourneyStruct.setStrayed(false);
        npcJourneyStruct.beginWay(npcTableStruct.getHomeChunkCoordinate(resident));
        npcJourneyStruct.retryAt(0.0);
        combatManager.removeCombatant(npcTableStruct.getEntityInstance(resident));
    }

    private boolean isWatchedAt(int resident, long frameChunkCoordinate, Vector3 point) {
        return npcPerceptionBranch.isWatchedAt(
                npcTableStruct.getEntityInstance(resident).getWorldHandle(), frameChunkCoordinate, point.x,
                point.y + EntitySetting.NPC_SEEN_EYE_BLOCKS, point.z);
    }

    private void defer(int resident, NpcJourneyStruct npcJourneyStruct, double seconds) {

        if (npcJourneyStruct.isPlaced() && npcLifeBranch.isUnseen(resident))
            hide(resident);

        npcJourneyStruct.beginWay(npcTableStruct.getHomeChunkCoordinate(resident));

        if (npcJourneyStruct.isPlaced()) {
            npcJourneyStruct.addPoint(resolveBody(resident));
            npcJourneyStruct.setStrayed(true);
            npcJourneyStruct.setReached(false);
        }

        npcJourneyStruct.retryAt(seconds + EntitySetting.NPC_JOURNEY_RETRY_SECONDS);
    }

    private Vector3 resolveBody(int resident) {

        npcSteerBranch.resolveOffset(
                npcTableStruct.getEntityInstance(resident), npcTableStruct.getHomeChunkCoordinate(resident), 0f, 0f, 0f,
                offsetScratch);

        return fromScratch.set(-offsetScratch.x, -offsetScratch.y, -offsetScratch.z);
    }

    // Leg \\

    private void begin(int resident, NpcJourneyStruct npcJourneyStruct, double seconds, long window) {

        if (npcTableStruct.isRoaming(resident)) {
            beginRoam(resident, npcJourneyStruct, seconds, window);
            return;
        }

        boolean stale = npcJourneyStruct.isStale();

        if ((stale || !npcJourneyStruct.getStation().spans(window))
                && !enter(resident, npcJourneyStruct, window)) {
            defer(resident, npcJourneyStruct, seconds);
            return;
        }

        if (!npcJourneyStruct.isPlaced() && isAway(resident, npcJourneyStruct)) {
            npcJourneyStruct.postpone(seconds + EntitySetting.NPC_JOURNEY_RETRY_SECONDS);
            return;
        }

        NpcStationStruct npcStationStruct = npcJourneyStruct.getStation();

        if (!npcStationStruct.isSettled() && !settle(resident, npcStationStruct)) {
            defer(resident, npcJourneyStruct, seconds);
            return;
        }

        boolean leading = !npcStationStruct.isWandering() || window < npcJourneyStruct.getLeadEndWindow();
        long start = leading ? npcStationStruct.getStartWindow() : window;
        long end = leading ? npcJourneyStruct.getLeadEndWindow() : window + 1;
        boolean strayed = stale || isAstray(npcJourneyStruct, start) || !npcStationStruct.isGrounded();

        npcJourneyStruct.setGoal(npcStationStruct.isWandering()
                ? pickColumn(resident, npcStationStruct, end - 1, goalScratch)
                : npcStationStruct.getPost());
        npcJourneyStruct.span(start, end, leading);
        npcJourneyStruct.setFacing(npcLifeBranch.drawAt(
                resolveIdentity(resident), EntitySetting.NPC_JOURNEY_FACING_SALT, end)
                * EngineSetting.FULL_TURN_RADIANS);

        if (npcJourneyStruct.isPlaced() && strayed)
            walkOn(resident, npcJourneyStruct);
        else if (npcStationStruct.isGrounded() && !isAwaited(resident, npcJourneyStruct)
                && !layFormula(resident, npcJourneyStruct, seconds))
            defer(resident, npcJourneyStruct, seconds);
    }

    private void beginRoam(int resident, NpcJourneyStruct npcJourneyStruct, double seconds, long window) {

        double daysPerWindow = windowSeconds / secondsPerDay;

        if (!npcRoamBranch.resolvePost(resident, (window + 1) * daysPerWindow, goalScratch)
                || !npcRoamBranch.resolvePost(resident, window * daysPerWindow, fromScratch)) {
            defer(resident, npcJourneyStruct, seconds);
            return;
        }

        boolean strayed = npcJourneyStruct.isStale() || isAstray(npcJourneyStruct, window);

        npcJourneyStruct.setGoal(goalScratch);
        npcJourneyStruct.span(window, window + 1, false);

        if (npcJourneyStruct.isPlaced() && strayed) {
            walkOn(resident, npcJourneyStruct);
            return;
        }

        if (isAwaited(resident, npcJourneyStruct))
            return;

        npcJourneyStruct.setStrayed(false);
        npcJourneyStruct.beginWay(npcTableStruct.getHomeChunkCoordinate(resident));
        npcJourneyStruct.addPoint(fromScratch);
        npcJourneyStruct.lay(NpcJourneyStage.GOAL);
    }

    private static boolean isAstray(NpcJourneyStruct npcJourneyStruct, long start) {
        return npcJourneyStruct.isStrayed() || !npcJourneyStruct.isLaid() || start != npcJourneyStruct.getEndWindow()
                || npcJourneyStruct.getBlocks() - npcJourneyStruct.getWalked()
                        > EntitySetting.NPC_JOURNEY_STRAY_BLOCKS;
    }

    private boolean isAway(int resident, NpcJourneyStruct npcJourneyStruct) {

        long frameChunkCoordinate = npcTableStruct.getHomeChunkCoordinate(resident);
        NpcStationStruct npcStationStruct = npcJourneyStruct.getStation();
        Vector3 left = npcJourneyStruct.getPreviousStation().getAim();
        Vector3 aim = npcStationStruct.getAim();
        float reach = EntitySetting.NPC_SEEN_REACH_BLOCKS + npcStationStruct.getWanderBlocks();

        for (int i = 0; i < players.size(); i++) {

            Vector3 from = npcSteerBranch.resolveOffset(
                    players.get(i), frameChunkCoordinate, left.x, left.y, left.z, offsetScratch);
            float x = aim.x - left.x;
            float z = aim.z - left.z;
            float blocks = x * x + z * z;
            float share = blocks <= 0f ? 0f : Math.clamp(-(from.x * x + from.z * z) / blocks, 0f, 1f);
            float nearestX = from.x + x * share;
            float nearestZ = from.z + z * share;

            if (nearestX * nearestX + nearestZ * nearestZ <= reach * reach)
                return false;
        }

        return true;
    }

    private boolean isAwaited(int resident, NpcJourneyStruct npcJourneyStruct) {
        return !npcJourneyStruct.isPlaced() && npcJourneyStruct.isWary() && isWatchedAt(
                resident, npcTableStruct.getHomeChunkCoordinate(resident), npcJourneyStruct.getGoal());
    }

    // Station \\

    private boolean enter(int resident, NpcJourneyStruct npcJourneyStruct, long window) {

        NpcStationStruct npcStationStruct = npcJourneyStruct.turnStation();
        NpcStationStruct previousNpcStationStruct = npcJourneyStruct.getPreviousStation();

        if (!npcRoutineBranch.resolveStation(resident, window, npcStationStruct))
            return false;

        long start = npcStationStruct.getStartWindow();
        long end = npcStationStruct.getEndWindow();

        if ((npcJourneyStruct.isStale() || !previousNpcStationStruct.isSettled()
                || previousNpcStationStruct.getEndWindow() != start)
                && !npcRoutineBranch.resolveStation(resident, start - 1, previousNpcStationStruct))
            return false;

        npcJourneyStruct.freshen();
        npcRoutineBranch.releaseStance(resident);
        npcTableStruct.setActivityID(resident, npcStationStruct.getActivityHandle() != null
                ? npcStationStruct.getActivityHandle().getActivityID() : EngineSetting.REGISTRY_RESERVED_ID);

        if (npcStationStruct.isWandering() && previousNpcStationStruct.isWandering()
                && npcStationStruct.getOrigin().equals(previousNpcStationStruct.getOrigin())
                && npcStationStruct.getWanderBlocks() == previousNpcStationStruct.getWanderBlocks()
                && npcStationStruct.getCarriedEntry() == previousNpcStationStruct.getCarriedEntry()) {
            npcJourneyStruct.lead(start, 0f);
            return true;
        }

        float travel = (float) Math.min(
                resolveLeadSeconds(previousNpcStationStruct, npcStationStruct), (end - start) * windowSeconds);

        npcJourneyStruct.lead(
                npcStationStruct.isWandering()
                        ? Math.min(end, start + Math.max(1L, (long) Math.ceil(travel / windowSeconds))) : end,
                travel);

        return true;
    }

    private static float resolveLeadSeconds(
            NpcStationStruct previousNpcStationStruct,
            NpcStationStruct npcStationStruct) {

        int put = previousNpcStationStruct.getCarriedEntry();
        int take = npcStationStruct.getCarriedEntry();
        int wander = (previousNpcStationStruct.isWandering() ? previousNpcStationStruct.getWanderBlocks() : 0)
                + (npcStationStruct.isWandering() ? npcStationStruct.getWanderBlocks() : 0);
        Vector3 from = previousNpcStationStruct.getAim();
        float seconds = wander * EntitySetting.NPC_JOURNEY_BEND_SCALE / EntitySetting.DEFAULT_WALK_SPEED;

        if (put != take && put != EntitySetting.NPC_LEDGER_HOLDER_NONE) {
            seconds += resolveTravelSeconds(from, previousNpcStationStruct.getThing());
            from = previousNpcStationStruct.getThing();
        }

        if (put != take && take != EntitySetting.NPC_LEDGER_HOLDER_NONE) {
            seconds += resolveTravelSeconds(from, npcStationStruct.getThing());
            from = npcStationStruct.getThing();
        }

        return seconds + resolveTravelSeconds(from, npcStationStruct.getAim());
    }

    private static float resolveTravelSeconds(Vector3 from, Vector3 to) {

        float x = to.x - from.x;
        float z = to.z - from.z;

        return (float) Math.sqrt(x * x + z * z) * EntitySetting.NPC_JOURNEY_BEND_SCALE
                / EntitySetting.DEFAULT_WALK_SPEED;
    }

    private boolean settle(int resident, NpcStationStruct npcStationStruct) {

        if (!settleFetch(resident, npcStationStruct))
            return false;

        if (npcStationStruct.isWandering()) {

            if (!collect(resident, npcStationStruct.getOrigin(), npcStationStruct.getWanderBlocks(),
                    npcStationStruct.getColumns()))
                return false;

            npcStationStruct.settle(!npcStationStruct.getColumns().isEmpty());
            return true;
        }

        if (!collect(resident, npcStationStruct.getOrigin(), EntitySetting.NPC_JOURNEY_POST_REACH_BLOCKS, columns))
            return false;

        npcStationStruct.settle(!columns.isEmpty());

        if (columns.isEmpty())
            npcStationStruct.getPost().set(npcStationStruct.getAim());
        else if (npcStationStruct.isSpread())
            toPoint(columns.getLong(resolveDrawn(
                    npcLifeBranch.drawAt(resolveIdentity(resident), EntitySetting.NPC_JOURNEY_SPREAD_SALT,
                            npcStationStruct.getStartWindow()),
                    columns.size())), npcStationStruct.getPost());
        else
            pickNearest(resident, npcStationStruct.getAim(), npcStationStruct.usesThing(ActivityUse.BESIDE)
                    ? EntitySetting.NPC_JOURNEY_BESIDE_SPREAD_BLOCKS : 0f, npcStationStruct.getPost());

        return true;
    }

    private boolean settleFetch(int resident, NpcStationStruct npcStationStruct) {

        npcStationStruct.getFetch().set(npcStationStruct.getThing());

        if (npcStationStruct.getCarriedEntry() == EntitySetting.NPC_LEDGER_HOLDER_NONE)
            return true;

        originScratch.set(npcTableStruct.getHomeX(resident), npcTableStruct.getHomeY(resident),
                npcTableStruct.getHomeZ(resident));

        if (!collect(resident, originScratch, EntitySetting.NPC_JOURNEY_POST_REACH_BLOCKS, columns))
            return false;

        if (!columns.isEmpty())
            pickNearest(resident, npcStationStruct.getThing(), 0f, npcStationStruct.getFetch());

        return true;
    }

    private boolean collect(int resident, Vector3 center, int reach, LongArrayList columns) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

        return pathfindingManager.collectGround(
                entityInstance.getWorldHandle(), entityInstance.getSize().y,
                npcTableStruct.getHomeChunkCoordinate(resident), center, reach, columns);
    }

    // Column \\

    private void pickNearest(int resident, Vector3 aim, float spread, Vector3 out) {

        float nearest = Float.POSITIVE_INFINITY;

        for (int i = 0; i < columns.size(); i++)
            nearest = Math.min(nearest, resolveColumnBlocks(columns.getLong(i), aim));

        int count = 0;

        for (int i = 0; i < columns.size(); i++)
            if (resolveColumnBlocks(columns.getLong(i), aim) <= nearest + spread)
                count++;

        int chosen = resolveDrawn(
                npcLifeBranch.drawBeing(resolveIdentity(resident), EntitySetting.NPC_JOURNEY_SPREAD_SALT), count);

        for (int i = 0; i < columns.size(); i++)
            if (resolveColumnBlocks(columns.getLong(i), aim) <= nearest + spread && chosen-- == 0) {
                toPoint(columns.getLong(i), out);
                return;
            }
    }

    private static float resolveColumnBlocks(long column, Vector3 aim) {

        float x = Coordinate3Long.unpackX(column) + EntitySetting.PATH_COLUMN_CENTER - aim.x;
        float y = Coordinate3Long.unpackY(column) * GeometrySetting.SUB_BLOCK_SIZE - aim.y;
        float z = Coordinate3Long.unpackZ(column) + EntitySetting.PATH_COLUMN_CENTER - aim.z;

        return (float) Math.sqrt(x * x + y * y * EntitySetting.NPC_JOURNEY_FLOOR_WEIGHT + z * z);
    }

    private Vector3 pickColumn(int resident, NpcStationStruct npcStationStruct, long window, Vector3 out) {

        LongArrayList wandered = npcStationStruct.getColumns();

        if (wandered.isEmpty())
            return out.set(npcStationStruct.getOrigin());

        return toPoint(wandered.getLong(resolveDrawn(
                npcLifeBranch.drawAt(resolveIdentity(resident), EntitySetting.NPC_WANDER_SALT, window),
                wandered.size())), out);
    }

    private static int resolveDrawn(float roll, int count) {
        return Math.min(count - 1, (int) (roll * count));
    }

    private static Vector3 toPoint(long column, Vector3 out) {
        return out.set(
                Coordinate3Long.unpackX(column) + EntitySetting.PATH_COLUMN_CENTER,
                Coordinate3Long.unpackY(column) * GeometrySetting.SUB_BLOCK_SIZE,
                Coordinate3Long.unpackZ(column) + EntitySetting.PATH_COLUMN_CENTER);
    }

    private long resolveIdentity(int resident) {
        return npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity();
    }

    // Way \\

    private boolean layFormula(int resident, NpcJourneyStruct npcJourneyStruct, double seconds) {

        NpcStationStruct npcStationStruct = npcJourneyStruct.getStation();
        NpcStationStruct previousNpcStationStruct = npcJourneyStruct.getPreviousStation();

        npcJourneyStruct.setStrayed(false);
        npcJourneyStruct.beginWay(npcTableStruct.getHomeChunkCoordinate(resident));
        npcJourneyStruct.takeUp(npcStationStruct.getCarriedEntry(), 0f);

        if (!npcJourneyStruct.isLeading()) {
            npcJourneyStruct.addPoint(
                    pickColumn(resident, npcStationStruct, npcJourneyStruct.getStartWindow() - 1, fromScratch));
            npcJourneyStruct.lay(NpcJourneyStage.GOAL);
            return true;
        }

        if (!npcJourneyStruct.isPlaced() && seconds >= npcJourneyStruct.getStartWindow() * windowSeconds
                + npcJourneyStruct.getLeadSpanSeconds()) {
            npcJourneyStruct.addPoint(npcJourneyStruct.getGoal());
            finish(resident, npcJourneyStruct, seconds, true);
            return true;
        }

        if (!previousNpcStationStruct.isSettled() && !settle(resident, previousNpcStationStruct))
            return false;

        layFrom(resident, npcJourneyStruct, previousNpcStationStruct);

        return true;
    }

    private void layFrom(
            int resident,
            NpcJourneyStruct npcJourneyStruct,
            NpcStationStruct previousNpcStationStruct) {

        int put = previousNpcStationStruct.getCarriedEntry();
        int take = npcJourneyStruct.getStation().getCarriedEntry();

        if (previousNpcStationStruct.usesThing(ActivityUse.ON)) {
            fromScratch.set(previousNpcStationStruct.getThing()).y = previousNpcStationStruct.getLie().y;
            npcJourneyStruct.addPoint(fromScratch);
        }

        npcJourneyStruct.addPoint(previousNpcStationStruct.isWandering()
                ? pickColumn(resident, previousNpcStationStruct, previousNpcStationStruct.getEndWindow() - 1,
                        fromScratch)
                : previousNpcStationStruct.getPost());
        npcJourneyStruct.lay(put != take && put != EntitySetting.NPC_LEDGER_HOLDER_NONE ? NpcJourneyStage.PUT
                : put != take ? NpcJourneyStage.TAKE : NpcJourneyStage.GOAL);
    }

    private void walkOn(int resident, NpcJourneyStruct npcJourneyStruct) {

        int take = npcJourneyStruct.getStation().getCarriedEntry();

        npcJourneyStruct.beginWay(npcTableStruct.getHomeChunkCoordinate(resident));
        npcJourneyStruct.addPoint(resolveBody(resident));
        npcJourneyStruct.takeUp(take, 0f);
        npcJourneyStruct.setStrayed(true);
        npcJourneyStruct.setReached(false);
        npcJourneyStruct.lay(take != EntitySetting.NPC_LEDGER_HOLDER_NONE
                && npcTableStruct.getHeldEntry(resident) != take ? NpcJourneyStage.TAKE : NpcJourneyStage.GOAL);
    }

    // Lay \\

    private void lay(int resident, NpcJourneyStruct npcJourneyStruct, double seconds) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        Vector3 aim = switch (npcJourneyStruct.getStage()) {
            case PUT -> npcJourneyStruct.getPreviousStation().getFetch();
            case TAKE -> npcJourneyStruct.getStation().getFetch();
            case GOAL, LAID -> npcJourneyStruct.getGoal();
        };
        Vector3 from = npcJourneyStruct.resolveLast(originScratch);
        float x = aim.x - from.x;
        float z = aim.z - from.z;
        boolean nearer = npcJourneyStruct.comeNearer((float) Math.sqrt(x * x + z * z));

        if (nearer) {

            if (!pathfindingManager.findWay(
                    entityInstance.getWorldHandle(), entityInstance.getSize().y,
                    npcJourneyStruct.getFrameChunkCoordinate(), from, aim, npcJourneyStruct.isSqueezing(),
                    pathStruct)) {
                defer(resident, npcJourneyStruct, seconds);
                return;
            }

            layWaypoints(npcJourneyStruct);

            if (!pathStruct.isComplete())
                return;
        } else if (!npcJourneyStruct.isSqueezing()) {
            npcJourneyStruct.squeeze();
            return;
        } else if (!npcJourneyStruct.isStrayed())
            npcJourneyStruct.addPoint(aim);

        if (nearer && npcJourneyStruct.isSqueezing())
            npcJourneyStruct.addPoint(aim);

        layNext(resident, npcJourneyStruct, seconds, nearer);
    }

    private void layWaypoints(NpcJourneyStruct npcJourneyStruct) {
        while (pathStruct.hasWaypoint()) {

            npcJourneyStruct.addPoint(
                    pathStruct.getWaypointX() + EntitySetting.PATH_COLUMN_CENTER,
                    pathStruct.getWaypointLayer() * GeometrySetting.SUB_BLOCK_SIZE,
                    pathStruct.getWaypointZ() + EntitySetting.PATH_COLUMN_CENTER);

            if (pathStruct.getWaypointDoor() != null)
                npcJourneyStruct.addDoor(pathStruct.getWaypointDoor());

            pathStruct.advance();
        }
    }

    private void layNext(int resident, NpcJourneyStruct npcJourneyStruct, double seconds, boolean reached) {

        int take = npcJourneyStruct.getStation().getCarriedEntry();

        switch (npcJourneyStruct.getStage()) {
            case PUT -> {
                npcJourneyStruct.putDown(npcJourneyStruct.getPreviousStation().getCarriedEntry());
                npcJourneyStruct.lay(take != EntitySetting.NPC_LEDGER_HOLDER_NONE
                        ? NpcJourneyStage.TAKE : NpcJourneyStage.GOAL);
            }
            case TAKE -> {
                npcJourneyStruct.takeUp(take, npcJourneyStruct.getBlocks());
                npcJourneyStruct.lay(NpcJourneyStage.GOAL);
            }
            case GOAL, LAID -> finish(resident, npcJourneyStruct, seconds, reached);
        }
    }

    private void finish(int resident, NpcJourneyStruct npcJourneyStruct, double seconds, boolean reached) {

        NpcStationStruct npcStationStruct = npcJourneyStruct.getStation();
        double start = npcJourneyStruct.getStartWindow() * windowSeconds;
        double travel = npcJourneyStruct.getBlocks() / EntitySetting.DEFAULT_WALK_SPEED;

        if (reached && npcStationStruct.usesThing(ActivityUse.ON)) {
            fromScratch.set(npcStationStruct.getThing()).y = npcStationStruct.getLie().y;
            npcJourneyStruct.addPoint(fromScratch);
        }

        npcJourneyStruct.lay(NpcJourneyStage.LAID);

        if (npcJourneyStruct.isStrayed()) {
            npcJourneyStruct.schedule(seconds, seconds + travel);
            npcJourneyStruct.setReached(
                    reached && (npcTableStruct.isRoaming(resident) || npcStationStruct.isGrounded()));
            return;
        }

        if (npcTableStruct.isRoaming(resident))
            travel = windowSeconds;
        else if (npcJourneyStruct.isLeading())
            travel = Math.min(npcJourneyStruct.getLeadSpanSeconds(), travel);
        else {
            travel = Math.min(windowSeconds, travel);
            start += npcLifeBranch.drawAt(
                    resolveIdentity(resident), EntitySetting.NPC_WANDER_DEPART_SALT,
                    npcJourneyStruct.getStartWindow()) * (windowSeconds - travel);
        }

        npcJourneyStruct.schedule(start, start + travel);
        stand(resident, npcJourneyStruct, seconds);
    }

    // Walk \\

    private void stand(int resident, NpcJourneyStruct npcJourneyStruct, double seconds) {

        npcJourneyStruct.setReached(true);

        if (npcJourneyStruct.isPlaced())
            return;

        npcJourneyStruct.walk(resolveDue(npcJourneyStruct, seconds));
        npcJourneyStruct.setPlaced(true);

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        Vector3 size = entityInstance.getSize();
        Vector3 place = npcJourneyStruct.resolvePlace(placeScratch);

        entityInstance.setLocation(
                entityInstance.getWorldPositionStruct().getPosition().set(
                        place.x - size.x * EngineSetting.HALF, place.y, place.z - size.z * EngineSetting.HALF),
                npcJourneyStruct.getFrameChunkCoordinate());
        WorldPositionUtility.settleChunk(entityInstance.getWorldHandle(), entityInstance.getWorldPositionStruct());
        combatManager.addCombatant(entityInstance);
        turn(resident, npcJourneyStruct);
        movementManager.turn(entityInstance);
    }

    private static float resolveDue(NpcJourneyStruct npcJourneyStruct, double seconds) {

        double depart = npcJourneyStruct.getDepartSeconds();
        double span = npcJourneyStruct.getArriveSeconds() - depart;

        return npcJourneyStruct.getBlocks()
                * (float) (span <= 0.0 ? 1.0 : Math.clamp((seconds - depart) / span, 0.0, 1.0));
    }

    private void advance(int resident, NpcJourneyStruct npcJourneyStruct, double seconds, float deltaTime) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();
        float reach = resolvePace(npcJourneyStruct) * EntitySetting.NPC_JOURNEY_HURRY_SCALE * deltaTime;
        float walked = Math.min(resolveDue(npcJourneyStruct, seconds), npcJourneyStruct.getWalked() + reach);

        if (walked > npcJourneyStruct.getWalked())
            npcJourneyStruct.walk(walked);

        passDoors(entityInstance, npcJourneyStruct);

        if (npcTableStruct.getHeldEntry(resident) != npcJourneyStruct.getWantedEntry())
            changeHands(resident, npcJourneyStruct.getWantedEntry());

        Vector3 offset = resolvePlaceOffset(resident, npcJourneyStruct);
        float blocks = (float) Math.sqrt(offset.x * offset.x + offset.z * offset.z);

        if (blocks > EntitySetting.NPC_JOURNEY_STILL_BLOCKS) {

            npcRoutineBranch.releaseStance(resident);
            entityInputHandle.setFacingDirection(offset.x / blocks, 0f, offset.z / blocks);
            entityInputHandle.setForward(true);
            entityInputHandle.setWalk(blocks <= EntitySetting.NPC_JOURNEY_JOG_SPEED * deltaTime);

            if (blocks > reach)
                offset.multiply(reach / blocks);
        } else {

            turn(resident, npcJourneyStruct);

            if (npcJourneyStruct.isReached() && (npcJourneyStruct.isArrived() || walked <= 0f)) {
                npcJourneyStruct.setStrayed(npcJourneyStruct.isStrayed() && !npcJourneyStruct.isArrived());
                npcRoutineBranch.hold(resident);
            }
        }

        movementManager.carry(entityInstance, offset);
    }

    private void passDoors(EntityInstance entityInstance, NpcJourneyStruct npcJourneyStruct) {
        while (npcJourneyStruct.hasDoor() && npcJourneyStruct.getWalked()
                >= npcJourneyStruct.getDoorBlocks() - EntitySetting.NPC_DOOR_REACH_BLOCKS) {

            if (npcJourneyStruct.getWalked()
                    <= npcJourneyStruct.getDoorBlocks() + EntitySetting.NPC_DOOR_REACH_BLOCKS)
                npcDoorBranch.open(entityInstance, npcJourneyStruct.getDoor());

            npcJourneyStruct.passDoor();
        }
    }

    private static float resolvePace(NpcJourneyStruct npcJourneyStruct) {

        float span = (float) (npcJourneyStruct.getArriveSeconds() - npcJourneyStruct.getDepartSeconds());

        return span <= 0f ? EntitySetting.DEFAULT_WALK_SPEED
                : Math.max(EntitySetting.DEFAULT_WALK_SPEED, npcJourneyStruct.getBlocks() / span);
    }

    private Vector3 resolvePlaceOffset(int resident, NpcJourneyStruct npcJourneyStruct) {

        Vector3 place = npcJourneyStruct.resolvePlace(placeScratch);

        return npcSteerBranch.resolveOffset(
                npcTableStruct.getEntityInstance(resident), npcJourneyStruct.getFrameChunkCoordinate(),
                place.x, place.y, place.z, offsetScratch);
    }

    private void changeHands(int resident, int wanted) {
        if (npcTableStruct.getHeldEntry(resident) != EntitySetting.NPC_LEDGER_HOLDER_NONE)
            npcPossessionBranch.putDown(resident);
        else
            npcPossessionBranch.takeUp(resident, wanted);
    }

    private void turn(int resident, NpcJourneyStruct npcJourneyStruct) {

        NpcStationStruct npcStationStruct = npcJourneyStruct.getStation();
        EntityInputHandle entityInputHandle = npcTableStruct.getEntityInstance(resident).getEntityInputHandle();
        boolean arrived = npcJourneyStruct.isArrived();

        entityInputHandle.setStrafe(true);

        if (arrived && npcStationStruct.usesThing(ActivityUse.ON)) {
            entityInputHandle.setFacingDirection(npcStationStruct.getLie().x, 0f, npcStationStruct.getLie().z);
            return;
        }

        if (npcKeeperBranch.watch(resident) || npcChatBranch.attend(resident)) {
            entityInputHandle.setTwist(true);
            return;
        }

        if (!arrived)
            return;

        float facingX = (float) Math.sin(npcJourneyStruct.getFacing());
        float facingZ = (float) Math.cos(npcJourneyStruct.getFacing());

        if (npcStationStruct.usesThing(ActivityUse.BESIDE)) {

            float x = npcStationStruct.getThing().x - npcStationStruct.getPost().x;
            float z = npcStationStruct.getThing().z - npcStationStruct.getPost().z;
            float blocks = (float) Math.sqrt(x * x + z * z);

            if (blocks > EngineSetting.DIVISION_EPSILON) {
                facingX = x / blocks;
                facingZ = z / blocks;
            }
        }

        entityInputHandle.setFacingDirection(facingX, 0f, facingZ);
    }
}
