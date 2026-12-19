package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.activity.ActivityUse;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcHouseholdStruct;
import application.bootstrap.entitypipeline.npc.NpcLedgerStruct;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.npc.NpcTenureStruct;
import application.bootstrap.entitypipeline.possession.PossessionHandle;
import application.bootstrap.entitypipeline.possessionmanager.PossessionManager;
import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemPlacementStruct;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemSpaceSystem;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;

class NpcPossessionBranch extends BranchPackage {

    /*
     * What every home's household keeps, for NpcManager: a ledger of needs
     * and the things that met them, derived from the home's tenures, the
     * world's seed and the calendar and never saved, so a home holds the same
     * things on every visit and a home left for years is found as its
     * household would have left it. Its NPC names the possessions its
     * households keep. The ledger of a tenure is walked over the days of only
     * the tenures whose people may still live there, from the first of them,
     * things kept then got a drawn share of their years before, so it costs
     * the same whatever the day. Walking those days, each possession is needed by
     * as many of it as the members it serves call for, one serving so many;
     * each time one more is needed than is kept, the household gets it a
     * drawn while later, or by a draw stays short of it until the household
     * changes, keeps it for as long as it lasts and needs it again once it is
     * worn out, and loses everything when the home passes to a newcomer or
     * stands empty, a newcomer starting afresh. The only thing kept is what a player did: a
     * thing taken stays gone until its household has another a drawn while
     * later, and the taking is forgotten once it has. While a home is in the
     * world every thing kept stands as real furniture, drawn in the home's
     * architecture, in the construct's own places for it first and on free
     * floor cells after, in the order they came, so they stand alike every
     * visit; what comes or goes while the home is watched waits until no
     * player is near. Each thing serves its members in family order, as many
     * as one serves, and an activity that asks for a thing by a tag finds
     * here the one serving the being or one serving no one in particular,
     * where to rest on it or stand by it, or takes it up into the resident's
     * hand and sets it back where it stood once done.
     */

    // Internal
    private NpcTableStruct residents;
    private ClockManager clockManager;
    private SaveManager saveManager;
    private PossessionManager possessionManager;
    private FurnishingManager furnishingManager;
    private ItemManager itemManager;
    private ItemRotationBufferSystem itemRotationBufferSystem;
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private WorldItemSpaceSystem worldItemSpaceSystem;
    private WorldStreamManager worldStreamManager;
    private NpcManager npcManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcPlaceBranch npcPlaceBranch;
    private NpcHouseholdBranch npcHouseholdBranch;
    private NpcPerceptionBranch npcPerceptionBranch;

    // Ledgers — every home's walked so far, by place, and the place each standing thing belongs to
    private Int2ObjectOpenHashMap<NpcLedgerStruct> place2Ledger;
    private Int2ObjectOpenHashMap<WorldSpawnStruct> place2Spawn;
    private Reference2IntOpenHashMap<WorldItemInstance> item2Place;

    // Scratch — main thread only
    private NpcHouseholdStruct family;
    private DoubleArrayList events;
    private DoubleArrayList clears;
    private IntArrayList needs;
    private WorldItemPlacementStruct placement;

    // Base \\

    @Override
    protected void create() {

        // Ledgers
        this.place2Ledger = new Int2ObjectOpenHashMap<>();
        this.place2Spawn = new Int2ObjectOpenHashMap<>();
        this.item2Place = new Reference2IntOpenHashMap<>();
        this.item2Place.defaultReturnValue(NpcPlaceTableStruct.NONE);

        // Scratch
        this.family = new NpcHouseholdStruct();
        this.events = new DoubleArrayList();
        this.clears = new DoubleArrayList();
        this.needs = new IntArrayList();
        this.placement = new WorldItemPlacementStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.residents = get(NpcManager.class).getResidents();
        this.clockManager = get(ClockManager.class);
        this.saveManager = get(SaveManager.class);
        this.possessionManager = get(PossessionManager.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.itemManager = get(ItemManager.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.worldItemSpaceSystem = get(WorldItemSpaceSystem.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.npcManager = get(NpcManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.npcPlaceBranch = get(NpcPlaceBranch.class);
        this.npcHouseholdBranch = get(NpcHouseholdBranch.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
    }

    // Ledger \\

    // Every ledger walked let go with the tenures it was walked from, everything standing for them taken down first
    void forget() {

        for (Int2ObjectMap.Entry<NpcLedgerStruct> entry : place2Ledger.int2ObjectEntrySet())
            clearStanding(entry.getValue());

        place2Ledger.clear();
        place2Spawn.clear();
        item2Place.clear();
    }

    // A home's ledger for the tenure a day falls in, walked again once the home has passed into another
    private NpcLedgerStruct resolveLedger(int place, double day) {

        int tenure = npcHouseholdBranch.resolveTenureIndex(place, day);
        NpcLedgerStruct ledger = place2Ledger.get(place);

        if (ledger == null) {
            ledger = new NpcLedgerStruct();
            place2Ledger.put(place, ledger);
            walk(place, tenure, ledger);
        }

        else if (ledger.getTenure() != tenure) {
            clearStanding(ledger);
            walk(place, tenure, ledger);
        }

        return ledger;
    }

    // Walk \\

    // Every thing the household keeps through the tenure, walked over the days of every tenure whose people may still
    // live there, each possession's units walked one by one over the days the family changes on
    private void walk(int place, int tenure, NpcLedgerStruct ledger) {

        ledger.begin(tenure);

        short[] possessionIDs = resolveNpc(place).getPossessionIDs();

        if (possessionIDs.length == 0)
            return;

        int lookback = npcHouseholdBranch.resolveLookback(place);
        double start = npcHouseholdBranch.resolveTenure(place, tenure - lookback).getStart();
        double horizon = npcHouseholdBranch.resolveTenure(place, tenure).getEnd();

        collectEvents(place, tenure, lookback, possessionIDs, start, horizon);
        collectClears(place, tenure, lookback, start);
        collectNeeds(place, possessionIDs);

        long homeIdentity = npcPlaceBranch.getPlaces().getIdentity(place);
        int kinds = possessionIDs.length;

        for (int kind = 0; kind < kinds; kind++) {

            PossessionHandle possession = possessionManager.getPossessionHandleFromPossessionID(possessionIDs[kind]);
            int units = 0;

            for (int event = 0; event < events.size(); event++)
                units = Math.max(units, needs.getInt(event * kinds + kind));

            for (int unit = 0; unit < units; unit++)
                walkUnit(ledger, possession, kind, kinds, unit,
                        IdentityUtility.fromPossession(homeIdentity, possession.getNameSeed(), unit), start, horizon);
        }
    }

    // One unit through the days: got a drawn while after it is first needed, or by a draw left short until the family
    // changes, kept until it wears out or the home passes to a newcomer, then needed again
    private void walkUnit(
            NpcLedgerStruct ledger,
            PossessionHandle possession,
            int kind,
            int kinds,
            int unit,
            long identity,
            double start,
            double horizon) {

        int daysPerYear = clockManager.getDaysPerYear();
        double day = start;

        for (int serial = 0; serial < EngineSetting.NPC_POSSESSION_SERIAL_MAX; serial++) {

            double arising = findArising(kind, kinds, unit, day);

            if (arising >= horizon)
                return;

            if (npcLifeBranch.drawAt(identity, EngineSetting.NPC_POSSESSION_CHANCE_SALT, serial)
                    >= possession.getChance()) {
                day = findChange(arising);
                continue;
            }

            double clear = findClear(arising);
            double come = arising <= start
                    ? resolveFoundDay(possession, identity, serial, start, daysPerYear)
                    : arising + drawDelay(possession, identity, EngineSetting.NPC_POSSESSION_DELAY_SALT, serial);

            if (come >= clear) {
                day = clear;
                continue;
            }

            double gone = Math.min(clear, resolveWornDay(possession, identity, serial, come, daysPerYear));

            ledger.add(possession.getPossessionID(), unit, serial, identity, come, gone);

            if (gone == Double.POSITIVE_INFINITY)
                return;

            day = gone;
        }
    }

    // The day a thing kept as the walk starts was got, a drawn share of its years before, so things kept from the
    // start wear out apart
    private double resolveFoundDay(
            PossessionHandle possession,
            long identity,
            int serial,
            double start,
            int daysPerYear) {

        if (possession.lastsForGood())
            return start;

        return start - npcLifeBranch.drawAt(identity, EngineSetting.NPC_POSSESSION_AGE_SALT, serial)
                * possession.getLastsYears() * daysPerYear;
    }

    // The day a thing got on a day wears out, its years strayed either way by a draw, never for one that lasts
    private double resolveWornDay(
            PossessionHandle possession,
            long identity,
            int serial,
            double come,
            int daysPerYear) {

        if (possession.lastsForGood())
            return Double.POSITIVE_INFINITY;

        float stray = npcLifeBranch.drawAt(identity, EngineSetting.NPC_POSSESSION_LASTS_SALT, serial) * 2f - 1f;

        return come + possession.getLastsYears() * (1f + stray * EngineSetting.NPC_POSSESSION_LASTS_SPREAD)
                * daysPerYear;
    }

    // How many days after the need a thing comes, drawn between the possession's least and most
    private float drawDelay(PossessionHandle possession, long identity, long salt, long window) {
        return possession.getDelayMinDays() + npcLifeBranch.drawAt(identity, salt, window)
                * (possession.getDelayMaxDays() - possession.getDelayMinDays());
    }

    // Days \\

    // Every day the family's needs may change on, from the walk's start to the horizon, in order and each once:
    // every member's coming, going and death, the ages each possession serves from and to, and every day a tenure
    // starts
    private void collectEvents(
            int place,
            int tenure,
            int lookback,
            short[] possessionIDs,
            double start,
            double horizon) {

        int daysPerYear = clockManager.getDaysPerYear();

        events.clear();
        events.add(start);

        for (int index = tenure - lookback * 2; index <= tenure; index++) {

            NpcTenureStruct tenureStruct = npcHouseholdBranch.resolveTenure(place, index);

            addEvent(tenureStruct.getStart(), start, horizon);

            if (tenureStruct.isVacant())
                continue;

            addMember(tenureStruct.getKeeperBirthDay(), tenureStruct.getStart(), Double.POSITIVE_INFINITY,
                    tenureStruct.getKeeperDeathDay(), possessionIDs, daysPerYear, start, horizon);

            if (tenureStruct.isWed())
                addMember(tenureStruct.getMateBirthDay(), tenureStruct.getUnionDay(), Double.POSITIVE_INFINITY,
                        tenureStruct.getMateDeathDay(), possessionIDs, daysPerYear, start, horizon);

            for (int i = 0; i < tenureStruct.getChildCount(); i++)
                addMember(tenureStruct.getChildBirthDay(i), tenureStruct.getChildBirthDay(i),
                        tenureStruct.getChildLeaveDay(i), tenureStruct.getChildDeathDay(i), possessionIDs,
                        daysPerYear, start, horizon);
        }

        events.sort(null);

        int kept = 1;

        for (int i = 1; i < events.size(); i++)
            if (events.getDouble(i) != events.getDouble(kept - 1))
                events.set(kept++, events.getDouble(i));

        events.size(kept);
    }

    // One member's days: its coming, going and death, and the days it reaches each age a possession serves from and to
    private void addMember(
            double birthDay,
            double arriveDay,
            double leaveDay,
            double deathDay,
            short[] possessionIDs,
            int daysPerYear,
            double start,
            double horizon) {

        addEvent(arriveDay, start, horizon);
        addEvent(leaveDay, start, horizon);
        addEvent(deathDay, start, horizon);

        for (int j = 0; j < possessionIDs.length; j++) {

            PossessionHandle possession = possessionManager.getPossessionHandleFromPossessionID(possessionIDs[j]);

            addEvent(birthDay + possession.getAgeMinYears() * daysPerYear, start, horizon);
            addEvent(birthDay + possession.getAgeMaxYears() * daysPerYear, start, horizon);
        }
    }

    private void addEvent(double day, double start, double horizon) {
        if (day > start && day < horizon)
            events.add(day);
    }

    // Every day the home passed to a newcomer or came to stand empty within the walk, everything its household kept
    // gone with it, in order
    private void collectClears(int place, int tenure, int lookback, double start) {

        clears.clear();

        for (int index = tenure - lookback + 1; index <= tenure; index++) {

            NpcTenureStruct tenureStruct = npcHouseholdBranch.resolveTenure(place, index);

            if (!tenureStruct.isHeirHeld() && tenureStruct.getStart() > start)
                clears.add(tenureStruct.getStart());
        }
    }

    // How many of each possession the family needs from each day on, a row of kinds to each day
    private void collectNeeds(int place, short[] possessionIDs) {

        int daysPerYear = clockManager.getDaysPerYear();

        needs.clear();

        for (int event = 0; event < events.size(); event++) {

            double day = events.getDouble(event);

            npcHouseholdBranch.gatherFamily(place, day, family);

            for (int kind = 0; kind < possessionIDs.length; kind++) {

                PossessionHandle possession = possessionManager.getPossessionHandleFromPossessionID(
                        possessionIDs[kind]);
                int served = 0;

                for (int i = 0; i < family.getCount(); i++) {

                    NpcLineageStruct member = family.get(i);

                    if (serves(possession, member, day, daysPerYear))
                        served++;
                }

                needs.add((served + possession.getServes() - 1) / possession.getServes());
            }
        }
    }

    // The first day from a day on that the family needs more of a possession than a unit's place, POSITIVE_INFINITY
    // when it never does within the days walked
    private double findArising(int kind, int kinds, int unit, double day) {

        int event = findEvent(day);

        if (needs.getInt(event * kinds + kind) > unit)
            return day;

        for (int next = event + 1; next < events.size(); next++)
            if (needs.getInt(next * kinds + kind) > unit)
                return events.getDouble(next);

        return Double.POSITIVE_INFINITY;
    }

    // The first day after a day that the family changes on, POSITIVE_INFINITY when none comes within the days walked
    private double findChange(double day) {

        int next = findEvent(day) + 1;

        return next < events.size() ? events.getDouble(next) : Double.POSITIVE_INFINITY;
    }

    // The first day after a day that the home passes to a newcomer or stands empty, POSITIVE_INFINITY when none does
    private double findClear(double day) {

        for (int i = 0; i < clears.size(); i++)
            if (clears.getDouble(i) > day)
                return clears.getDouble(i);

        return Double.POSITIVE_INFINITY;
    }

    // The last day the family changed on at or before a day
    private int findEvent(double day) {

        int event = 0;

        while (event + 1 < events.size() && events.getDouble(event + 1) <= day)
            event++;

        return event;
    }

    // Stand \\

    // A home's things as they stand today: each thing kept standing where it stood, or where it comes to stand once no
    // player is near enough to see it come, each thing gone taken down unseen alike, and every member served by what
    // stands — all at once the first time since the home came into the world, so it is found furnished
    void stand(int place, ChunkInstance chunk, WorldSpawnStruct spawn) {

        if (npcPlaceBranch.getPlaces().getKind(place) != NpcPlaceKind.HOME)
            return;

        WorldHandle worldHandle = chunk.getWorldHandle();
        long frameChunk = chunk.getCoordinate();

        if (!isHomeLoaded(worldHandle, frameChunk, spawn))
            return;

        double day = clockManager.getCalendarDay();
        NpcLedgerStruct ledger = resolveLedger(place, day);
        boolean unseen = !ledger.isStood() || !npcPerceptionBranch.isWatchedAt(
                worldHandle, frameChunk, spawn.getBlockX(), spawn.getBlockY() + EngineSetting.NPC_SEEN_EYE_BLOCKS,
                spawn.getBlockZ());

        place2Spawn.put(place, spawn);

        for (int entry = 0; entry < ledger.getCount(); entry++) {

            WorldItemInstance item = ledger.getItem(entry);
            boolean lost = item != null && !worldItemPlacementSystem.isPlaced(item);
            boolean kept = isKept(worldHandle, ledger, entry, day);

            if (lost) {
                item2Place.removeInt(item);
                ledger.setItem(entry, null);
            }

            if (kept && ledger.getItem(entry) == null && ledger.getHolder(entry) == NpcLedgerStruct.NONE
                    && (unseen || lost))
                standEntry(place, ledger, entry, worldHandle, frameChunk, spawn);

            if (!kept && ledger.getItem(entry) != null && unseen)
                takeDown(ledger, entry);
        }

        ledger.setStood(true);
        seat(place, ledger, day);
    }

    // True once a home's things have stood since it came into the world, or when it is no home keeping any
    boolean isStood(int place) {

        if (npcPlaceBranch.getPlaces().getKind(place) != NpcPlaceKind.HOME)
            return true;

        NpcLedgerStruct ledger = place2Ledger.get(place);

        return ledger != null && ledger.isStood();
    }

    // A home gone from the world: everything standing for it taken down, to be stood afresh when it comes again
    void leave(int place) {

        NpcLedgerStruct ledger = place2Ledger.get(place);

        if (ledger != null)
            clearStanding(ledger);

        place2Spawn.remove(place);
    }

    // True when every chunk the home's things may stand in has its items in the world, so where each fits is known
    private boolean isHomeLoaded(WorldHandle worldHandle, long frameChunk, WorldSpawnStruct spawn) {

        ConstructHandle home = spawn.getHome();
        int turns = spawn.getQuarterTurns();

        return worldItemSpaceSystem.isRegionLoaded(
                worldHandle,
                frameChunk,
                spawn.getOriginX() + ConstructPlacementUtility.resolveTurnedMinX(home, turns),
                spawn.getAnchorY(),
                spawn.getOriginZ() + ConstructPlacementUtility.resolveTurnedMinZ(home, turns),
                spawn.getOriginX() + ConstructPlacementUtility.resolveTurnedMaxX(home, turns) + 1,
                spawn.getAnchorY() + 1,
                spawn.getOriginZ() + ConstructPlacementUtility.resolveTurnedMaxZ(home, turns) + 1);
    }

    // One thing stood as furniture: in the first of the construct's own places for it that fits, counting round from
    // a drawn one, else on the first free floor cell, counting round from a drawn one at a drawn turn — or nowhere
    // when the home has no room left for it
    private void standEntry(
            int place,
            NpcLedgerStruct ledger,
            int entry,
            WorldHandle worldHandle,
            long frameChunk,
            WorldSpawnStruct spawn) {

        PossessionHandle possession = possessionManager.getPossessionHandleFromPossessionID(
                ledger.getPossessionID(entry));
        long identity = ledger.getIdentity(entry);
        int serial = ledger.getSerial(entry);
        ItemDefinitionHandle item = drawItem(spawn.getArchitecture(), possession.getFurnishingID(), identity, serial);

        if (!findSlot(possession, identity, serial, item, worldHandle, frameChunk, spawn)
                && !findFloor(identity, serial, item, worldHandle, frameChunk, spawn))
            return;

        WorldItemInstance standing = worldItemPlacementSystem.placeFurniture(
                placement, item, possession.getLootTableID());

        ledger.setItem(entry, standing);
        item2Place.put(standing, place);
    }

    // The architecture's own piece where it fills the table, else one drawn from the table by the thing's identity
    private ItemDefinitionHandle drawItem(
            ArchitectureHandle architectureHandle,
            short furnishingID,
            long identity,
            int serial) {

        ItemDefinitionHandle item = architectureHandle != null
                ? architectureHandle.getFurnitureItem(furnishingID)
                : null;

        return item != null
                ? item
                : furnishingManager.drawItem(
                        furnishingID, npcLifeBranch.drawAt(identity, EngineSetting.NPC_POSSESSION_ITEM_SALT, serial));
    }

    // True, the spot written to the placement, when one of the construct's own places for the thing's table takes it
    private boolean findSlot(
            PossessionHandle possession,
            long identity,
            int serial,
            ItemDefinitionHandle item,
            WorldHandle worldHandle,
            long frameChunk,
            WorldSpawnStruct spawn) {

        ObjectArrayList<FurnishingSlotStruct> slots = spawn.getHome().getFurnishings();
        int count = 0;

        for (int i = 0; i < slots.size(); i++)
            if (slots.get(i).getFurnishingID() == possession.getFurnishingID())
                count++;

        if (count == 0)
            return false;

        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        int turns = spawn.getQuarterTurns();
        int first = Math.min(count - 1, (int) (npcLifeBranch.drawAt(
                identity, EngineSetting.NPC_POSSESSION_SLOT_SALT, serial) * count));

        for (int tried = 0; tried < count; tried++) {

            FurnishingSlotStruct slot = findTableSlot(slots, possession.getFurnishingID(), (first + tried) % count);

            if (worldItemSpaceSystem.fitsAt(
                    worldHandle,
                    frameChunk,
                    item,
                    itemRotationBufferSystem.turnOrientation(slot.getOrientation(), turns),
                    spawn.getOriginX() * resolution
                            + ConstructPlacementUtility.rotateX(slot.getCornerX(), slot.getCornerZ(), turns),
                    spawn.getAnchorY() * resolution + slot.getCornerY(),
                    spawn.getOriginZ() * resolution
                            + ConstructPlacementUtility.rotateZ(slot.getCornerX(), slot.getCornerZ(), turns),
                    placement))
                return true;
        }

        return false;
    }

    // The construct's place for a table that is the nth of those for it
    private static FurnishingSlotStruct findTableSlot(
            ObjectArrayList<FurnishingSlotStruct> slots,
            short furnishingID,
            int nth) {

        for (int i = 0; i < slots.size(); i++)
            if (slots.get(i).getFurnishingID() == furnishingID && nth-- == 0)
                return slots.get(i);

        return null;
    }

    // True, the spot written to the placement, when a floor cell of the home takes the thing at its drawn turn
    private boolean findFloor(
            long identity,
            int serial,
            ItemDefinitionHandle item,
            WorldHandle worldHandle,
            long frameChunk,
            WorldSpawnStruct spawn) {

        ConstructHandle home = spawn.getHome();
        int count = home.getFloorCellCount();

        if (count == 0)
            return false;

        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        int turns = spawn.getQuarterTurns();
        int first = Math.min(count - 1, (int) (npcLifeBranch.drawAt(
                identity, EngineSetting.NPC_POSSESSION_FLOOR_SALT, serial) * count));
        int spins = WorldSetting.CONSTRUCT_ORIENTATION_SPIN_COUNT;
        int spin = Math.min(spins - 1, (int) (npcLifeBranch.drawAt(
                identity, EngineSetting.NPC_POSSESSION_SPIN_SALT, serial) * spins));
        int orientation = WorldSetting.DEFAULT_BLOCK_ORIENTATION + spin;

        for (int tried = 0; tried < Math.min(count, EngineSetting.NPC_POSSESSION_FLOOR_TRIES); tried++) {

            int cell = (first + tried) % count;
            int cellX = home.getFloorCellX(cell);
            int cellZ = home.getFloorCellZ(cell);

            if (worldItemSpaceSystem.fitsAt(
                    worldHandle,
                    frameChunk,
                    item,
                    orientation,
                    (spawn.getOriginX() + ConstructPlacementUtility.rotateX(cellX, cellZ, turns)) * resolution,
                    (spawn.getAnchorY() + home.getFloorCellY(cell)) * resolution,
                    (spawn.getOriginZ() + ConstructPlacementUtility.rotateZ(cellX, cellZ, turns)) * resolution,
                    placement))
                return true;
        }

        return false;
    }

    // One thing standing taken down, as it wears out, goes with its household or is taken up in a hand
    private void takeDown(NpcLedgerStruct ledger, int entry) {

        WorldItemInstance item = ledger.getItem(entry);

        ledger.setItem(entry, null);
        item2Place.removeInt(item);

        if (!worldItemPlacementSystem.isPlaced(item))
            return;

        worldItemPlacementSystem.removeItem(worldStreamManager.getChunkInstance(item.getChunkCoordinate()), item);
    }

    // Everything standing for a home taken down and everything in a hand set back, its home to be stood afresh
    private void clearStanding(NpcLedgerStruct ledger) {

        for (int entry = 0; entry < ledger.getCount(); entry++) {

            int holder = ledger.getHolder(entry);

            if (holder != NpcLedgerStruct.NONE)
                release(holder, ledger, entry);

            if (ledger.getItem(entry) != null)
                takeDown(ledger, entry);
        }

        ledger.setStood(false);
    }

    // Kept \\

    // True while the household keeps a thing on a day: kept as derived, and not taken by a player before its household
    // has another — a taking forgotten once it has
    private boolean isKept(WorldHandle worldHandle, NpcLedgerStruct ledger, int entry, double day) {

        if (!ledger.isKeptOn(entry, day))
            return false;

        long identity = ledger.getIdentity(entry);
        double replacedDay = saveManager.getReplacedDay(worldHandle, identity);

        if (replacedDay == EngineSetting.WORLD_MEMORY_NEVER_TAKEN)
            return true;

        if (day >= replacedDay) {
            saveManager.forgetTaken(worldHandle, identity);
            return true;
        }

        return day < saveManager.getTakenDay(worldHandle, identity);
    }

    // Seats \\

    // Every member served in family order by the standing things of each possession its NPC names, each thing serving
    // as many as it serves, in the order they came
    private void seat(int place, NpcLedgerStruct ledger, double day) {

        short[] possessionIDs = resolveNpc(place).getPossessionIDs();
        int daysPerYear = clockManager.getDaysPerYear();

        ledger.clearSeats();
        npcHouseholdBranch.gatherFamily(place, day, family);

        for (int kind = 0; kind < possessionIDs.length; kind++) {

            PossessionHandle possession = possessionManager.getPossessionHandleFromPossessionID(possessionIDs[kind]);
            int member = 0;

            for (int entry = 0; entry < ledger.getCount() && member < family.getCount(); entry++) {

                if (ledger.getPossessionID(entry) != possessionIDs[kind] || ledger.getItem(entry) == null)
                    continue;

                while (member < family.getCount() && ledger.getSeatCount(entry) < possession.getServes()) {

                    NpcLineageStruct lineage = family.get(member++);

                    if (serves(possession, lineage, day, daysPerYear))
                        ledger.seat(entry, lineage.getIdentity());
                }
            }
        }
    }

    // Uses \\

    // The thing carrying a tag a seeker uses in a resident's home: one in the resident's own hand, else one standing
    // that serves the seeker, else one standing that serves no one in particular — NpcLedgerStruct.NONE for none
    int findUsed(int resident, long seeker, short tagID) {

        NpcLedgerStruct ledger = resolveHomeLedger(resident);

        if (ledger == null)
            return NpcLedgerStruct.NONE;

        int held = residents.getHeldEntry(resident);

        if (held != NpcLedgerStruct.NONE && carries(ledger, held, tagID))
            return held;

        int unclaimed = NpcLedgerStruct.NONE;

        for (int entry = 0; entry < ledger.getCount(); entry++) {

            if (ledger.getItem(entry) == null || !carries(ledger, entry, tagID))
                continue;

            if (ledger.isSeated(entry, seeker))
                return entry;

            if (unclaimed == NpcLedgerStruct.NONE && ledger.getSeatCount(entry) == 0)
                unclaimed = entry;
        }

        return unclaimed;
    }

    // Where a being uses a standing thing of a resident's home, in the frame of the resident's home chunk, written to
    // out — resting on it at its possession's height, or at its base to stand by it — with the way its length runs
    // written to facing; returns how far from that point the being may stand and still reach it
    float resolveUse(int resident, int entry, ActivityUse use, Vector3 out, Vector3 facing) {

        NpcLedgerStruct ledger = resolveHomeLedger(resident);
        WorldItemInstance item = ledger.getItem(entry);
        PossessionHandle possession = possessionManager.getPossessionHandleFromPossessionID(
                ledger.getPossessionID(entry));
        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        EntityInstance entity = residents.getEntityInstance(resident);
        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                entity.getWorldHandle(), residents.getHomeChunkCoordinate(resident), item.getChunkCoordinate());
        float base = item.getMinY() / resolution;
        float rest = possession.restsOnTop() ? item.getMaxY() / resolution : base + possession.getRestBlocks();
        float spanX = (item.getMaxX() - item.getMinX()) / resolution;
        float spanZ = (item.getMaxZ() - item.getMinZ()) / resolution;

        out.set(
                (item.getMinX() + item.getMaxX()) * 0.5f / resolution
                        + Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE,
                use == ActivityUse.ON ? rest : base,
                (item.getMinZ() + item.getMaxZ()) * 0.5f / resolution
                        + Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE);

        if (spanX >= spanZ)
            facing.set(1f, 0f, 0f);
        else
            facing.set(0f, 0f, 1f);

        return Math.max(spanX, spanZ) * 0.5f + EngineSetting.NPC_POSSESSION_REACH_BLOCKS;
    }

    // True when a resident holds a thing of its household's carrying a tag in its hand
    boolean isHolding(int resident, short tagID) {

        int held = residents.getHeldEntry(resident);
        NpcLedgerStruct ledger = resolveHomeLedger(resident);

        return held != NpcLedgerStruct.NONE && ledger != null && carries(ledger, held, tagID);
    }

    // The item of the thing a resident holds of its household's, none when it holds none
    ItemDefinitionHandle resolveHeldItem(int resident) {

        ItemInstance held = residents.getHeldEntry(resident) != NpcLedgerStruct.NONE
                ? residents.getEntityInstance(resident).getInventoryHandle().getMainHand()
                : null;

        return held != null ? held.getItemDefinitionHandle() : null;
    }

    // A standing thing of a resident's home taken up into its empty hand — false when its hand is full
    boolean takeUp(int resident, int entry) {

        NpcLedgerStruct ledger = resolveHomeLedger(resident);
        WorldItemInstance item = ledger.getItem(entry);
        InventoryHandle inventory = residents.getEntityInstance(resident).getInventoryHandle();

        if (item == null || residents.getHeldEntry(resident) != NpcLedgerStruct.NONE)
            return false;

        ItemInstance held = itemManager.createItem(item.getItemDefinitionHandle());

        if (!inventory.canEquip(EquipmentSlot.MAIN_HAND, held))
            return false;

        takeDown(ledger, entry);
        inventory.equip(EquipmentSlot.MAIN_HAND, held);
        ledger.setHolder(entry, resident);
        residents.setHeldEntry(resident, entry);

        return true;
    }

    // What a resident holds of its household's set back where it stood, or where it next finds room
    void putDown(int resident) {

        int entry = residents.getHeldEntry(resident);

        if (entry == NpcLedgerStruct.NONE)
            return;

        int place = npcPlaceBranch.getPlaces().find(residents.getHomeIdentity(resident));
        NpcLedgerStruct ledger = place2Ledger.get(place);

        if (ledger == null) {
            residents.setHeldEntry(resident, NpcLedgerStruct.NONE);
            residents.getEntityInstance(resident).getInventoryHandle().unequip(EquipmentSlot.MAIN_HAND);
            return;
        }

        release(resident, ledger, entry);

        WorldSpawnStruct spawn = place2Spawn.get(place);
        ChunkInstance chunk = worldStreamManager.getChunkInstance(residents.getHomeChunkCoordinate(resident));

        if (spawn != null && chunk != null
                && isKept(chunk.getWorldHandle(), ledger, entry, clockManager.getCalendarDay()))
            standEntry(place, ledger, entry, chunk.getWorldHandle(), chunk.getCoordinate(), spawn);
    }

    // A thing in a resident's hand let go of, its hand emptied
    private void release(int resident, NpcLedgerStruct ledger, int entry) {
        residents.getEntityInstance(resident).getInventoryHandle().unequip(EquipmentSlot.MAIN_HAND);
        residents.setHeldEntry(resident, NpcLedgerStruct.NONE);
        ledger.setHolder(entry, NpcLedgerStruct.NONE);
    }

    // The ledger of the home a resident lives in, none when it lives in none or its home has not stood yet
    private NpcLedgerStruct resolveHomeLedger(int resident) {

        long homeIdentity = residents.getHomeIdentity(resident);

        if (homeIdentity == EngineSetting.IDENTITY_NONE)
            return null;

        NpcLedgerStruct ledger = place2Ledger.get(npcPlaceBranch.getPlaces().find(homeIdentity));

        return ledger != null && ledger.isStood() ? ledger : null;
    }

    private boolean carries(NpcLedgerStruct ledger, int entry, short tagID) {
        return possessionManager.getPossessionHandleFromPossessionID(ledger.getPossessionID(entry)).hasTag(tagID);
    }

    // Taken \\

    // A standing thing a player took up: gone from its household from today until it has another a drawn while later,
    // which is all the world's saves keep of it — false when the item was no household's
    boolean take(WorldItemInstance item) {

        int place = item2Place.getInt(item);

        if (place == NpcPlaceTableStruct.NONE)
            return false;

        NpcLedgerStruct ledger = place2Ledger.get(place);
        item2Place.removeInt(item);

        for (int entry = 0; entry < ledger.getCount(); entry++) {

            if (ledger.getItem(entry) != item)
                continue;

            PossessionHandle possession = possessionManager.getPossessionHandleFromPossessionID(
                    ledger.getPossessionID(entry));
            long identity = ledger.getIdentity(entry);
            double day = clockManager.getCalendarDay();

            ledger.setItem(entry, null);
            saveManager.recordTaken(
                    worldStreamManager.getActiveWorldHandle(),
                    identity,
                    day,
                    day + drawDelay(possession, identity, EngineSetting.NPC_POSSESSION_TAKEN_SALT,
                            (long) Math.floor(day)));

            return true;
        }

        return false;
    }

    // Count \\

    // How many things a resident's household keeps today, standing or not
    int countKept(int resident) {

        NpcLedgerStruct ledger = resolveHomeLedger(resident);

        if (ledger == null)
            return 0;

        WorldHandle worldHandle = residents.getEntityInstance(resident).getWorldHandle();
        double day = clockManager.getCalendarDay();
        int kept = 0;

        for (int entry = 0; entry < ledger.getCount(); entry++)
            if (isKept(worldHandle, ledger, entry, day))
                kept++;

        return kept;
    }

    // How many more things a resident's household needs today than it keeps, of every possession its NPC names
    int countShort(int resident) {

        NpcLedgerStruct ledger = resolveHomeLedger(resident);

        if (ledger == null)
            return 0;

        int place = npcPlaceBranch.getPlaces().find(residents.getHomeIdentity(resident));
        short[] possessionIDs = resolveNpc(place).getPossessionIDs();
        WorldHandle worldHandle = residents.getEntityInstance(resident).getWorldHandle();
        double day = clockManager.getCalendarDay();
        int daysPerYear = clockManager.getDaysPerYear();
        int lacking = 0;

        npcHouseholdBranch.gatherFamily(place, day, family);

        for (int kind = 0; kind < possessionIDs.length; kind++) {

            PossessionHandle possession = possessionManager.getPossessionHandleFromPossessionID(possessionIDs[kind]);
            int served = 0;
            int kept = 0;

            for (int i = 0; i < family.getCount(); i++)
                if (serves(possession, family.get(i), day, daysPerYear))
                    served++;

            for (int entry = 0; entry < ledger.getCount(); entry++)
                if (ledger.getPossessionID(entry) == possessionIDs[kind] && isKept(worldHandle, ledger, entry, day))
                    kept++;

            lacking += Math.max(0, (served + possession.getServes() - 1) / possession.getServes() - kept);
        }

        return lacking;
    }

    // Utility \\

    // True when a possession serves a member as it stands on a day: its place, its age then and its traits
    private static boolean serves(PossessionHandle possession, NpcLineageStruct member, double day, int daysPerYear) {
        return possession.serves(
                member.getRole(),
                (float) ((day - member.getBirthDay()) / daysPerYear),
                member.getTraitIDs(),
                member.getTraitCount());
    }

    private NpcHandle resolveNpc(int place) {
        return npcManager.getNpcHandleFromNpcID(npcPlaceBranch.getPlaces().getNpcID(place));
    }
}
