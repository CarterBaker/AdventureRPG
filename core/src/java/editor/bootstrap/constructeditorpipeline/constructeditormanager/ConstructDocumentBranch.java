package editor.bootstrap.constructeditorpipeline.constructeditormanager;

import application.bootstrap.worldpipeline.WorldSetting;
import editor.bootstrap.constructeditorpipeline.ConstructEditorSetting;
import editor.bootstrap.constructeditorpipeline.constructeditor.ConstructEditorPartInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.Coordinate3Long;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ConstructDocumentBranch extends BranchPackage {

    /*
     * Reads a construct's entry into the layers the Construct Editor paints
     * and writes them back, the one place the editor speaks the construct
     * format. The construct's own "layers", "blocks", "furnishings" and
     * "spawns" read as its first layer, then every one of its "parts" as a
     * layer above it in order. Every block a layer lays is one cell, keyed by
     * its position from the corner, holding the block entry it is laid with
     * (block, slot, shape, facing, spin, covering, coverage, content); a
     * later entry overwrites an earlier one at the same cell, as
     * ConstructBuilder reads them, and one laid below zero is dropped, as no
     * layer row can lay it. Written back, every layer becomes a part, lowest
     * first, sharing one palette keyed by single characters, every entry the
     * construct already keyed keeping its key, its blocks as layer rows from
     * the corner; the construct's own layers, blocks, furnishings and spawns
     * are folded into its parts. Entries are never changed in place: an edit
     * lays a new one.
     */

    // Read \\

    void read(ArpgObjectStruct constructArpg, ObjectArrayList<ConstructEditorPartInstance> parts, int[] origin) {

        parts.clear();

        int[] authored = readVector(constructArpg, WorldSetting.CONSTRUCT_KEY_ORIGIN);

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
            origin[axis] = authored != null ? authored[axis] : 0;

        Object2ObjectOpenHashMap<String, ArpgObjectStruct> key2Entry = readPalette(constructArpg);

        if (isHoldingContent(constructArpg) || !ArpgUtility.hasArray(constructArpg, WorldSetting.CONSTRUCT_KEY_PARTS))
            parts.add(readPart(constructArpg, ConstructEditorSetting.CONSTRUCT_EDITOR_FIRST_LAYER_NAME, key2Entry));

        if (!ArpgUtility.hasArray(constructArpg, WorldSetting.CONSTRUCT_KEY_PARTS))
            return;

        for (ArpgElementStruct part : constructArpg.getAsArray(WorldSetting.CONSTRUCT_KEY_PARTS))
            parts.add(
                    readPart(
                            part.getAsObject(),
                            ArpgUtility.getString(
                                    part.getAsObject(), WorldSetting.CONSTRUCT_KEY_NAME,
                                    ConstructEditorSetting.CONSTRUCT_EDITOR_LAYER_NAME),
                            key2Entry));
    }

    private boolean isHoldingContent(ArpgObjectStruct arpg) {
        return ArpgUtility.hasArray(arpg, WorldSetting.CONSTRUCT_KEY_LAYERS)
                || ArpgUtility.hasArray(arpg, WorldSetting.CONSTRUCT_KEY_BLOCKS)
                || ArpgUtility.hasArray(arpg, WorldSetting.CONSTRUCT_KEY_FURNISHINGS)
                || ArpgUtility.hasArray(arpg, WorldSetting.CONSTRUCT_KEY_SPAWNS);
    }

    private ConstructEditorPartInstance readPart(
            ArpgObjectStruct partArpg,
            String name,
            Object2ObjectOpenHashMap<String, ArpgObjectStruct> key2Entry) {

        ConstructEditorPartInstance constructEditorPartInstance = create(ConstructEditorPartInstance.class);

        constructEditorPartInstance.constructor(
                name, ArpgUtility.getFloat(partArpg, WorldSetting.CONSTRUCT_KEY_CHANCE, 1f));

        Long2ObjectOpenHashMap<ArpgObjectStruct> cells = constructEditorPartInstance.getCells();

        if (ArpgUtility.hasArray(partArpg, WorldSetting.CONSTRUCT_KEY_LAYERS))
            for (ArpgElementStruct layer : partArpg.getAsArray(WorldSetting.CONSTRUCT_KEY_LAYERS))
                readLayer(layer.getAsObject(), key2Entry, cells);

        if (ArpgUtility.hasArray(partArpg, WorldSetting.CONSTRUCT_KEY_BLOCKS))
            for (ArpgElementStruct block : partArpg.getAsArray(WorldSetting.CONSTRUCT_KEY_BLOCKS))
                readBlock(block.getAsObject(), key2Entry, cells);

        readEntries(partArpg, WorldSetting.CONSTRUCT_KEY_FURNISHINGS, constructEditorPartInstance.getFurnishings());
        readEntries(partArpg, WorldSetting.CONSTRUCT_KEY_SPAWNS, constructEditorPartInstance.getSpawns());

        return constructEditorPartInstance;
    }

    private void readEntries(ArpgObjectStruct partArpg, String key, ObjectArrayList<ArpgObjectStruct> out) {

        if (!ArpgUtility.hasArray(partArpg, key))
            return;

        for (ArpgElementStruct entry : partArpg.getAsArray(key))
            if (entry.isObject())
                out.add(entry.getAsObject().deepCopy());
    }

    private Object2ObjectOpenHashMap<String, ArpgObjectStruct> readPalette(ArpgObjectStruct constructArpg) {

        Object2ObjectOpenHashMap<String, ArpgObjectStruct> key2Entry = new Object2ObjectOpenHashMap<>();

        if (!ArpgUtility.hasObject(constructArpg, WorldSetting.CONSTRUCT_KEY_PALETTE))
            return key2Entry;

        ArpgObjectStruct paletteArpg = constructArpg.getAsObject(WorldSetting.CONSTRUCT_KEY_PALETTE);

        for (String key : paletteArpg.keySet())
            if (ArpgUtility.hasObject(paletteArpg, key))
                key2Entry.put(key, paletteArpg.getAsObject(key).deepCopy());

        return key2Entry;
    }

    private void readLayer(
            ArpgObjectStruct layerArpg,
            Object2ObjectOpenHashMap<String, ArpgObjectStruct> key2Entry,
            Long2ObjectOpenHashMap<ArpgObjectStruct> cells) {

        if (!ArpgUtility.hasArray(layerArpg, WorldSetting.CONSTRUCT_KEY_ROWS))
            return;

        int baseY = ArpgUtility.getInt(layerArpg, WorldSetting.CONSTRUCT_KEY_Y, 0);
        int height = ArpgUtility.getInt(layerArpg, WorldSetting.CONSTRUCT_KEY_HEIGHT, 1);
        ArpgArrayStruct rows = layerArpg.getAsArray(WorldSetting.CONSTRUCT_KEY_ROWS);

        for (int y = Math.max(0, baseY); y < baseY + height; y++)
            for (int z = 0; z < rows.size(); z++)
                readRow(rows.get(z).getAsString(), y, z, key2Entry, cells);
    }

    private void readRow(
            String row,
            int y,
            int z,
            Object2ObjectOpenHashMap<String, ArpgObjectStruct> key2Entry,
            Long2ObjectOpenHashMap<ArpgObjectStruct> cells) {
        for (int x = 0; x < row.length(); x++) {

            ArpgObjectStruct entry = key2Entry.get(String.valueOf(row.charAt(x)));

            if (entry != null)
                cells.put(Coordinate3Long.pack(x, y, z), entry);
        }
    }

    private void readBlock(
            ArpgObjectStruct blockArpg,
            Object2ObjectOpenHashMap<String, ArpgObjectStruct> key2Entry,
            Long2ObjectOpenHashMap<ArpgObjectStruct> cells) {

        ArpgObjectStruct entry = blockArpg.has(WorldSetting.CONSTRUCT_KEY_PALETTE)
                ? key2Entry.get(blockArpg.get(WorldSetting.CONSTRUCT_KEY_PALETTE).getAsString())
                : toCellEntry(blockArpg);

        if (entry == null)
            return;

        int[] from = readVector(
                blockArpg,
                blockArpg.has(WorldSetting.CONSTRUCT_KEY_POSITION)
                        ? WorldSetting.CONSTRUCT_KEY_POSITION
                        : WorldSetting.CONSTRUCT_KEY_FROM);
        int[] to = readVector(
                blockArpg,
                blockArpg.has(WorldSetting.CONSTRUCT_KEY_POSITION)
                        ? WorldSetting.CONSTRUCT_KEY_POSITION
                        : WorldSetting.CONSTRUCT_KEY_TO);

        if (from == null || to == null || Math.min(from[EngineSetting.AXIS_X], to[EngineSetting.AXIS_X]) < 0
                || Math.min(from[EngineSetting.AXIS_Y], to[EngineSetting.AXIS_Y]) < 0
                || Math.min(from[EngineSetting.AXIS_Z], to[EngineSetting.AXIS_Z]) < 0)
            return;

        int minX = Math.min(from[EngineSetting.AXIS_X], to[EngineSetting.AXIS_X]);
        int minY = Math.min(from[EngineSetting.AXIS_Y], to[EngineSetting.AXIS_Y]);
        int minZ = Math.min(from[EngineSetting.AXIS_Z], to[EngineSetting.AXIS_Z]);
        int maxX = Math.max(from[EngineSetting.AXIS_X], to[EngineSetting.AXIS_X]);
        int maxY = Math.max(from[EngineSetting.AXIS_Y], to[EngineSetting.AXIS_Y]);
        int maxZ = Math.max(from[EngineSetting.AXIS_Z], to[EngineSetting.AXIS_Z]);

        for (int y = minY; y <= maxY; y++)
            for (int z = minZ; z <= maxZ; z++)
                for (int x = minX; x <= maxX; x++)
                    cells.put(Coordinate3Long.pack(x, y, z), entry);
    }

    private ArpgObjectStruct toCellEntry(ArpgObjectStruct blockArpg) {

        ArpgObjectStruct entry = blockArpg.deepCopy();

        entry.remove(WorldSetting.CONSTRUCT_KEY_POSITION);
        entry.remove(WorldSetting.CONSTRUCT_KEY_FROM);
        entry.remove(WorldSetting.CONSTRUCT_KEY_TO);

        return entry;
    }

    private int[] readVector(ArpgObjectStruct arpg, String key) {

        if (!ArpgUtility.hasArray(arpg, key) || arpg.getAsArray(key).size() != EngineSetting.AXIS_COUNT)
            return null;

        ArpgArrayStruct vector = arpg.getAsArray(key);

        return new int[] { vector.get(EngineSetting.AXIS_X).getAsInt(),
                vector.get(EngineSetting.AXIS_Y).getAsInt(),
                vector.get(EngineSetting.AXIS_Z).getAsInt() };
    }

    // Write \\

    boolean write(ArpgObjectStruct constructArpg, ObjectArrayList<ConstructEditorPartInstance> parts, int[] origin) {

        Object2ObjectOpenHashMap<String, String> text2Key = new Object2ObjectOpenHashMap<>();
        ArpgObjectStruct paletteArpg = new ArpgObjectStruct();

        if (!keyEntries(constructArpg, parts, text2Key, paletteArpg))
            return false;

        ArpgArrayStruct partsArpg = new ArpgArrayStruct();

        for (int i = 0; i < parts.size(); i++)
            partsArpg.add(writePart(parts.get(i), text2Key));

        writeOrigin(constructArpg, origin);
        constructArpg.add(WorldSetting.CONSTRUCT_KEY_PALETTE, paletteArpg);
        constructArpg.remove(WorldSetting.CONSTRUCT_KEY_LAYERS);
        constructArpg.remove(WorldSetting.CONSTRUCT_KEY_BLOCKS);
        constructArpg.remove(WorldSetting.CONSTRUCT_KEY_FURNISHINGS);
        constructArpg.remove(WorldSetting.CONSTRUCT_KEY_SPAWNS);
        constructArpg.add(WorldSetting.CONSTRUCT_KEY_PARTS, partsArpg);

        return true;
    }

    private ArpgObjectStruct writePart(
            ConstructEditorPartInstance constructEditorPartInstance,
            Object2ObjectOpenHashMap<String, String> text2Key) {

        ArpgObjectStruct partArpg = new ArpgObjectStruct();

        partArpg.addProperty(WorldSetting.CONSTRUCT_KEY_NAME, constructEditorPartInstance.getName());

        if (constructEditorPartInstance.getChance() < 1f)
            partArpg.addProperty(WorldSetting.CONSTRUCT_KEY_CHANCE, constructEditorPartInstance.getChance());

        partArpg.add(WorldSetting.CONSTRUCT_KEY_LAYERS, writeLayers(constructEditorPartInstance.getCells(), text2Key));
        writeEntries(partArpg, WorldSetting.CONSTRUCT_KEY_FURNISHINGS, constructEditorPartInstance.getFurnishings());
        writeEntries(partArpg, WorldSetting.CONSTRUCT_KEY_SPAWNS, constructEditorPartInstance.getSpawns());

        return partArpg;
    }

    private void writeEntries(ArpgObjectStruct partArpg, String key, ObjectArrayList<ArpgObjectStruct> entries) {

        if (entries.isEmpty())
            return;

        ArpgArrayStruct entriesArpg = new ArpgArrayStruct();

        for (int i = 0; i < entries.size(); i++)
            entriesArpg.add(entries.get(i).deepCopy());

        partArpg.add(key, entriesArpg);
    }

    private boolean keyEntries(
            ArpgObjectStruct constructArpg,
            ObjectArrayList<ConstructEditorPartInstance> parts,
            Object2ObjectOpenHashMap<String, String> text2Key,
            ArpgObjectStruct paletteArpg) {

        Object2ObjectOpenHashMap<String, String> text2OldKey = new Object2ObjectOpenHashMap<>();
        Object2ObjectOpenHashMap<String, ArpgObjectStruct> key2Entry = new Object2ObjectOpenHashMap<>();
        ObjectArrayList<ArpgObjectStruct> fresh = new ObjectArrayList<>();
        ObjectArrayList<String> usedKeys = new ObjectArrayList<>();

        for (Object2ObjectOpenHashMap.Entry<String, ArpgObjectStruct> keyed : readPalette(constructArpg)
                .object2ObjectEntrySet())
            text2OldKey.put(ArpgUtility.formatCompactText(keyed.getValue()), keyed.getKey());

        for (int i = 0; i < parts.size(); i++)
            for (Long2ObjectMap.Entry<ArpgObjectStruct> cell : parts.get(i).getCells().long2ObjectEntrySet()) {

                String text = ArpgUtility.formatCompactText(cell.getValue());

                if (text2Key.containsKey(text))
                    continue;

                String oldKey = text2OldKey.get(text);

                if (oldKey == null) {
                    text2Key.put(text, null);
                    fresh.add(cell.getValue());
                    continue;
                }

                text2Key.put(text, oldKey);
                key2Entry.put(oldKey, cell.getValue());
                usedKeys.add(oldKey);
            }

        String pool = ConstructEditorSetting.CONSTRUCT_EDITOR_PALETTE_KEYS;
        int next = 0;

        for (int i = 0; i < fresh.size(); i++) {

            while (next < pool.length() && usedKeys.contains(String.valueOf(pool.charAt(next))))
                next++;

            if (next >= pool.length())
                return false;

            String key = String.valueOf(pool.charAt(next++));

            usedKeys.add(key);
            key2Entry.put(key, fresh.get(i));
            text2Key.put(ArpgUtility.formatCompactText(fresh.get(i)), key);
        }

        usedKeys.sort(null);

        for (int i = 0; i < usedKeys.size(); i++)
            paletteArpg.add(usedKeys.get(i), key2Entry.get(usedKeys.get(i)).deepCopy());

        return true;
    }

    private void writeOrigin(ArpgObjectStruct constructArpg, int[] origin) {

        if (!constructArpg.has(WorldSetting.CONSTRUCT_KEY_ORIGIN) && origin[EngineSetting.AXIS_X] == 0
                && origin[EngineSetting.AXIS_Y] == 0 && origin[EngineSetting.AXIS_Z] == 0)
            return;

        ArpgArrayStruct originArpg = new ArpgArrayStruct();

        originArpg.add((long) origin[EngineSetting.AXIS_X]);
        originArpg.add((long) origin[EngineSetting.AXIS_Y]);
        originArpg.add((long) origin[EngineSetting.AXIS_Z]);
        constructArpg.add(WorldSetting.CONSTRUCT_KEY_ORIGIN, originArpg);
    }

    private ArpgArrayStruct writeLayers(
            Long2ObjectOpenHashMap<ArpgObjectStruct> cells,
            Object2ObjectOpenHashMap<String, String> text2Key) {

        ArpgArrayStruct layers = new ArpgArrayStruct();

        if (cells.isEmpty())
            return layers;

        int maxX = 0;
        int maxY = 0;
        int maxZ = 0;

        for (long cell : cells.keySet()) {
            maxX = Math.max(maxX, Coordinate3Long.unpackX(cell));
            maxY = Math.max(maxY, Coordinate3Long.unpackY(cell));
            maxZ = Math.max(maxZ, Coordinate3Long.unpackZ(cell));
        }

        StringBuilder rowStringBuilder = new StringBuilder();

        for (int y = 0; y <= maxY; y++) {

            ArpgArrayStruct rows = new ArpgArrayStruct();
            int lastRow = 0;

            for (int z = 0; z <= maxZ; z++) {

                rowStringBuilder.setLength(0);

                for (int x = 0; x <= maxX; x++) {

                    ArpgObjectStruct entry = cells.get(Coordinate3Long.pack(x, y, z));

                    rowStringBuilder.append(entry == null
                            ? WorldSetting.CONSTRUCT_LAYER_SKIP_CHARACTER
                            : text2Key.get(ArpgUtility.formatCompactText(entry)).charAt(0));
                }

                String trimmed = rowStringBuilder.toString().stripTrailing();

                rows.add(trimmed);

                if (!trimmed.isEmpty())
                    lastRow = rows.size();
            }

            if (lastRow == 0)
                continue;

            while (rows.size() > lastRow)
                rows.remove(rows.size() - 1);

            ArpgObjectStruct layer = new ArpgObjectStruct();

            layer.addProperty(WorldSetting.CONSTRUCT_KEY_Y, (long) y);
            layer.add(WorldSetting.CONSTRUCT_KEY_ROWS, rows);
            layers.add(layer);
        }

        return layers;
    }
}
