package application.bootstrap.savepipeline.savemanager;

import java.io.File;

import application.bootstrap.itempipeline.tooltype.MaterialSource;
import application.bootstrap.savepipeline.SaveSetting;
import application.bootstrap.savepipeline.worldmemory.BeingMemoryStruct;
import application.bootstrap.savepipeline.worldmemory.WorldMemoryInstance;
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
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

class WorldMemoryBranch extends BranchPackage {

    /*
     * What play changed in a world that code would otherwise derive, for SaveManager: kept once per world in its saves,
     * shared by every character in it, read the first time the world is asked about and held from then on. The file
     * holds the epoch of the world's clock, every being play changed with its regards and the names it calls others by
     * and the day they were kept, every being felled by a blow with the day it fell, every thing a household keeps that
     * a player took with the day it was taken and the day its household has another, and every settlement's tally of
     * the material it used mending what players broke; every identity is kept whole. An entry that cannot be read is
     * passed over, and a file that cannot be read is a world play has changed nothing in yet.
     */

    // Internal
    private SaveManager saveManager;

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
        this.saveManager = get(SaveManager.class);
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

        if (ArpgUtility.hasNumber(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_EPOCH))
            worldMemoryInstance.setEpoch(memoryArpg.get(SaveSetting.WORLD_MEMORY_KEY_EPOCH).getAsLong());

        if (ArpgUtility.hasArray(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_BEINGS))
            readBeings(memoryArpg.getAsArray(SaveSetting.WORLD_MEMORY_KEY_BEINGS), worldMemoryInstance);

        if (ArpgUtility.hasArray(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_FALLEN))
            readFallen(memoryArpg.getAsArray(SaveSetting.WORLD_MEMORY_KEY_FALLEN), worldMemoryInstance);

        if (ArpgUtility.hasArray(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_TAKEN))
            readTaken(memoryArpg.getAsArray(SaveSetting.WORLD_MEMORY_KEY_TAKEN), worldMemoryInstance);

        if (ArpgUtility.hasArray(memoryArpg, SaveSetting.WORLD_MEMORY_KEY_MATERIALS))
            readMaterials(memoryArpg.getAsArray(SaveSetting.WORLD_MEMORY_KEY_MATERIALS), worldMemoryInstance);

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

        if (worldMemoryInstance.hasEpoch())
            memoryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_EPOCH, worldMemoryInstance.getEpoch());

        memoryArpg.add(SaveSetting.WORLD_MEMORY_KEY_BEINGS, buildBeings(worldMemoryInstance));
        memoryArpg.add(SaveSetting.WORLD_MEMORY_KEY_FALLEN, buildFallen(worldMemoryInstance));
        memoryArpg.add(SaveSetting.WORLD_MEMORY_KEY_TAKEN, buildTaken(worldMemoryInstance));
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

    private static ArpgArrayStruct buildFallen(WorldMemoryInstance worldMemoryInstance) {

        ArpgArrayStruct fallenArpg = new ArpgArrayStruct();

        for (Long2DoubleMap.Entry entry : worldMemoryInstance.getFallenDays().long2DoubleEntrySet()) {

            ArpgObjectStruct entryArpg = new ArpgObjectStruct();

            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_IDENTITY, entry.getLongKey());
            entryArpg.addProperty(SaveSetting.WORLD_MEMORY_KEY_DAY, entry.getDoubleValue());
            fallenArpg.add(entryArpg);
        }

        return fallenArpg;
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
