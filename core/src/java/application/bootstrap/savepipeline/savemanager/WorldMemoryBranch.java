package application.bootstrap.savepipeline.savemanager;

import java.io.File;

import application.bootstrap.itempipeline.tooltype.MaterialSource;
import application.bootstrap.savepipeline.worldmemory.BeingMemoryStruct;
import application.bootstrap.savepipeline.worldmemory.WorldMemoryStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleMap;
import it.unimi.dsi.fastutil.longs.Long2FloatMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;

class WorldMemoryBranch extends BranchPackage {

    /*
     * What play changed in a world that code would otherwise derive, for
     * SaveManager: kept once per world in its saves, shared by every
     * character in it, read the first time the world is asked about and held
     * from then on. The file holds the epoch of the world's clock, every
     * being play changed with its regards and the names it calls others by
     * and the day they were kept, every being felled by a blow with the day it fell, every thing a
     * household keeps that a player took with the day it was taken and the
     * day its household has another, and every settlement's tally of the
     * material it used mending what players broke; every identity is kept
     * whole. An entry
     * that cannot be read is passed over, and a file that cannot be read is a
     * world play has changed nothing in yet.
     */

    // Internal
    private SaveManager saveManager;

    // Memories — by world ID, each read once
    private Int2ObjectOpenHashMap<WorldMemoryStruct> worldID2Memory;

    // Base \\

    @Override
    protected void create() {

        // Memories
        this.worldID2Memory = new Int2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {
        this.saveManager = get(SaveManager.class);
    }

    // Memory \\

    // A world's memory, read from its saves the first time it is asked for
    WorldMemoryStruct resolve(WorldHandle worldHandle) {

        WorldMemoryStruct memory = worldID2Memory.get(worldHandle.getWorldID());

        if (memory == null) {
            memory = read(worldHandle);
            worldID2Memory.put(worldHandle.getWorldID(), memory);
        }

        return memory;
    }

    // Read \\

    private WorldMemoryStruct read(WorldHandle worldHandle) {

        WorldMemoryStruct memory = new WorldMemoryStruct();
        File file = resolveFile(worldHandle);

        if (!file.isFile())
            return memory;

        ArpgObjectStruct memoryArpg = ArpgUtility.tryLoadObject(file);

        if (memoryArpg == null)
            return memory;

        if (ArpgUtility.hasNumber(memoryArpg, "epoch"))
            memory.setEpoch(memoryArpg.get("epoch").getAsLong());

        if (ArpgUtility.hasArray(memoryArpg, "beings"))
            readBeings(memoryArpg.getAsArray("beings"), memory);

        if (ArpgUtility.hasArray(memoryArpg, "fallen"))
            readFallen(memoryArpg.getAsArray("fallen"), memory);

        if (ArpgUtility.hasArray(memoryArpg, "taken"))
            readTaken(memoryArpg.getAsArray("taken"), memory);

        if (ArpgUtility.hasArray(memoryArpg, "materials"))
            readMaterials(memoryArpg.getAsArray("materials"), memory);

        return memory;
    }

    private static void readBeings(ArpgArrayStruct beingsArpg, WorldMemoryStruct memory) {

        for (int i = 0; i < beingsArpg.size(); i++) {

            if (!beingsArpg.get(i).isObject())
                continue;

            ArpgObjectStruct beingArpg = beingsArpg.get(i).getAsObject();

            if (!ArpgUtility.hasNumber(beingArpg, "identity"))
                continue;

            BeingMemoryStruct being = memory.takeBeing(beingArpg.get("identity").getAsLong());

            being.setKeptDay(ArpgUtility.hasNumber(beingArpg, "day") ? beingArpg.get("day").getAsDouble() : 0.0);

            if (ArpgUtility.hasArray(beingArpg, "regards"))
                readRegards(beingArpg.getAsArray("regards"), being);

            if (ArpgUtility.hasArray(beingArpg, "called"))
                readCalled(beingArpg.getAsArray("called"), being);
        }
    }

    private static void readRegards(ArpgArrayStruct regardsArpg, BeingMemoryStruct being) {

        for (int i = 0; i < regardsArpg.size(); i++) {

            if (!regardsArpg.get(i).isObject())
                continue;

            ArpgObjectStruct regardArpg = regardsArpg.get(i).getAsObject();

            if (ArpgUtility.hasNumber(regardArpg, "of") && ArpgUtility.hasNumber(regardArpg, "regard"))
                being.getRegards().put(regardArpg.get("of").getAsLong(), regardArpg.get("regard").getAsFloat());
        }
    }

    private static void readCalled(ArpgArrayStruct calledArpg, BeingMemoryStruct being) {

        for (int i = 0; i < calledArpg.size(); i++) {

            if (!calledArpg.get(i).isObject())
                continue;

            ArpgObjectStruct nameArpg = calledArpg.get(i).getAsObject();

            if (ArpgUtility.hasNumber(nameArpg, "of") && ArpgUtility.hasString(nameArpg, "name"))
                being.getCalledNames().put(nameArpg.get("of").getAsLong(), nameArpg.get("name").getAsString());
        }
    }

    private static void readFallen(ArpgArrayStruct fallenArpg, WorldMemoryStruct memory) {

        for (int i = 0; i < fallenArpg.size(); i++) {

            if (!fallenArpg.get(i).isObject())
                continue;

            ArpgObjectStruct entryArpg = fallenArpg.get(i).getAsObject();

            if (ArpgUtility.hasNumber(entryArpg, "identity") && ArpgUtility.hasNumber(entryArpg, "day"))
                memory.fall(entryArpg.get("identity").getAsLong(), entryArpg.get("day").getAsDouble());
        }
    }

    private static void readTaken(ArpgArrayStruct takenArpg, WorldMemoryStruct memory) {

        for (int i = 0; i < takenArpg.size(); i++) {

            if (!takenArpg.get(i).isObject())
                continue;

            ArpgObjectStruct entryArpg = takenArpg.get(i).getAsObject();

            if (ArpgUtility.hasNumber(entryArpg, "identity") && ArpgUtility.hasNumber(entryArpg, "day")
                    && ArpgUtility.hasNumber(entryArpg, "replaced"))
                memory.take(
                        entryArpg.get("identity").getAsLong(),
                        entryArpg.get("day").getAsDouble(),
                        entryArpg.get("replaced").getAsDouble());
        }
    }

    private static void readMaterials(ArpgArrayStruct materialsArpg, WorldMemoryStruct memory) {

        for (int i = 0; i < materialsArpg.size(); i++) {

            if (!materialsArpg.get(i).isObject())
                continue;

            ArpgObjectStruct entryArpg = materialsArpg.get(i).getAsObject();

            if (!ArpgUtility.hasNumber(entryArpg, "settlement"))
                continue;

            long settlement = entryArpg.get("settlement").getAsLong();

            for (MaterialSource source : MaterialSource.VALUES)
                memory.tally(settlement, source, ArpgUtility.getInt(entryArpg, ArpgUtility.toEnumName(source), 0));
        }
    }

    // Write \\

    // A world's memory as it stands written to its saves, false when it could not be
    boolean write(WorldHandle worldHandle) {

        WorldMemoryStruct memory = resolve(worldHandle);
        ArpgObjectStruct memoryArpg = new ArpgObjectStruct();

        if (memory.hasEpoch())
            memoryArpg.addProperty("epoch", memory.getEpoch());

        memoryArpg.add("beings", buildBeings(memory));
        memoryArpg.add("fallen", buildFallen(memory));
        memoryArpg.add("taken", buildTaken(memory));
        memoryArpg.add("materials", buildMaterials(memory));

        File file = resolveFile(worldHandle);

        file.getParentFile().mkdirs();

        return ArpgUtility.tryWriteObject(file, memoryArpg);
    }

    private static ArpgArrayStruct buildBeings(WorldMemoryStruct memory) {

        ArpgArrayStruct beingsArpg = new ArpgArrayStruct();

        for (Long2ObjectMap.Entry<BeingMemoryStruct> entry : memory.getBeings().long2ObjectEntrySet()) {

            BeingMemoryStruct being = entry.getValue();

            if (being.isEmpty())
                continue;

            ArpgObjectStruct beingArpg = new ArpgObjectStruct();
            beingArpg.addProperty("identity", entry.getLongKey());
            beingArpg.addProperty("day", being.getKeptDay());
            beingArpg.add("regards", buildRegards(being));
            beingArpg.add("called", buildCalled(being));
            beingsArpg.add(beingArpg);
        }

        return beingsArpg;
    }

    private static ArpgArrayStruct buildRegards(BeingMemoryStruct being) {

        ArpgArrayStruct regardsArpg = new ArpgArrayStruct();

        for (Long2FloatMap.Entry entry : being.getRegards().long2FloatEntrySet()) {

            ArpgObjectStruct regardArpg = new ArpgObjectStruct();
            regardArpg.addProperty("of", entry.getLongKey());
            regardArpg.addProperty("regard", entry.getFloatValue());
            regardsArpg.add(regardArpg);
        }

        return regardsArpg;
    }

    private static ArpgArrayStruct buildCalled(BeingMemoryStruct being) {

        ArpgArrayStruct calledArpg = new ArpgArrayStruct();

        for (Long2ObjectMap.Entry<String> entry : being.getCalledNames().long2ObjectEntrySet()) {

            ArpgObjectStruct nameArpg = new ArpgObjectStruct();
            nameArpg.addProperty("of", entry.getLongKey());
            nameArpg.addProperty("name", entry.getValue());
            calledArpg.add(nameArpg);
        }

        return calledArpg;
    }

    private static ArpgArrayStruct buildFallen(WorldMemoryStruct memory) {

        ArpgArrayStruct fallenArpg = new ArpgArrayStruct();

        for (Long2DoubleMap.Entry entry : memory.getFallenDays().long2DoubleEntrySet()) {

            ArpgObjectStruct entryArpg = new ArpgObjectStruct();
            entryArpg.addProperty("identity", entry.getLongKey());
            entryArpg.addProperty("day", entry.getDoubleValue());
            fallenArpg.add(entryArpg);
        }

        return fallenArpg;
    }

    private static ArpgArrayStruct buildTaken(WorldMemoryStruct memory) {

        ArpgArrayStruct takenArpg = new ArpgArrayStruct();

        for (Long2DoubleMap.Entry entry : memory.getTakenDays().long2DoubleEntrySet()) {

            ArpgObjectStruct entryArpg = new ArpgObjectStruct();
            entryArpg.addProperty("identity", entry.getLongKey());
            entryArpg.addProperty("day", entry.getDoubleValue());
            entryArpg.addProperty("replaced", memory.getReplacedDay(entry.getLongKey()));
            takenArpg.add(entryArpg);
        }

        return takenArpg;
    }

    private static ArpgArrayStruct buildMaterials(WorldMemoryStruct memory) {

        ArpgArrayStruct materialsArpg = new ArpgArrayStruct();

        synchronized (memory.getSettlementMaterials()) {

            for (Long2ObjectMap.Entry<int[]> entry : memory.getSettlementMaterials().long2ObjectEntrySet()) {

                ArpgObjectStruct entryArpg = new ArpgObjectStruct();
                entryArpg.addProperty("settlement", entry.getLongKey());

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
