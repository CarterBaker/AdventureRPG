package application.bootstrap.savepipeline.savemanager;

import java.io.File;

import application.bootstrap.itempipeline.tooltype.MaterialSource;
import application.bootstrap.lawpipeline.LawSetting;
import application.bootstrap.lawpipeline.crime.CrimeRecordStruct;
import application.bootstrap.lawpipeline.crimemanager.CrimeManager;
import application.bootstrap.rankpipeline.holding.HoldingRecordStruct;
import application.bootstrap.savepipeline.SaveSetting;
import application.bootstrap.savepipeline.worldmemory.BeingMemoryStruct;
import application.bootstrap.savepipeline.worldmemory.RemainsRecordStruct;
import application.bootstrap.savepipeline.worldmemory.VehicleRecordStruct;
import application.bootstrap.savepipeline.worldmemory.WorldMemoryInstance;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2FloatMap;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class WorldMemoryBranch extends BranchPackage {

    /*
     * What play changed in a world that code would otherwise derive, for SaveManager: kept once per world in its saves,
     * shared by every character in it, read the first time the world is asked about and held from then on. The file
     * holds every being play changed with its regards and the names it calls others by and the day they were kept,
     * every being felled by a blow with the day it fell, every thing a household keeps that a player took with the day
     * it was taken and the day its household has another, every thing a household lacked that a player brought it, what
     * a shop's till was changed by, every wrong somebody knows of, every encounter people remember, what is told of
     * every player and what it is owed for outlaws, every shop and piece of land a player owns, and
     * every settlement's tally of the material it used mending what players broke; every identity is kept whole. An
     * entry that cannot be read is passed over, a file without one of its lists is refused, and one that cannot be read
     * at all is a world play has changed nothing in yet.
     */

    // Internal
    private SaveManager saveManager;
    private CrimeManager crimeManager;
    private RemainsArpgBranch remainsArpgBranch;
    private EncounterArpgBranch encounterArpgBranch;
    private ReputeArpgBranch reputeArpgBranch;

    // Memories
    private Int2ObjectOpenHashMap<WorldMemoryInstance> worldID2Memory;

    // Internal \\

    @Override
    protected void create() {

        // Memories
        this.worldID2Memory = new Int2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {

        // Internal
        this.saveManager = get(SaveManager.class);
        this.crimeManager = get(CrimeManager.class);
        this.remainsArpgBranch = get(RemainsArpgBranch.class);
        this.encounterArpgBranch = get(EncounterArpgBranch.class);
        this.reputeArpgBranch = get(ReputeArpgBranch.class);
    }

    // Memory \\

    WorldMemoryInstance resolve(WorldHandle worldHandle) {

        WorldMemoryInstance worldMemoryInstance = worldID2Memory.get(worldHandle.getWorldID());

        if (worldMemoryInstance == null) {
            worldMemoryInstance = read(worldHandle);
            worldID2Memory.put(worldHandle.getWorldID(), worldMemoryInstance);
        }

        return worldMemoryInstance;
    }

    // Read \\

    private WorldMemoryInstance read(WorldHandle worldHandle) {

        WorldMemoryInstance worldMemoryInstance = create(WorldMemoryInstance.class);
        File file = resolveFile(worldHandle);

        worldMemoryInstance.constructor();

        if (!file.isFile())
            return worldMemoryInstance;

        ArpgObjectStruct memoryArpg = ArpgUtility.tryLoadObject(file);

        if (memoryArpg == null)
            return worldMemoryInstance;

        readBeings(ArpgUtility.validateArray(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_BEINGS), worldMemoryInstance);
        readFallen(ArpgUtility.validateArray(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_FALLEN), worldMemoryInstance);
        readTaken(ArpgUtility.validateArray(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_TAKEN), worldMemoryInstance);
        readGiven(ArpgUtility.validateArray(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_GIVEN), worldMemoryInstance);
        readTills(ArpgUtility.validateArray(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_TILLS), worldMemoryInstance);
        readRemains(ArpgUtility.validateArray(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_REMAINS), worldMemoryInstance);
        readVehicles(ArpgUtility.validateArray(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_VEHICLES), worldMemoryInstance);
        readCrimes(ArpgUtility.validateArray(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_CRIMES), worldMemoryInstance);
        encounterArpgBranch.read(
                ArpgUtility.validateArray(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_ENCOUNTERS), worldMemoryInstance);
        reputeArpgBranch.readRenowns(
                ArpgUtility.validateArray(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_RENOWNS), worldMemoryInstance);
        reputeArpgBranch.readBounties(
                ArpgUtility.validateArray(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_BOUNTIES), worldMemoryInstance);
        readHoldings(ArpgUtility.validateArray(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_HOLDINGS), worldMemoryInstance);
        readMaterials(
                ArpgUtility.validateArray(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_MATERIALS), worldMemoryInstance);

        return worldMemoryInstance;
    }

    private static void readBeings(ArpgArrayStruct beingsArpg, WorldMemoryInstance worldMemoryInstance) {
        for (int i = 0; i < beingsArpg.size(); i++) {

            if (!beingsArpg.get(i).isObject())
                continue;

            ArpgObjectStruct beingArpg = beingsArpg.get(i).getAsObject();

            if (!ArpgUtility.hasNumber(beingArpg, SaveSetting.WORLD_MEMORY_KEY_IDENTITY))
                continue;

            BeingMemoryStruct beingMemoryStruct =
                    worldMemoryInstance.takeBeing(beingArpg.get(SaveSetting.WORLD_MEMORY_KEY_IDENTITY).getAsLong());

            beingMemoryStruct
                    .setKeptDay(ArpgUtility.hasNumber(beingArpg, SaveSetting.WORLD_MEMORY_KEY_DAY)
                    ? beingArpg.get(SaveSetting.WORLD_MEMORY_KEY_DAY).getAsDouble() : 0.0);

            if (ArpgUtility.hasArray(beingArpg, SaveSetting.WORLD_MEMORY_KEY_REGARDS))
                readRegards(beingArpg.getAsArray(SaveSetting.WORLD_MEMORY_KEY_REGARDS), beingMemoryStruct);

            if (ArpgUtility.hasArray(beingArpg, SaveSetting.WORLD_MEMORY_KEY_CALLED))
                readCalled(beingArpg.getAsArray(SaveSetting.WORLD_MEMORY_KEY_CALLED), beingMemoryStruct);
        }
    }

    private static void readRegards(ArpgArrayStruct regardsArpg, BeingMemoryStruct beingMemoryStruct) {
        for (int i = 0; i < regardsArpg.size(); i++) {

            if (!regardsArpg.get(i).isObject())
                continue;

            ArpgObjectStruct regardArpg = regardsArpg.get(i).getAsObject();

            if (ArpgUtility.hasNumber(regardArpg, SaveSetting.WORLD_MEMORY_KEY_OF)
                    && ArpgUtility.hasNumber(regardArpg, SaveSetting.WORLD_MEMORY_KEY_REGARD))
                beingMemoryStruct.getRegards()
                        .put(regardArpg.get(SaveSetting.WORLD_MEMORY_KEY_OF).getAsLong(),
                        regardArpg.get(SaveSetting.WORLD_MEMORY_KEY_REGARD).getAsFloat());
        }
    }

    private static void readCalled(ArpgArrayStruct calledArpg, BeingMemoryStruct beingMemoryStruct) {
        for (int i = 0; i < calledArpg.size(); i++) {

            if (!calledArpg.get(i).isObject())
                continue;

            ArpgObjectStruct nameArpg = calledArpg.get(i).getAsObject();

            if (ArpgUtility.hasNumber(nameArpg, SaveSetting.WORLD_MEMORY_KEY_OF)
                    && ArpgUtility.hasString(nameArpg, SaveSetting.WORLD_MEMORY_KEY_NAME))
                beingMemoryStruct.getCalledNames()
                        .put(nameArpg.get(SaveSetting.WORLD_MEMORY_KEY_OF).getAsLong(),
                        nameArpg.get(SaveSetting.WORLD_MEMORY_KEY_NAME).getAsString());
        }
    }

    private static void readFallen(ArpgArrayStruct fallenArpg, WorldMemoryInstance worldMemoryInstance) {
        for (int i = 0; i < fallenArpg.size(); i++) {

            if (!fallenArpg.get(i).isObject())
                continue;

            ArpgObjectStruct entryArpg = fallenArpg.get(i).getAsObject();

            if (ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_IDENTITY)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_DAY))
                worldMemoryInstance
                        .fall(entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_IDENTITY).getAsLong(),
                        entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_DAY).getAsDouble());
        }
    }

    private static void readTaken(ArpgArrayStruct takenArpg, WorldMemoryInstance worldMemoryInstance) {
        for (int i = 0; i < takenArpg.size(); i++) {

            if (!takenArpg.get(i).isObject())
                continue;

            ArpgObjectStruct entryArpg = takenArpg.get(i).getAsObject();

            if (ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_IDENTITY)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_DAY)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_REPLACED))
                worldMemoryInstance.take(
                        entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_IDENTITY).getAsLong(),
                        entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_DAY).getAsDouble(),
                        entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_REPLACED).getAsDouble());
        }
    }

    private static void readGiven(ArpgArrayStruct givenArpg, WorldMemoryInstance worldMemoryInstance) {
        for (int i = 0; i < givenArpg.size(); i++) {

            if (!givenArpg.get(i).isObject())
                continue;

            ArpgObjectStruct entryArpg = givenArpg.get(i).getAsObject();

            if (ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_IDENTITY)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_DAY))
                worldMemoryInstance.give(
                        entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_IDENTITY).getAsLong(),
                        entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_DAY).getAsDouble());
        }
    }

    private static void readTills(ArpgArrayStruct tillsArpg, WorldMemoryInstance worldMemoryInstance) {
        for (int i = 0; i < tillsArpg.size(); i++) {

            if (!tillsArpg.get(i).isObject())
                continue;

            ArpgObjectStruct entryArpg = tillsArpg.get(i).getAsObject();

            if (ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_IDENTITY)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_CHANGE)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_UNTIL))
                worldMemoryInstance.changeTill(
                        entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_IDENTITY).getAsLong(),
                        entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_CHANGE).getAsInt(),
                        entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_UNTIL).getAsDouble());
        }
    }

    private static void readVehicles(ArpgArrayStruct vehiclesArpg, WorldMemoryInstance worldMemoryInstance) {
        for (int i = 0; i < vehiclesArpg.size(); i++) {

            ArpgObjectStruct vehicleArpg = vehiclesArpg.get(i).getAsObject();

            worldMemoryInstance.addVehicle(new VehicleRecordStruct(
                    Coordinate2Long.pack(
                            vehicleArpg.get(SaveSetting.VEHICLE_KEY_CHUNK_X).getAsInt(),
                            vehicleArpg.get(SaveSetting.VEHICLE_KEY_CHUNK_Z).getAsInt()),
                    vehicleArpg));
        }
    }

    private void readRemains(ArpgArrayStruct remainsArpg, WorldMemoryInstance worldMemoryInstance) {
        for (int i = 0; i < remainsArpg.size(); i++) {

            RemainsRecordStruct remainsRecordStruct = remainsArpg.get(i).isObject()
                    ? remainsArpgBranch.read(remainsArpg.get(i).getAsObject())
                    : null;

            if (remainsRecordStruct != null)
                worldMemoryInstance.addRemains(remainsRecordStruct);
        }
    }

    private void readCrimes(ArpgArrayStruct crimesArpg, WorldMemoryInstance worldMemoryInstance) {
        for (int i = 0; i < crimesArpg.size(); i++) {

            if (!crimesArpg.get(i).isObject())
                continue;

            ArpgObjectStruct entryArpg = crimesArpg.get(i).getAsObject();

            if (!ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_IDENTITY)
                    || !ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_OF)
                    || !ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_X)
                    || !ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_Z)
                    || !ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_DAY)
                    || !ArpgUtility.hasString(entryArpg, SaveSetting.WORLD_MEMORY_KEY_CRIME)
                    || !crimeManager.hasCrime(entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_CRIME).getAsString()))
                continue;

            worldMemoryInstance.addCrime(new CrimeRecordStruct(
                    entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_IDENTITY).getAsLong(),
                    entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_OF).getAsLong(),
                    crimeManager.getCrimeIDFromCrimeName(
                            entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_CRIME).getAsString()),
                    entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_X).getAsDouble(),
                    entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_Z).getAsDouble(),
                    entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_DAY).getAsDouble(),
                    ArpgUtility.getFloat(entryArpg, SaveSetting.WORLD_MEMORY_KEY_WORTH, 0f),
                    ArpgUtility.getBoolean(entryArpg, SaveSetting.WORLD_MEMORY_KEY_CERTAIN, false),
                    ArpgUtility.getBoolean(entryArpg, SaveSetting.WORLD_MEMORY_KEY_BANISHED, false),
                    ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_OUTFIT)
                            ? entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_OUTFIT).getAsLong()
                            : LawSetting.LAW_OUTFIT_NONE));
        }
    }

    private static void readHoldings(ArpgArrayStruct holdingsArpg, WorldMemoryInstance worldMemoryInstance) {
        for (int i = 0; i < holdingsArpg.size(); i++) {

            if (!holdingsArpg.get(i).isObject())
                continue;

            ArpgObjectStruct entryArpg = holdingsArpg.get(i).getAsObject();

            if (ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_IDENTITY)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_OF)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_X)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_Z)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_REACH)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_PRICE)
                    && ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_DAY))
                worldMemoryInstance.addHolding(new HoldingRecordStruct(
                        entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_IDENTITY).getAsLong(),
                        entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_OF).getAsLong(),
                        ArpgUtility.getBoolean(entryArpg, SaveSetting.WORLD_MEMORY_KEY_LAND, false),
                        entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_X).getAsDouble(),
                        entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_Z).getAsDouble(),
                        entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_REACH).getAsDouble(),
                        entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_PRICE).getAsInt(),
                        entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_DAY).getAsDouble()));
        }
    }

    private static void readMaterials(ArpgArrayStruct materialsArpg, WorldMemoryInstance worldMemoryInstance) {
        for (int i = 0; i < materialsArpg.size(); i++) {

            if (!materialsArpg.get(i).isObject())
                continue;

            ArpgObjectStruct entryArpg = materialsArpg.get(i).getAsObject();

            if (!ArpgUtility.hasNumber(entryArpg, SaveSetting.WORLD_MEMORY_KEY_SETTLEMENT))
                continue;

            long settlement = entryArpg.get(SaveSetting.WORLD_MEMORY_KEY_SETTLEMENT).getAsLong();

            for (MaterialSource source : MaterialSource.VALUES)
                worldMemoryInstance
                        .tally(settlement, source, ArpgUtility.getInt(entryArpg, ArpgUtility.toEnumName(source), 0));
        }
    }

    // Write \\

    boolean write(WorldHandle worldHandle) {

        WorldMemoryInstance worldMemoryInstance = resolve(worldHandle);
        ArpgObjectStruct memoryArpg = new ArpgObjectStruct();

        memoryArpg.add(SaveSetting.WORLD_MEMORY_KEY_BEINGS, buildBeings(worldMemoryInstance));
        memoryArpg.add(SaveSetting.WORLD_MEMORY_KEY_FALLEN, buildDays(worldMemoryInstance.getFallenDays()));
        memoryArpg.add(SaveSetting.WORLD_MEMORY_KEY_TAKEN, buildTaken(worldMemoryInstance));
        memoryArpg.add(SaveSetting.WORLD_MEMORY_KEY_GIVEN, buildDays(worldMemoryInstance.getGivenDays()));
        memoryArpg.add(SaveSetting.WORLD_MEMORY_KEY_TILLS, buildTills(worldMemoryInstance));
        memoryArpg.add(SaveSetting.WORLD_MEMORY_KEY_REMAINS, buildRemains(worldMemoryInstance));
        memoryArpg.add(SaveSetting.WORLD_MEMORY_KEY_VEHICLES, buildVehicles(worldMemoryInstance));
        memoryArpg.add(SaveSetting.WORLD_MEMORY_KEY_CRIMES, buildCrimes(worldMemoryInstance));
        memoryArpg.add(SaveSetting.WORLD_MEMORY_KEY_ENCOUNTERS, encounterArpgBranch.build(worldMemoryInstance));
        memoryArpg.add(SaveSetting.WORLD_MEMORY_KEY_RENOWNS, reputeArpgBranch.buildRenowns(worldMemoryInstance));
        memoryArpg.add(SaveSetting.WORLD_MEMORY_KEY_BOUNTIES, reputeArpgBranch.buildBounties(worldMemoryInstance));
        memoryArpg.add(SaveSetting.WORLD_MEMORY_KEY_HOLDINGS, buildHoldings(worldMemoryInstance));
        memoryArpg.add(SaveSetting.WORLD_MEMORY_KEY_MATERIALS, buildMaterials(worldMemoryInstance));

        File file = resolveFile(worldHandle);

        file.getParentFile().mkdirs();

        return ArpgUtility.tryWriteObject(file, memoryArpg);
    }

    private static ArpgArrayStruct buildBeings(WorldMemoryInstance worldMemoryInstance) {

        ArpgArrayStruct beingsArpg = new ArpgArrayStruct();

        for (Long2ObjectMap.Entry<BeingMemoryStruct> entry : worldMemoryInstance.getBeings().long2ObjectEntrySet()) {

            BeingMemoryStruct beingMemoryStruct = entry.getValue();

            if (beingMemoryStruct.isEmpty())
                continue;

            ArpgObjectStruct beingArpg = new ArpgObjectStruct();

            beingArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_IDENTITY, entry.getLongKey());
            beingArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_DAY, beingMemoryStruct.getKeptDay());
            beingArpg.add(SaveSetting.WORLD_MEMORY_KEY_REGARDS, buildRegards(beingMemoryStruct));
            beingArpg.add(SaveSetting.WORLD_MEMORY_KEY_CALLED, buildCalled(beingMemoryStruct));
            beingsArpg.add(beingArpg);
        }

        return beingsArpg;
    }

    private static ArpgArrayStruct buildRegards(BeingMemoryStruct beingMemoryStruct) {

        ArpgArrayStruct regardsArpg = new ArpgArrayStruct();

        for (Long2FloatMap.Entry entry : beingMemoryStruct.getRegards().long2FloatEntrySet()) {

            ArpgObjectStruct regardArpg = new ArpgObjectStruct();

            regardArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_OF, entry.getLongKey());
            regardArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_REGARD, entry.getFloatValue());
            regardsArpg.add(regardArpg);
        }

        return regardsArpg;
    }

    private static ArpgArrayStruct buildCalled(BeingMemoryStruct beingMemoryStruct) {

        ArpgArrayStruct calledArpg = new ArpgArrayStruct();

        for (Long2ObjectMap.Entry<String> entry : beingMemoryStruct.getCalledNames().long2ObjectEntrySet()) {

            ArpgObjectStruct nameArpg = new ArpgObjectStruct();

            nameArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_OF, entry.getLongKey());
            nameArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_NAME, entry.getValue());
            calledArpg.add(nameArpg);
        }

        return calledArpg;
    }

    private static ArpgArrayStruct buildDays(Long2DoubleOpenHashMap identity2Day) {

        ArpgArrayStruct daysArpg = new ArpgArrayStruct();

        for (Long2DoubleMap.Entry entry : identity2Day.long2DoubleEntrySet()) {

            ArpgObjectStruct entryArpg = new ArpgObjectStruct();

            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_IDENTITY, entry.getLongKey());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_DAY, entry.getDoubleValue());
            daysArpg.add(entryArpg);
        }

        return daysArpg;
    }

    private static ArpgArrayStruct buildTaken(WorldMemoryInstance worldMemoryInstance) {

        ArpgArrayStruct takenArpg = new ArpgArrayStruct();

        for (Long2DoubleMap.Entry entry : worldMemoryInstance.getTakenDays().long2DoubleEntrySet()) {

            ArpgObjectStruct entryArpg = new ArpgObjectStruct();

            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_IDENTITY, entry.getLongKey());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_DAY, entry.getDoubleValue());
            entryArpg
                    .addProperty(SaveSetting.WORLD_MEMORY_KEY_REPLACED,
                    worldMemoryInstance.getReplacedDay(entry.getLongKey()));
            takenArpg.add(entryArpg);
        }

        return takenArpg;
    }

    private static ArpgArrayStruct buildTills(WorldMemoryInstance worldMemoryInstance) {

        ArpgArrayStruct tillsArpg = new ArpgArrayStruct();

        for (Long2IntMap.Entry entry : worldMemoryInstance.getTillChanges().long2IntEntrySet()) {

            ArpgObjectStruct entryArpg = new ArpgObjectStruct();

            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_IDENTITY, entry.getLongKey());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_CHANGE, entry.getIntValue());
            entryArpg.addProperty(
                    SaveSetting.WORLD_MEMORY_KEY_UNTIL, worldMemoryInstance.getTillDay(entry.getLongKey()));
            tillsArpg.add(entryArpg);
        }

        return tillsArpg;
    }

    private static ArpgArrayStruct buildVehicles(WorldMemoryInstance worldMemoryInstance) {

        ArpgArrayStruct vehiclesArpg = new ArpgArrayStruct();

        for (ObjectArrayList<VehicleRecordStruct> vehicles : worldMemoryInstance.getVehicles().values())
            addVehicles(vehicles, vehiclesArpg);

        addVehicles(worldMemoryInstance.getNearVehicles(), vehiclesArpg);

        return vehiclesArpg;
    }

    private static void addVehicles(ObjectArrayList<VehicleRecordStruct> vehicles, ArpgArrayStruct vehiclesArpg) {
        for (int i = 0; i < vehicles.size(); i++)
            vehiclesArpg.add(vehicles.get(i).getArpg());
    }

    private static ArpgArrayStruct buildRemains(WorldMemoryInstance worldMemoryInstance) {

        ArpgArrayStruct remainsArpg = new ArpgArrayStruct();

        for (ObjectArrayList<RemainsRecordStruct> remains : worldMemoryInstance.getRemains().values())
            addRemains(remains, remainsArpg);

        addRemains(worldMemoryInstance.getNearRemains(), remainsArpg);

        return remainsArpg;
    }

    private static void addRemains(ObjectArrayList<RemainsRecordStruct> remains, ArpgArrayStruct remainsArpg) {
        for (int i = 0; i < remains.size(); i++)
            remainsArpg.add(remains.get(i).getArpg());
    }

    private ArpgArrayStruct buildCrimes(WorldMemoryInstance worldMemoryInstance) {

        ArpgArrayStruct crimesArpg = new ArpgArrayStruct();

        addCrimes(worldMemoryInstance.getCrimes(), crimesArpg);
        addCrimes(worldMemoryInstance.getUntoldCrimes(), crimesArpg);

        return crimesArpg;
    }

    private void addCrimes(ObjectArrayList<CrimeRecordStruct> crimes, ArpgArrayStruct crimesArpg) {
        for (int i = 0; i < crimes.size(); i++) {

            CrimeRecordStruct crimeRecordStruct = crimes.get(i);
            ArpgObjectStruct entryArpg = new ArpgObjectStruct();

            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_IDENTITY, crimeRecordStruct.getOffenderIdentity());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_OF, crimeRecordStruct.getWrongedIdentity());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_CRIME,
                    crimeManager.getCrimeHandleFromCrimeID(crimeRecordStruct.getCrimeID()).getCrimeName());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_X, crimeRecordStruct.getWorldX());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_Z, crimeRecordStruct.getWorldZ());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_DAY, crimeRecordStruct.getDay());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_WORTH, crimeRecordStruct.getWorth());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_CERTAIN, crimeRecordStruct.isCertain());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_BANISHED, crimeRecordStruct.isBanished());

            if (crimeRecordStruct.isCovered())
                entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_OUTFIT, crimeRecordStruct.getOutfit());

            crimesArpg.add(entryArpg);
        }
    }

    private static ArpgArrayStruct buildHoldings(WorldMemoryInstance worldMemoryInstance) {

        ArpgArrayStruct holdingsArpg = new ArpgArrayStruct();
        ObjectArrayList<HoldingRecordStruct> holdings = worldMemoryInstance.getHoldings();

        for (int i = 0; i < holdings.size(); i++) {

            HoldingRecordStruct holdingRecordStruct = holdings.get(i);
            ArpgObjectStruct entryArpg = new ArpgObjectStruct();

            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_IDENTITY, holdingRecordStruct.getOwnerIdentity());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_OF, holdingRecordStruct.getPlaceIdentity());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_LAND, holdingRecordStruct.isLand());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_X, holdingRecordStruct.getWorldX());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_Z, holdingRecordStruct.getWorldZ());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_REACH, holdingRecordStruct.getReachBlocks());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_PRICE, holdingRecordStruct.getPrice());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_DAY, holdingRecordStruct.getCollectedDay());
            holdingsArpg.add(entryArpg);
        }

        return holdingsArpg;
    }

    private static ArpgArrayStruct buildMaterials(WorldMemoryInstance worldMemoryInstance) {

        ArpgArrayStruct materialsArpg = new ArpgArrayStruct();
        Long2ObjectOpenHashMap<int[]> settlement2Materials = worldMemoryInstance.getSettlementMaterials();

        synchronized (settlement2Materials) {

            for (Long2ObjectMap.Entry<int[]> entry : settlement2Materials.long2ObjectEntrySet()) {

                ArpgObjectStruct entryArpg = new ArpgObjectStruct();

                entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_SETTLEMENT, entry.getLongKey());

                for (MaterialSource source : MaterialSource.VALUES)
                    entryArpg.addProperty(ArpgUtility.toEnumName(source), entry.getValue()[source.ordinal()]);

                materialsArpg.add(entryArpg);
            }
        }

        return materialsArpg;
    }

    private File resolveFile(WorldHandle worldHandle) {
        return ArpgUtility.resolveFile(
                saveManager.resolveWorldDirectory(worldHandle), EngineSetting.WORLD_SAVE_MEMORY_FILE);
    }
}
