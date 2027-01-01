package editor.bootstrap.constructeditorpipeline.constructeditormanager;

import application.bootstrap.furnishingpipeline.FurnishingSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.Coordinate3Long;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ConstructPlaceBranch extends BranchPackage {

    /*
     * Makes, finds and takes away the furniture and NPCs a layer places, as
     * the construct format holds them: a furnishing names its table, the
     * "corner" of its item's model grid in sub-voxels from the origin, its
     * "spin" in quarter turns and the "loot" a container drawn there is
     * found filled with; a spawn names its "npc" and the block it stands in
     * as an "offset" from the origin. Both are placed by the block they stand
     * in, measured from the construct's corner, so the editor finds them by
     * the cell the pointer strikes. Entries are never changed in place.
     */

    // Make \\

    ArpgObjectStruct createFurnishing(
            String table,
            String lootTable,
            String filling,
            int spin,
            long cell,
            int[] origin) {

        ArpgObjectStruct entry = new ArpgObjectStruct();
        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        entry.addProperty(FurnishingSetting.FURNISHING_KEY_FURNISHING, table);
        entry.add(FurnishingSetting.FURNISHING_KEY_CORNER, toVector(
                (Coordinate3Long.unpackX(cell) - origin[EngineSetting.AXIS_X]) * resolution,
                (Coordinate3Long.unpackY(cell) - origin[EngineSetting.AXIS_Y]) * resolution,
                (Coordinate3Long.unpackZ(cell) - origin[EngineSetting.AXIS_Z]) * resolution));

        if (spin != 0)
            entry.addProperty(FurnishingSetting.FURNISHING_KEY_SPIN, (long) spin);

        if (!lootTable.isEmpty())
            entry.addProperty(FurnishingSetting.FURNISHING_KEY_LOOT, lootTable);

        if (!filling.isEmpty())
            entry.addProperty(FurnishingSetting.FURNISHING_KEY_FILLING, filling);

        return entry;
    }

    ArpgObjectStruct createSpawn(String npc, long cell, int[] origin) {

        ArpgObjectStruct entry = new ArpgObjectStruct();

        entry.addProperty(WorldSetting.CONSTRUCT_KEY_NPC, npc);
        entry.add(WorldSetting.CONSTRUCT_KEY_OFFSET, toVector(
                Coordinate3Long.unpackX(cell) - origin[EngineSetting.AXIS_X],
                Coordinate3Long.unpackY(cell) - origin[EngineSetting.AXIS_Y],
                Coordinate3Long.unpackZ(cell) - origin[EngineSetting.AXIS_Z]));

        return entry;
    }

    private ArpgArrayStruct toVector(int x, int y, int z) {

        ArpgArrayStruct vector = new ArpgArrayStruct();

        vector.add((long) x);
        vector.add((long) y);
        vector.add((long) z);

        return vector;
    }

    // Find \\

    long resolveCell(ArpgObjectStruct entry, int[] origin) {

        boolean furnishing = entry.has(FurnishingSetting.FURNISHING_KEY_CORNER);
        String key = furnishing ? FurnishingSetting.FURNISHING_KEY_CORNER : WorldSetting.CONSTRUCT_KEY_OFFSET;

        if (!ArpgUtility.hasArray(entry, key) || entry.getAsArray(key).size() != EngineSetting.AXIS_COUNT)
            return Long.MIN_VALUE;

        ArpgArrayStruct vector = entry.getAsArray(key);
        int scale = furnishing ? EngineSetting.SUB_VOXEL_RESOLUTION : 1;
        int x = Math.floorDiv(vector.get(0).getAsInt(), scale) + origin[EngineSetting.AXIS_X];
        int y = Math.floorDiv(vector.get(1).getAsInt(), scale) + origin[EngineSetting.AXIS_Y];
        int z = Math.floorDiv(vector.get(EngineSetting.AXIS_Z).getAsInt(), scale) + origin[EngineSetting.AXIS_Z];

        return x < 0 || y < 0 || z < 0 ? Long.MIN_VALUE : Coordinate3Long.pack(x, y, z);
    }

    ArpgObjectStruct find(ObjectArrayList<ArpgObjectStruct> entries, long cell, int[] origin) {

        for (int i = 0; i < entries.size(); i++)
            if (resolveCell(entries.get(i), origin) == cell)
                return entries.get(i);

        return null;
    }

    boolean remove(ObjectArrayList<ArpgObjectStruct> entries, long cell, int[] origin) {

        boolean removed = false;

        for (int i = entries.size() - 1; i >= 0; i--)
            if (resolveCell(entries.get(i), origin) == cell) {
                entries.remove(i);
                removed = true;
            }

        return removed;
    }
}
