package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcHouseholdStruct;
import application.bootstrap.entitypipeline.npc.NpcLackStruct;
import application.bootstrap.entitypipeline.npc.NpcLedgerStruct;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.npc.NpcTenureStruct;
import application.bootstrap.entitypipeline.possession.PossessionHandle;
import application.bootstrap.entitypipeline.possessionmanager.PossessionManager;
import application.bootstrap.furnishingpipeline.FurnishingSetting;
import application.bootstrap.furnishingpipeline.filling.FillingLayoutStruct;
import application.bootstrap.furnishingpipeline.fillingmanager.FillingManager;
import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.savepipeline.SaveSetting;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.construct.ConstructDwellingStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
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
import engine.util.mathematics.extras.Coordinate4Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;

class NpcPossessionBranch extends BranchPackage {

    /*
     * What every home's household keeps, for NpcManager: a ledger of needs and the things that met them, derived from
     * the home's tenures, the personality seed and the calendar and never saved, so a home holds the same things on
     * every visit and a home left for years is found as its household would have left it. Its NPC names the possessions
     * its households keep. The ledger of a tenure is walked over the days of only the tenures whose people may still
     * live there, from the first of them, things kept then got a drawn share of their years before, so it costs the
     * same whatever the day. Walking those days, each possession is needed by as many of it as the members it serves
     * call for, one serving so many; each time one more is needed than is kept, the household gets it a drawn while
     * later, or by a draw stays short of it until the household changes, keeps it for as long as it lasts and needs it
     * again once it is worn out, and loses everything when the home passes to a newcomer or stands empty, a newcomer
     * starting afresh. The only thing kept is what a player did: a thing taken stays gone until its household has
     * another a drawn while later, and the taking is forgotten once it has, and a thing the household lacked that a
     * player brought it is there from that day on. findLack() names a thing the household wants and does not have.
     * While a home is in the world every thing kept stands as real furniture, drawn in the home's architecture, in the
     * construct's own places for it first and on free floor cells after, laid out in the order they came, so they
     * stand alike every visit; a thing back from somebody's hand stands where it stood, and what comes or goes waits
     * until nobody watches and no hand holds anything, when the whole home is laid out again as a visitor would find
     * it. What lies on a thing standing in a place marked with a filling is laid with it and goes with it, save what
     * a player has taken; a thing on the open floor stays empty. Each thing serves its
     * members in family order, as many as one serves, and an activity that asks for a thing by a tag finds here the one
     * serving the being or one serving no one in particular, where to rest on it or stand by it, or takes it up into
     * the resident's hand and sets it back where it stood once done. Those who rest on one thing together are laid side
     * by side across it (takeSeat()).
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private ClockManager clockManager;
    private SaveManager saveManager;
    private PossessionManager possessionManager;
    private FurnishingManager furnishingManager;
    private FillingManager fillingManager;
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

    // Ledgers
    private Int2ObjectOpenHashMap<NpcLedgerStruct> place2Ledger;
    private Int2ObjectOpenHashMap<WorldSpawnStruct> place2Spawn;
    private Reference2IntOpenHashMap<WorldItemInstance> item2Place;

    // Scratch
    private NpcHouseholdStruct npcHouseholdStruct;
    private NpcLedgerStruct suppliedNpcLedgerStruct;
    private DoubleArrayList events;
    private DoubleArrayList clears;
    private IntArrayList needs;
    private WorldItemPlacementStruct worldItemPlacementStruct;
    private FillingLayoutStruct fillingLayoutStruct;

    // Internal \\

    @Override
    protected void create() {

        // Ledgers
        this.place2Ledger = new Int2ObjectOpenHashMap<>();
        this.place2Spawn = new Int2ObjectOpenHashMap<>();
        this.item2Place = new Reference2IntOpenHashMap<>();
        this.item2Place.defaultReturnValue(EntitySetting.NPC_PLACE_TABLE_INDEX_NONE);

        // Scratch
        this.npcHouseholdStruct = new NpcHouseholdStruct();
        this.suppliedNpcLedgerStruct = new NpcLedgerStruct();
        this.events = new DoubleArrayList();
        this.clears = new DoubleArrayList();
        this.needs = new IntArrayList();
        this.worldItemPlacementStruct = new WorldItemPlacementStruct();
        this.fillingLayoutStruct = new FillingLayoutStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.clockManager = get(ClockManager.class);
        this.saveManager = get(SaveManager.class);
        this.possessionManager = get(PossessionManager.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.fillingManager = get(FillingManager.class);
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

    void forget() {

        for (Int2ObjectMap.Entry<NpcLedgerStruct> entry : place2Ledger.int2ObjectEntrySet())
            clearStanding(entry.getValue());

        place2Ledger.clear();
        place2Spawn.clear();
        item2Place.clear();
    }

    void forget(int place) {

        NpcLedgerStruct npcLedgerStruct = place2Ledger.remove(place);

        if (npcLedgerStruct != null)
            clearStanding(npcLedgerStruct);
    }

    private NpcLedgerStruct resolveLedger(int place, double day) {

        int tenure = npcHouseholdBranch.resolveTenureIndex(place, day);
        NpcLedgerStruct npcLedgerStruct = place2Ledger.get(place);

        if (npcLedgerStruct == null) {
            npcLedgerStruct = new NpcLedgerStruct();
            place2Ledger.put(place, npcLedgerStruct);
            walk(place, tenure, npcLedgerStruct);
        }
        else if (npcLedgerStruct.getTenure() != tenure) {
            clearStanding(npcLedgerStruct);
            walk(place, tenure, npcLedgerStruct);
        }

        return npcLedgerStruct;
    }

    // Walk \\

    private void walk(int place, int tenure, NpcLedgerStruct npcLedgerStruct) {

        npcLedgerStruct.begin(tenure);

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

            PossessionHandle possessionHandle =
                    possessionManager.getPossessionHandleFromPossessionID(possessionIDs[kind]);
            int units = 0;

            for (int event = 0; event < events.size(); event++)
                units = Math.max(units, needs.getInt(event * kinds + kind));

            for (int unit = 0; unit < units; unit++)
                walkUnit(npcLedgerStruct, possessionHandle, kind, kinds, unit,
                        IdentityUtility.fromPossession(homeIdentity, possessionHandle.getNameSeed(), unit), start,
                        horizon);
        }
    }

    private void walkUnit(
            NpcLedgerStruct npcLedgerStruct,
            PossessionHandle possessionHandle,
            int kind,
            int kinds,
            int unit,
            long identity,
            double start,
            double horizon) {

        int daysPerYear = clockManager.getDaysPerYear();
        double day = start;
        double given = saveManager.getGivenDay(worldStreamManager.getActiveWorldHandle(), identity);

        for (int serial = 0; serial < EntitySetting.NPC_POSSESSION_SERIAL_MAX; serial++) {

            double arising = findArising(kind, kinds, unit, day);

            if (arising >= horizon)
                return;

            boolean goesWithout = npcLifeBranch.drawAt(identity, EntitySetting.NPC_POSSESSION_CHANCE_SALT, serial)
                    >= possessionHandle.getChance();
            double clear = findClear(arising);
            double come = goesWithout
                    ? findChange(arising)
                    : arising <= start
                            ? resolveFoundDay(possessionHandle, identity, serial, start, daysPerYear)
                            : arising + drawDelay(possessionHandle, identity,
                                    EntitySetting.NPC_POSSESSION_DELAY_SALT, serial);

            if (given >= arising && given < come)
                come = given;
            else if (goesWithout) {
                day = come;
                continue;
            }

            if (come >= clear) {
                day = clear;
                continue;
            }

            double gone = Math.min(clear, resolveWornDay(possessionHandle, identity, serial, come, daysPerYear));

            npcLedgerStruct.add(possessionHandle.getPossessionID(), unit, serial, identity, come, gone);

            if (gone == Double.POSITIVE_INFINITY)
                return;

            day = gone;
        }
    }

    private double resolveFoundDay(
            PossessionHandle possessionHandle,
            long identity,
            int serial,
            double start,
            int daysPerYear) {

        if (possessionHandle.lastsForGood())
            return start;

        return start - npcLifeBranch.drawAt(identity, EntitySetting.NPC_POSSESSION_AGE_SALT, serial)
                * possessionHandle.getLastsYears() * daysPerYear;
    }

    private double resolveWornDay(
            PossessionHandle possessionHandle,
            long identity,
            int serial,
            double come,
            int daysPerYear) {

        if (possessionHandle.lastsForGood())
            return Double.POSITIVE_INFINITY;

        float stray = npcLifeBranch.drawAt(identity, EntitySetting.NPC_POSSESSION_LASTS_SALT, serial)
                * EngineSetting.SIGNED_UNIT_SPAN - 1f;

        return come + possessionHandle.getLastsYears() * (1f + stray * EntitySetting.NPC_POSSESSION_LASTS_SPREAD)
                * daysPerYear;
    }

    private float drawDelay(PossessionHandle possessionHandle, long identity, long salt, long window) {
        return possessionHandle.getDelayMinDays() + npcLifeBranch.drawAt(identity, salt, window)
                * (possessionHandle.getDelayMaxDays() - possessionHandle.getDelayMinDays());
    }

    // Days \\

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

            NpcTenureStruct npcTenureStruct = npcHouseholdBranch.resolveTenure(place, index);

            addEvent(npcTenureStruct.getStart(), start, horizon);

            if (npcTenureStruct.isVacant())
                continue;

            addMember(npcTenureStruct.getKeeperBirthDay(), npcTenureStruct.getStart(), Double.POSITIVE_INFINITY,
                    npcTenureStruct.getKeeperDeathDay(), possessionIDs, daysPerYear, start, horizon);

            if (npcTenureStruct.isWed())
                addMember(npcTenureStruct.getMateBirthDay(), npcTenureStruct.getUnionDay(), Double.POSITIVE_INFINITY,
                        npcTenureStruct.getMateDeathDay(), possessionIDs, daysPerYear, start, horizon);

            for (int i = 0; i < npcTenureStruct.getChildCount(); i++)
                addMember(npcTenureStruct.getChildBirthDay(i), npcTenureStruct.getChildBirthDay(i),
                        npcTenureStruct.getChildLeaveDay(i), npcTenureStruct.getChildDeathDay(i), possessionIDs,
                        daysPerYear, start, horizon);
        }

        events.sort(null);

        int kept = 1;

        for (int i = 1; i < events.size(); i++)
            if (events.getDouble(i) != events.getDouble(kept - 1))
                events.set(kept++, events.getDouble(i));

        events.size(kept);
    }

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

            PossessionHandle possessionHandle = possessionManager.getPossessionHandleFromPossessionID(possessionIDs[j]);

            addEvent(birthDay + possessionHandle.getAgeMinYears() * daysPerYear, start, horizon);
            addEvent(birthDay + possessionHandle.getAgeMaxYears() * daysPerYear, start, horizon);
        }
    }

    private void addEvent(double day, double start, double horizon) {
        if (day > start && day < horizon)
            events.add(day);
    }

    private void collectClears(int place, int tenure, int lookback, double start) {

        clears.clear();

        for (int index = tenure - lookback + 1; index <= tenure; index++) {

            NpcTenureStruct npcTenureStruct = npcHouseholdBranch.resolveTenure(place, index);

            if (!npcTenureStruct.isHeirHeld() && npcTenureStruct.getStart() > start)
                clears.add(npcTenureStruct.getStart());
        }
    }

    private void collectNeeds(int place, short[] possessionIDs) {

        int daysPerYear = clockManager.getDaysPerYear();

        needs.clear();

        for (int event = 0; event < events.size(); event++) {

            double day = events.getDouble(event);

            npcHouseholdBranch.gatherFamily(place, day, npcHouseholdStruct);

            for (int kind = 0; kind < possessionIDs.length; kind++) {

                PossessionHandle possessionHandle = possessionManager.getPossessionHandleFromPossessionID(
                        possessionIDs[kind]);
                int served = 0;

                for (int i = 0; i < npcHouseholdStruct.getCount(); i++) {

                    NpcLineageStruct npcLineageStruct = npcHouseholdStruct.get(i);

                    if (serves(possessionHandle, npcLineageStruct, day, daysPerYear))
                        served++;
                }

                needs.add((served + possessionHandle.getServes() - 1) / possessionHandle.getServes());
            }
        }
    }

    private double findArising(int kind, int kinds, int unit, double day) {

        int event = findEvent(day);

        if (needs.getInt(event * kinds + kind) > unit)
            return day;

        for (int next = event + 1; next < events.size(); next++)
            if (needs.getInt(next * kinds + kind) > unit)
                return events.getDouble(next);

        return Double.POSITIVE_INFINITY;
    }

    private double findChange(double day) {

        int next = findEvent(day) + 1;

        return next < events.size() ? events.getDouble(next) : Double.POSITIVE_INFINITY;
    }

    private double findClear(double day) {

        for (int i = 0; i < clears.size(); i++)
            if (clears.getDouble(i) > day)
                return clears.getDouble(i);

        return Double.POSITIVE_INFINITY;
    }

    private int findEvent(double day) {

        int event = 0;

        while (event + 1 < events.size() && events.getDouble(event + 1) <= day)
            event++;

        return event;
    }

    // Stand \\

    void stand(int place, ChunkInstance chunkInstance, WorldSpawnStruct worldSpawnStruct) {

        if (npcPlaceBranch.getPlaces().getKind(place) != NpcPlaceKind.HOME)
            return;

        WorldHandle worldHandle = chunkInstance.getWorldHandle();
        long frameChunk = chunkInstance.getCoordinate();

        if (!isHomeLoaded(worldHandle, frameChunk, worldSpawnStruct))
            return;

        double day = clockManager.getCalendarDay();
        NpcLedgerStruct npcLedgerStruct = resolveLedger(place, day);
        boolean changed = false;

        place2Spawn.put(place, worldSpawnStruct);

        for (int entry = 0; entry < npcLedgerStruct.getCount(); entry++) {

            WorldItemInstance worldItemInstance = npcLedgerStruct.getItem(entry);
            boolean kept = isKept(worldHandle, npcLedgerStruct, entry, day);

            changed |= kept != npcLedgerStruct.isLaid(entry);

            if (worldItemInstance == null || worldItemPlacementSystem.isPlaced(worldItemInstance))
                continue;

            item2Place.removeInt(worldItemInstance);
            npcLedgerStruct.setItem(entry, null);
            clearFills(npcLedgerStruct, entry);

            if (kept)
                standAgain(place, npcLedgerStruct, entry);
        }

        if (!npcLedgerStruct.isStood())
            layOut(place, npcLedgerStruct, worldHandle, frameChunk, worldSpawnStruct, day);
        else if (changed && !npcLedgerStruct.isAnyHeld() && !npcPerceptionBranch.isWatchedAt(
                worldHandle, frameChunk, worldSpawnStruct.getBlockX(), worldSpawnStruct.getBlockY()
                + EntitySetting.NPC_SEEN_EYE_BLOCKS,
                worldSpawnStruct.getBlockZ())) {
            layOut(place, npcLedgerStruct, worldHandle, frameChunk, worldSpawnStruct, day);
            unsettle(place);
        }

        npcLedgerStruct.setStood(true);
        seat(place, npcLedgerStruct, worldHandle, day);
    }

    boolean isStood(int place) {

        if (npcPlaceBranch.getPlaces().getKind(place) != NpcPlaceKind.HOME)
            return true;

        NpcLedgerStruct npcLedgerStruct = place2Ledger.get(place);

        return npcLedgerStruct != null && npcLedgerStruct.isStood();
    }

    void leave(int place) {

        NpcLedgerStruct npcLedgerStruct = place2Ledger.get(place);

        if (npcLedgerStruct != null)
            clearStanding(npcLedgerStruct);

        place2Spawn.remove(place);
    }

    boolean isHomeLoaded(WorldHandle worldHandle, long frameChunk, WorldSpawnStruct worldSpawnStruct) {

        ConstructHandle constructHandle = worldSpawnStruct.getConstruct();
        int turns = worldSpawnStruct.getQuarterTurns();

        return worldItemSpaceSystem.isRegionLoaded(
                worldHandle,
                frameChunk,
                worldSpawnStruct.getOriginX() + ConstructPlacementUtility.resolveTurnedMinX(constructHandle, turns),
                worldSpawnStruct.getAnchorY(),
                worldSpawnStruct.getOriginZ() + ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, turns),
                worldSpawnStruct.getOriginX() + ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, turns) + 1,
                worldSpawnStruct.getAnchorY() + 1,
                worldSpawnStruct.getOriginZ() + ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, turns)
                + 1);
    }

    private void layOut(
            int place,
            NpcLedgerStruct npcLedgerStruct,
            WorldHandle worldHandle,
            long frameChunk,
            WorldSpawnStruct worldSpawnStruct,
            double day) {

        for (int entry = 0; entry < npcLedgerStruct.getCount(); entry++) {

            npcLedgerStruct.setLaid(entry, isKept(worldHandle, npcLedgerStruct, entry, day));

            if (npcLedgerStruct.getItem(entry) != null)
                takeDown(npcLedgerStruct, entry);
        }

        for (int entry = 0; entry < npcLedgerStruct.getCount(); entry++)
            if (npcLedgerStruct.isLaid(entry))
                standEntry(place, npcLedgerStruct, entry, worldHandle, frameChunk, worldSpawnStruct);
    }

    private void standEntry(
            int place,
            NpcLedgerStruct npcLedgerStruct,
            int entry,
            WorldHandle worldHandle,
            long frameChunk,
            WorldSpawnStruct worldSpawnStruct) {

        PossessionHandle possessionHandle = possessionManager.getPossessionHandleFromPossessionID(
                npcLedgerStruct.getPossessionID(entry));
        long identity = npcLedgerStruct.getIdentity(entry);
        int serial = npcLedgerStruct.getSerial(entry);
        ItemDefinitionHandle itemDefinitionHandle = furnishingManager.drawItem(
                worldSpawnStruct.getArchitecture(), possessionHandle.getFurnishingID(),
                npcLifeBranch.drawAt(identity, EntitySetting.NPC_POSSESSION_ITEM_SALT, serial));

        FurnishingSlotStruct furnishingSlotStruct = findSlot(
                possessionHandle, identity, serial, itemDefinitionHandle, worldHandle, frameChunk, worldSpawnStruct);

        if (furnishingSlotStruct == null
                && !findFloor(identity, serial, itemDefinitionHandle, worldHandle, frameChunk, worldSpawnStruct))
            return;

        npcLedgerStruct.setFilling(
                entry,
                furnishingSlotStruct != null && furnishingSlotStruct.getFillingID() != FurnishingSetting.FILLING_NONE
                        ? furnishingSlotStruct.getFillingID()
                        : possessionHandle.getFillingID());
        place(place, npcLedgerStruct, entry, itemDefinitionHandle);
    }

    private void standAgain(int place, NpcLedgerStruct npcLedgerStruct, int entry) {

        WorldItemInstance worldItemInstance = npcLedgerStruct.getStood(entry);

        worldItemPlacementStruct.set(worldItemInstance.getChunkCoordinate(), worldItemInstance.getPackedPosition());
        place(place, npcLedgerStruct, entry, worldItemInstance.getItemDefinitionHandle());
    }

    private void place(
            int place,
            NpcLedgerStruct npcLedgerStruct,
            int entry,
            ItemDefinitionHandle itemDefinitionHandle) {

        WorldItemInstance worldItemInstance = worldItemPlacementSystem.placeFurniture(
                worldItemPlacementStruct, itemDefinitionHandle,
                possessionManager.getPossessionHandleFromPossessionID(npcLedgerStruct.getPossessionID(entry))
                        .getLootTableID());

        npcLedgerStruct.setItem(entry, worldItemInstance);
        item2Place.put(worldItemInstance, place);
        fill(place, npcLedgerStruct, entry, worldItemInstance);
    }

    private void fill(
            int place,
            NpcLedgerStruct npcLedgerStruct,
            int entry,
            WorldItemInstance worldItemInstance) {

        long packedPosition = worldItemInstance.getPackedPosition();
        WorldHandle worldHandle = worldStreamManager.getActiveWorldHandle();

        fillingManager.layOut(
                npcLedgerStruct.getFilling(entry),
                worldItemInstance.getItemDefinitionHandle(),
                place2Spawn.get(place).getArchitecture(),
                Coordinate4Long.unpackW(packedPosition),
                Coordinate4Long.unpackX(packedPosition),
                Coordinate4Long.unpackY(packedPosition),
                Coordinate4Long.unpackZ(packedPosition),
                BiomeFieldUtility.hashCell(npcLedgerStruct.getIdentity(entry), npcLedgerStruct.getSerial(entry), 0),
                clockManager.getCalendarDay(),
                fillingLayoutStruct);

        for (int i = 0; i < fillingLayoutStruct.getCount(); i++) {

            if (!worldItemSpaceSystem.fitsAt(
                    worldHandle,
                    worldItemInstance.getChunkCoordinate(),
                    fillingLayoutStruct.getItem(i),
                    fillingLayoutStruct.getOrientation(i),
                    fillingLayoutStruct.getCorner(i, EngineSetting.AXIS_X),
                    fillingLayoutStruct.getCorner(i, EngineSetting.AXIS_Y),
                    fillingLayoutStruct.getCorner(i, EngineSetting.AXIS_Z),
                    worldItemPlacementStruct))
                continue;

            WorldItemInstance fillingWorldItemInstance = worldItemPlacementSystem.placeFilling(
                    worldItemPlacementStruct, fillingLayoutStruct.getItem(i), fillingLayoutStruct.getRenewDay(i));

            if (fillingWorldItemInstance != null)
                npcLedgerStruct.addFill(entry, fillingWorldItemInstance);
        }
    }

    private FurnishingSlotStruct findSlot(
            PossessionHandle possessionHandle,
            long identity,
            int serial,
            ItemDefinitionHandle itemDefinitionHandle,
            WorldHandle worldHandle,
            long frameChunk,
            WorldSpawnStruct worldSpawnStruct) {

        ObjectArrayList<FurnishingSlotStruct> slots = worldSpawnStruct.getConstruct().getFurnishings();
        ConstructDwellingStruct constructDwellingStruct = worldSpawnStruct.getDwelling();
        int count = 0;

        for (int i = 0; i < slots.size(); i++)
            if (isTableSlot(slots.get(i), possessionHandle.getFurnishingID(), constructDwellingStruct))
                count++;

        if (count == 0)
            return null;

        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        int turns = worldSpawnStruct.getQuarterTurns();
        int first = Math.min(count - 1, (int) (npcLifeBranch.drawAt(
                identity, EntitySetting.NPC_POSSESSION_SLOT_SALT, serial) * count));

        for (int tried = 0; tried < count; tried++) {

            FurnishingSlotStruct furnishingSlotStruct = findTableSlot(slots, possessionHandle.getFurnishingID(),
                    constructDwellingStruct, (first + tried) % count);

            if (worldItemSpaceSystem.fitsAt(
                    worldHandle,
                    frameChunk,
                    itemDefinitionHandle,
                    itemRotationBufferSystem.turnOrientation(furnishingSlotStruct.getOrientation(), turns),
                    worldSpawnStruct.getOriginX() * resolution
                            + ConstructPlacementUtility.rotateX(furnishingSlotStruct.getCornerX(),
                            furnishingSlotStruct.getCornerZ(), turns),
                    worldSpawnStruct.getAnchorY() * resolution + furnishingSlotStruct.getCornerY(),
                    worldSpawnStruct.getOriginZ() * resolution
                            + ConstructPlacementUtility.rotateZ(furnishingSlotStruct.getCornerX(),
                            furnishingSlotStruct.getCornerZ(), turns),
                    worldItemPlacementStruct))
                return furnishingSlotStruct;
        }

        return null;
    }

    private static FurnishingSlotStruct findTableSlot(
            ObjectArrayList<FurnishingSlotStruct> slots,
            short furnishingID,
            ConstructDwellingStruct constructDwellingStruct,
            int nth) {

        for (int i = 0; i < slots.size(); i++)
            if (isTableSlot(slots.get(i), furnishingID, constructDwellingStruct) && nth-- == 0)
                return slots.get(i);

        return null;
    }

    private static boolean isTableSlot(
            FurnishingSlotStruct furnishingSlotStruct,
            short furnishingID,
            ConstructDwellingStruct constructDwellingStruct) {
        return furnishingSlotStruct.getFurnishingID() == furnishingID
                && constructDwellingStruct.holds(furnishingSlotStruct);
    }

    private boolean findFloor(
            long identity,
            int serial,
            ItemDefinitionHandle itemDefinitionHandle,
            WorldHandle worldHandle,
            long frameChunk,
            WorldSpawnStruct worldSpawnStruct) {

        ConstructHandle constructHandle = worldSpawnStruct.getConstruct();
        ConstructDwellingStruct constructDwellingStruct = worldSpawnStruct.getDwelling();
        boolean trodden = itemDefinitionHandle.getShape().getSizeY() <= WorldSetting.CONSTRUCT_FLOOR_TREAD_SUB_VOXELS;
        int count = trodden ? constructDwellingStruct.getFloorCellCount()
                : constructDwellingStruct.getSpareFloorCellCount();

        if (count == 0)
            return false;

        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        int turns = worldSpawnStruct.getQuarterTurns();
        int first = Math.min(count - 1, (int) (npcLifeBranch.drawAt(
                identity, EntitySetting.NPC_POSSESSION_FLOOR_SALT, serial) * count));
        int spins = WorldSetting.CONSTRUCT_ORIENTATION_SPIN_COUNT;
        int spin = Math.min(spins - 1, (int) (npcLifeBranch.drawAt(
                identity, EntitySetting.NPC_POSSESSION_SPIN_SALT, serial) * spins));
        int orientation = WorldSetting.DEFAULT_BLOCK_ORIENTATION + spin;

        for (int tried = 0; tried < Math.min(count, EntitySetting.NPC_POSSESSION_FLOOR_TRIES); tried++) {

            int cell = constructDwellingStruct.getFirstFloorCell() + (first + tried) % count;
            int cellX = constructHandle.getFloorCellX(cell);
            int cellZ = constructHandle.getFloorCellZ(cell);

            if ((trodden || leavesWay(constructHandle, constructDwellingStruct, itemDefinitionHandle, orientation,
                    turns, cellX, constructHandle.getFloorCellY(cell), cellZ)) && worldItemSpaceSystem.fitsAt(
                    worldHandle,
                    frameChunk,
                    itemDefinitionHandle,
                    orientation,
                    (worldSpawnStruct.getOriginX() + ConstructPlacementUtility.rotateX(cellX, cellZ, turns))
                    * resolution,
                    (worldSpawnStruct.getAnchorY() + constructHandle.getFloorCellY(cell)) * resolution,
                    (worldSpawnStruct.getOriginZ() + ConstructPlacementUtility.rotateZ(cellX, cellZ, turns))
                    * resolution,
                    worldItemPlacementStruct))
                return true;
        }

        return false;
    }

    private boolean leavesWay(
            ConstructHandle constructHandle,
            ConstructDwellingStruct constructDwellingStruct,
            ItemDefinitionHandle itemDefinitionHandle,
            int orientation,
            int turns,
            int cellX,
            int cellY,
            int cellZ) {

        int firstX = toShapeBlock(itemDefinitionHandle, orientation, EngineSetting.AXIS_X, false);
        int lastX = toShapeBlock(itemDefinitionHandle, orientation, EngineSetting.AXIS_X, true);
        int firstZ = toShapeBlock(itemDefinitionHandle, orientation, EngineSetting.AXIS_Z, false);
        int lastZ = toShapeBlock(itemDefinitionHandle, orientation, EngineSetting.AXIS_Z, true);

        for (int x = firstX; x <= lastX; x++)
            for (int z = firstZ; z <= lastZ; z++) {

                int floorCell = constructHandle.findFloorCell(
                        cellX + ConstructPlacementUtility.rotateX(x, z, -turns), cellY,
                        cellZ + ConstructPlacementUtility.rotateZ(x, z, -turns));

                if (floorCell != EngineSetting.INDEX_NOT_FOUND && !constructDwellingStruct.isSpare(floorCell))
                    return false;
            }

        return true;
    }

    private int toShapeBlock(ItemDefinitionHandle itemDefinitionHandle, int orientation, int axis, boolean far) {
        return Math.floorDiv(
                far ? itemRotationBufferSystem.getShapeMax(itemDefinitionHandle.getShape(), orientation, axis)
                        : itemRotationBufferSystem.getShapeMin(itemDefinitionHandle.getShape(), orientation, axis),
                EngineSetting.SUB_VOXEL_RESOLUTION);
    }

    private void takeDown(NpcLedgerStruct npcLedgerStruct, int entry) {

        WorldItemInstance worldItemInstance = npcLedgerStruct.getItem(entry);

        npcLedgerStruct.setItem(entry, null);
        item2Place.removeInt(worldItemInstance);
        clearFills(npcLedgerStruct, entry);

        if (!worldItemPlacementSystem.isPlaced(worldItemInstance))
            return;

        worldItemPlacementSystem.removeItem(worldStreamManager.getChunkInstance(worldItemInstance.getChunkCoordinate()),
                worldItemInstance);
    }

    private void clearFills(NpcLedgerStruct npcLedgerStruct, int entry) {

        ObjectArrayList<WorldItemInstance> fills = npcLedgerStruct.getFills(entry);

        if (fills == null)
            return;

        for (int i = 0; i < fills.size(); i++)
            if (worldItemPlacementSystem.isPlaced(fills.get(i)))
                worldItemPlacementSystem.removeItem(
                        worldStreamManager.getChunkInstance(fills.get(i).getChunkCoordinate()), fills.get(i));

        fills.clear();
    }

    private void clearStanding(NpcLedgerStruct npcLedgerStruct) {

        for (int entry = 0; entry < npcLedgerStruct.getCount(); entry++) {

            int holder = npcLedgerStruct.getHolder(entry);

            if (holder != EntitySetting.NPC_LEDGER_HOLDER_NONE)
                release(holder, npcLedgerStruct, entry);

            if (npcLedgerStruct.getItem(entry) != null)
                takeDown(npcLedgerStruct, entry);
        }

        npcLedgerStruct.setStood(false);
    }

    // Kept \\

    private boolean isKept(WorldHandle worldHandle, NpcLedgerStruct npcLedgerStruct, int entry, double day) {

        if (!npcLedgerStruct.isKeptOn(entry, day))
            return false;

        long identity = npcLedgerStruct.getIdentity(entry);
        double replacedDay = saveManager.getReplacedDay(worldHandle, identity);

        if (replacedDay == SaveSetting.WORLD_MEMORY_NEVER_TAKEN)
            return true;

        if (day >= replacedDay) {
            saveManager.forgetTaken(worldHandle, identity);
            return true;
        }

        return day < saveManager.getTakenDay(worldHandle, identity);
    }

    private boolean isThere(WorldHandle worldHandle, NpcLedgerStruct npcLedgerStruct, int entry, double day) {

        if (!npcLedgerStruct.isKeptOn(entry, day))
            return false;

        double replacedDay = saveManager.getReplacedDay(worldHandle, npcLedgerStruct.getIdentity(entry));

        return replacedDay == SaveSetting.WORLD_MEMORY_NEVER_TAKEN || day >= replacedDay;
    }

    // Seats \\

    private void seat(int place, NpcLedgerStruct npcLedgerStruct, WorldHandle worldHandle, double day) {

        short[] possessionIDs = resolveNpc(place).getPossessionIDs();
        int daysPerYear = clockManager.getDaysPerYear();

        npcLedgerStruct.clearSeats();
        npcHouseholdBranch.gatherFamily(place, day, npcHouseholdStruct);

        for (int kind = 0; kind < possessionIDs.length; kind++) {

            PossessionHandle possessionHandle =
                    possessionManager.getPossessionHandleFromPossessionID(possessionIDs[kind]);
            int member = 0;

            for (int entry = 0; entry < npcLedgerStruct.getCount() && member < npcHouseholdStruct.getCount(); entry++) {

                if (npcLedgerStruct.getPossessionID(entry) != possessionIDs[kind]
                        || !isThere(worldHandle, npcLedgerStruct, entry, day))
                    continue;

                while (member < npcHouseholdStruct.getCount()
                        && npcLedgerStruct.getSeatCount(entry) < possessionHandle.getServes()) {

                    NpcLineageStruct npcLineageStruct = npcHouseholdStruct.get(member++);

                    if (serves(possessionHandle, npcLineageStruct, day, daysPerYear))
                        npcLedgerStruct.seat(entry, npcLineageStruct.getIdentity());
                }
            }
        }
    }

    // Uses \\

    int findUsed(int resident, long seeker, short tagID, double day) {

        NpcLedgerStruct npcLedgerStruct = resolveHomeLedger(resident);

        if (npcLedgerStruct == null)
            return EntitySetting.NPC_LEDGER_HOLDER_NONE;

        WorldHandle worldHandle = npcTableStruct.getEntityInstance(resident).getWorldHandle();
        int unclaimed = EntitySetting.NPC_LEDGER_HOLDER_NONE;

        for (int entry = 0; entry < npcLedgerStruct.getCount(); entry++) {

            if (!carries(npcLedgerStruct, entry, tagID) || !isThere(worldHandle, npcLedgerStruct, entry, day))
                continue;

            if (npcLedgerStruct.isSeated(entry, seeker))
                return entry;

            if (unclaimed == EntitySetting.NPC_LEDGER_HOLDER_NONE && npcLedgerStruct.getSeatCount(entry) == 0)
                unclaimed = entry;
        }

        return unclaimed;
    }

    boolean isBearer(int resident, int entry, long slot, double day) {

        NpcLedgerStruct npcLedgerStruct = resolveHomeLedger(resident);
        long identity = npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity();
        float roll = npcLifeBranch.drawAt(
                npcLedgerStruct.getIdentity(entry), EntitySetting.NPC_POSSESSION_BEARER_SALT, slot);
        int seats = npcLedgerStruct.getSeatCount(entry);

        if (seats > 0)
            return npcLedgerStruct.getSeated(entry, Math.min(seats - 1, (int) (roll * seats))) == identity;

        npcHouseholdBranch.gatherFamily(
                npcPlaceBranch.getPlaces().find(npcTableStruct.getHomeIdentity(resident)), day, npcHouseholdStruct);

        int members = npcHouseholdStruct.getCount();

        return members > 0
                && npcHouseholdStruct.get(Math.min(members - 1, (int) (roll * members))).getIdentity() == identity;
    }

    int resolveSeats(int place, int entry) {
        return possessionManager.getPossessionHandleFromPossessionID(
                place2Ledger.get(place).getPossessionID(entry)).getServes();
    }

    void takeSeat(int resident, int entry, int seat, boolean lying, Vector3 stand) {

        NpcLedgerStruct npcLedgerStruct = resolveHomeLedger(resident);
        WorldItemInstance worldItemInstance = npcLedgerStruct.getStood(entry);

        if (worldItemInstance == null)
            return;

        int spanX = worldItemInstance.getMaxX() - worldItemInstance.getMinX();
        int spanZ = worldItemInstance.getMaxZ() - worldItemInstance.getMinZ();
        int seats = possessionManager.getPossessionHandleFromPossessionID(
                npcLedgerStruct.getPossessionID(entry)).getServes();
        float share = ((seat + EngineSetting.HALF) / seats - EngineSetting.HALF) / EngineSetting.SUB_VOXEL_RESOLUTION;

        if (spanX >= spanZ == lying)
            stand.z += share * spanZ;
        else
            stand.x += share * spanX;
    }

    boolean resolveUse(int resident, int entry, Vector3 stand, Vector3 lie) {

        NpcLedgerStruct npcLedgerStruct = resolveHomeLedger(resident);
        WorldItemInstance worldItemInstance = npcLedgerStruct.getStood(entry);

        if (worldItemInstance == null)
            return false;

        PossessionHandle possessionHandle = possessionManager.getPossessionHandleFromPossessionID(
                npcLedgerStruct.getPossessionID(entry));
        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                entityInstance.getWorldHandle(), npcTableStruct.getHomeChunkCoordinate(resident),
                worldItemInstance.getChunkCoordinate());
        float base = worldItemInstance.getMinY() / resolution;
        float rest = possessionHandle.restsOnTop() ? worldItemInstance.getMaxY() / resolution : base
                + possessionHandle.getRestBlocks();
        boolean along = worldItemInstance.getMaxX() - worldItemInstance.getMinX()
                >= worldItemInstance.getMaxZ() - worldItemInstance.getMinZ();

        stand.set(
                (worldItemInstance.getMinX() + worldItemInstance.getMaxX()) * EngineSetting.HALF / resolution
                        + Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE,
                base,
                (worldItemInstance.getMinZ() + worldItemInstance.getMaxZ()) * EngineSetting.HALF / resolution
                        + Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE);

        lie.set(along ? 1f : 0f, rest, along ? 0f : 1f);

        return true;
    }

    ItemDefinitionHandle resolveHeldItem(int resident) {

        ItemInstance itemInstance = npcTableStruct.getHeldEntry(resident) != EntitySetting.NPC_LEDGER_HOLDER_NONE
                ? npcTableStruct.getEntityInstance(resident).getInventoryHandle().getMainHand()
                : null;

        return itemInstance != null ? itemInstance.getItemDefinitionHandle() : null;
    }

    boolean takeUp(int resident, int entry) {

        NpcLedgerStruct npcLedgerStruct = resolveHomeLedger(resident);
        WorldItemInstance worldItemInstance = npcLedgerStruct.getItem(entry);
        InventoryHandle inventoryHandle = npcTableStruct.getEntityInstance(resident).getInventoryHandle();

        if (worldItemInstance == null || npcTableStruct.getHeldEntry(resident) != EntitySetting.NPC_LEDGER_HOLDER_NONE)
            return false;

        ItemInstance itemInstance = itemManager.createItem(worldItemInstance.getItemDefinitionHandle());

        itemInstance.setLook(worldItemInstance.getLook());

        if (!inventoryHandle.canEquip(inventoryHandle.getMainHandBox(), itemInstance))
            return false;

        takeDown(npcLedgerStruct, entry);
        inventoryHandle.equip(inventoryHandle.getMainHandBox(), itemInstance);
        npcLedgerStruct.setHolder(entry, resident);
        npcTableStruct.setHeldEntry(resident, entry);

        return true;
    }

    void putDown(int resident) {

        int entry = npcTableStruct.getHeldEntry(resident);

        if (entry == EntitySetting.NPC_LEDGER_HOLDER_NONE)
            return;

        int place = npcPlaceBranch.getPlaces().find(npcTableStruct.getHomeIdentity(resident));
        NpcLedgerStruct npcLedgerStruct = place2Ledger.get(place);

        if (npcLedgerStruct == null) {
            npcTableStruct.setHeldEntry(resident, EntitySetting.NPC_LEDGER_HOLDER_NONE);
            npcTableStruct.getEntityInstance(resident).getInventoryHandle().unequipMainHand();
            return;
        }

        release(resident, npcLedgerStruct, entry);

        WorldHandle worldHandle = npcTableStruct.getEntityInstance(resident).getWorldHandle();

        if (worldStreamManager.getChunkInstance(npcLedgerStruct.getStood(entry).getChunkCoordinate()) != null
                && isKept(worldHandle, npcLedgerStruct, entry, clockManager.getCalendarDay()))
            standAgain(place, npcLedgerStruct, entry);
    }

    private void release(int resident, NpcLedgerStruct npcLedgerStruct, int entry) {
        npcTableStruct.getEntityInstance(resident).getInventoryHandle().unequipMainHand();
        npcTableStruct.setHeldEntry(resident, EntitySetting.NPC_LEDGER_HOLDER_NONE);
        npcLedgerStruct.setHolder(entry, EntitySetting.NPC_LEDGER_HOLDER_NONE);
    }

    private NpcLedgerStruct resolveHomeLedger(int resident) {

        long homeIdentity = npcTableStruct.getHomeIdentity(resident);

        if (homeIdentity == ProgressionSetting.IDENTITY_NONE)
            return null;

        NpcLedgerStruct npcLedgerStruct = place2Ledger.get(npcPlaceBranch.getPlaces().find(homeIdentity));

        return npcLedgerStruct != null && npcLedgerStruct.isStood() ? npcLedgerStruct : null;
    }

    private boolean carries(NpcLedgerStruct npcLedgerStruct, int entry, short tagID) {
        return possessionManager.getPossessionHandleFromPossessionID(npcLedgerStruct.getPossessionID(entry)).hasTag(
                tagID);
    }

    // Taken \\

    boolean take(WorldItemInstance worldItemInstance) {

        int place = item2Place.getInt(worldItemInstance);

        if (place == EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
            return false;

        NpcLedgerStruct npcLedgerStruct = place2Ledger.get(place);
        item2Place.removeInt(worldItemInstance);

        for (int entry = 0; entry < npcLedgerStruct.getCount(); entry++) {

            if (npcLedgerStruct.getItem(entry) != worldItemInstance)
                continue;

            PossessionHandle possessionHandle = possessionManager.getPossessionHandleFromPossessionID(
                    npcLedgerStruct.getPossessionID(entry));
            long identity = npcLedgerStruct.getIdentity(entry);
            double day = clockManager.getCalendarDay();

            npcLedgerStruct.setItem(entry, null);
            unsettle(place);
            saveManager.recordTaken(
                    worldStreamManager.getActiveWorldHandle(),
                    identity,
                    day,
                    day + drawDelay(possessionHandle, identity, EntitySetting.NPC_POSSESSION_TAKEN_SALT,
                            (long) Math.floor(day)));

            return true;
        }

        return false;
    }

    private void unsettle(int place) {

        long homeIdentity = npcPlaceBranch.getPlaces().getIdentity(place);

        for (int i = 0; i < npcTableStruct.getCount(); i++)
            if (npcTableStruct.getHomeIdentity(npcTableStruct.get(i)) == homeIdentity)
                npcTableStruct.getJourney(npcTableStruct.get(i)).setStale();
    }

    // Count \\

    int countKept(int resident) {

        NpcLedgerStruct npcLedgerStruct = resolveHomeLedger(resident);

        if (npcLedgerStruct == null)
            return 0;

        WorldHandle worldHandle = npcTableStruct.getEntityInstance(resident).getWorldHandle();
        double day = clockManager.getCalendarDay();
        int kept = 0;

        for (int entry = 0; entry < npcLedgerStruct.getCount(); entry++)
            if (isKept(worldHandle, npcLedgerStruct, entry, day))
                kept++;

        return kept;
    }

    int countShort(int resident) {

        NpcLedgerStruct npcLedgerStruct = resolveHomeLedger(resident);

        if (npcLedgerStruct == null)
            return 0;

        int place = npcPlaceBranch.getPlaces().find(npcTableStruct.getHomeIdentity(resident));
        short[] possessionIDs = resolveNpc(place).getPossessionIDs();
        WorldHandle worldHandle = npcTableStruct.getEntityInstance(resident).getWorldHandle();
        double day = clockManager.getCalendarDay();
        int lacking = 0;

        npcHouseholdBranch.gatherFamily(place, day, npcHouseholdStruct);

        for (int kind = 0; kind < possessionIDs.length; kind++) {

            PossessionHandle possessionHandle =
                    possessionManager.getPossessionHandleFromPossessionID(possessionIDs[kind]);
            int kept = 0;

            for (int entry = 0; entry < npcLedgerStruct.getCount(); entry++)
                if (npcLedgerStruct.getPossessionID(entry) == possessionIDs[kind]
                        && isKept(worldHandle, npcLedgerStruct, entry, day))
                    kept++;

            lacking += Math.max(0, countNeeded(possessionHandle, day) - kept);
        }

        return lacking;
    }

    // Lack \\

    boolean findLack(int resident, NpcLackStruct npcLackStruct) {

        NpcLedgerStruct npcLedgerStruct = resolveHomeLedger(resident);

        return npcLedgerStruct != null && findLack(
                npcPlaceBranch.getPlaces().find(npcTableStruct.getHomeIdentity(resident)), npcLedgerStruct,
                ProgressionSetting.IDENTITY_NONE, npcLackStruct);
    }

    private boolean findLack(
            int place,
            NpcLedgerStruct npcLedgerStruct,
            long lacked,
            NpcLackStruct npcLackStruct) {

        short[] possessionIDs = resolveNpc(place).getPossessionIDs();
        double day = clockManager.getCalendarDay();

        npcHouseholdBranch.gatherFamily(place, day, npcHouseholdStruct);

        for (int kind = 0; kind < possessionIDs.length; kind++) {

            PossessionHandle possessionHandle =
                    possessionManager.getPossessionHandleFromPossessionID(possessionIDs[kind]);

            if (possessionHandle.getCalled().isEmpty())
                continue;

            int needed = countNeeded(possessionHandle, day);

            for (int unit = 0; unit < needed; unit++) {

                long identity = IdentityUtility.fromPossession(
                        npcPlaceBranch.getPlaces().getIdentity(place), possessionHandle.getNameSeed(), unit);

                if ((lacked == ProgressionSetting.IDENTITY_NONE || lacked == identity)
                        && !isUnitKept(npcLedgerStruct, identity, day)) {
                    npcLackStruct.set(possessionHandle, identity, resolveComeDay(npcLedgerStruct, identity, day));
                    return true;
                }
            }
        }

        return false;
    }

    private int countNeeded(PossessionHandle possessionHandle, double day) {

        int daysPerYear = clockManager.getDaysPerYear();
        int served = 0;

        for (int i = 0; i < npcHouseholdStruct.getCount(); i++)
            if (serves(possessionHandle, npcHouseholdStruct.get(i), day, daysPerYear))
                served++;

        return Math.ceilDiv(served, possessionHandle.getServes());
    }

    private boolean isUnitKept(NpcLedgerStruct npcLedgerStruct, long identity, double day) {

        for (int entry = 0; entry < npcLedgerStruct.getCount(); entry++)
            if (npcLedgerStruct.getIdentity(entry) == identity
                    && isKept(worldStreamManager.getActiveWorldHandle(), npcLedgerStruct, entry, day))
                return true;

        return false;
    }

    private double resolveComeDay(NpcLedgerStruct npcLedgerStruct, long identity, double day) {

        double replacedDay = saveManager.getReplacedDay(worldStreamManager.getActiveWorldHandle(), identity);

        if (replacedDay != SaveSetting.WORLD_MEMORY_NEVER_TAKEN)
            return replacedDay;

        for (int entry = 0; entry < npcLedgerStruct.getCount(); entry++)
            if (npcLedgerStruct.getIdentity(entry) == identity && npcLedgerStruct.getFromDay(entry) > day)
                return npcLedgerStruct.getFromDay(entry);

        return Double.POSITIVE_INFINITY;
    }

    void supply(int resident, long identity, NpcLackStruct npcLackStruct) {

        NpcLedgerStruct npcLedgerStruct = resolveHomeLedger(resident);

        if (npcLedgerStruct == null)
            return;

        int place = npcPlaceBranch.getPlaces().find(npcTableStruct.getHomeIdentity(resident));
        WorldHandle worldHandle = worldStreamManager.getActiveWorldHandle();
        double day = clockManager.getCalendarDay();

        if (!findLack(place, npcLedgerStruct, identity, npcLackStruct))
            return;

        saveManager.forgetTaken(worldHandle, identity);

        if (!isUnitKept(npcLedgerStruct, identity, day)) {
            saveManager.recordGiven(worldHandle, identity, day);
            supplyLedger(place, npcLedgerStruct, identity, day);
        }

        WorldSpawnStruct worldSpawnStruct = place2Spawn.get(place);

        for (int entry = 0; entry < npcLedgerStruct.getCount(); entry++)
            if (npcLedgerStruct.getIdentity(entry) == identity && npcLedgerStruct.isKeptOn(entry, day)
                    && npcLedgerStruct.getItem(entry) == null)
                standEntry(place, npcLedgerStruct, entry, worldHandle,
                        npcTableStruct.getHomeChunkCoordinate(resident), worldSpawnStruct);

        seat(place, npcLedgerStruct, worldHandle, day);
    }

    private void supplyLedger(int place, NpcLedgerStruct npcLedgerStruct, long identity, double day) {

        walk(place, npcLedgerStruct.getTenure(), suppliedNpcLedgerStruct);

        for (int entry = 0; entry < suppliedNpcLedgerStruct.getCount(); entry++)
            if (suppliedNpcLedgerStruct.getIdentity(entry) == identity
                    && suppliedNpcLedgerStruct.isKeptOn(entry, day))
                npcLedgerStruct.meet(
                        suppliedNpcLedgerStruct.getPossessionID(entry), suppliedNpcLedgerStruct.getUnit(entry),
                        suppliedNpcLedgerStruct.getSerial(entry), identity,
                        suppliedNpcLedgerStruct.getFromDay(entry), suppliedNpcLedgerStruct.getToDay(entry));
    }

    // Utility \\

    private static boolean serves(
            PossessionHandle possessionHandle,
            NpcLineageStruct npcLineageStruct,
            double day,
            int daysPerYear) {
        return possessionHandle.serves(
                npcLineageStruct.getRole(),
                (float) ((day - npcLineageStruct.getBirthDay()) / daysPerYear),
                npcLineageStruct.getTraitIDs(),
                npcLineageStruct.getTraitCount());
    }

    private NpcHandle resolveNpc(int place) {
        return npcManager.getNpcHandleFromNpcID(npcPlaceBranch.getPlaces().getNpcID(place));
    }
}
