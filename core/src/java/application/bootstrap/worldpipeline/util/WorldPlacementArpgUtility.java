package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public final class WorldPlacementArpgUtility extends EngineUtility {

    /*
     * The one reader and writer of a world's hand-picked placements in its
     * companion file. Each entry names its "kind", settlement or construct,
     * the "name" of what it stands up, an optional "architecture" a
     * settlement is built in, an optional numbered "layout" a settlement is
     * planned from, the block column "x" and "z" it stands at, the
     * clockwise quarter turns "rotation" a construct takes, the block "y" a
     * player's construct stands at, and a camera's
     * view: the "height" above the ground it looks out from, its "yaw" and
     * its "pitch". Every optional field left at its default is not written.
     */

    // Read \\

    public static ObjectArrayList<WorldPlacementStruct> parsePlacements(ArpgObjectStruct worldArpg, String worldName) {

        ObjectArrayList<WorldPlacementStruct> placements = new ObjectArrayList<>();

        if (!ArpgUtility.hasArray(worldArpg, WorldSetting.WORLD_PLACEMENT_KEY_PLACEMENTS))
            return placements;

        ArpgArrayStruct placementsArpg = worldArpg.getAsArray(WorldSetting.WORLD_PLACEMENT_KEY_PLACEMENTS);

        for (int i = 0; i < placementsArpg.size(); i++)
            placements.add(parsePlacement(placementsArpg.get(i).getAsObject(), worldName));

        return placements;
    }

    private static WorldPlacementStruct parsePlacement(ArpgObjectStruct placementArpg, String worldName) {

        WorldPlacementKind kind = ArpgUtility.toEnum(
                ArpgUtility.validateString(placementArpg, WorldSetting.WORLD_PLACEMENT_KEY_KIND),
                WorldPlacementKind.class);
        String name = ArpgUtility.validateString(placementArpg, WorldSetting.WORLD_PLACEMENT_KEY_NAME);
        int quarterTurns = ArpgUtility.getInt(placementArpg, WorldSetting.WORLD_PLACEMENT_KEY_ROTATION, 0);
        int layout = ArpgUtility.getInt(placementArpg, WorldSetting.WORLD_PLACEMENT_KEY_LAYOUT,
                WorldSetting.WORLD_PLACEMENT_LAYOUT_CELL);
        float height = ArpgUtility.getFloat(placementArpg, WorldSetting.WORLD_PLACEMENT_KEY_HEIGHT, 0f);
        float yaw = ArpgUtility.getFloat(placementArpg, WorldSetting.WORLD_PLACEMENT_KEY_YAW, 0f);
        float pitch = ArpgUtility.getFloat(placementArpg, WorldSetting.WORLD_PLACEMENT_KEY_PITCH, 0f);

        if (quarterTurns < 0 || quarterTurns >= WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT)
            throwException("World \"" + worldName + "\" placement of \"" + name + "\" has rotation " + quarterTurns
                    + " — rotation must be between 0 and " + (WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT - 1)
                    + " clockwise quarter turns.");

        if (layout < WorldSetting.WORLD_PLACEMENT_LAYOUT_CELL || layout > WorldSetting.WORLD_PLACEMENT_LAYOUT_MAX)
            throwException("World \"" + worldName + "\" placement of \"" + name + "\" has layout " + layout
                    + " — layout must be between " + WorldSetting.WORLD_PLACEMENT_LAYOUT_CELL + " and "
                    + WorldSetting.WORLD_PLACEMENT_LAYOUT_MAX + ", 0 growing the layout its cell would.");

        if (height < 0f || height > WorldSetting.MENU_CAMERA_HEIGHT_MAX)
            throwException("World \"" + worldName + "\" placement of \"" + name + "\" has height " + height
                    + " — height must be between 0 and " + WorldSetting.MENU_CAMERA_HEIGHT_MAX
                    + " blocks above the ground.");

        if (yaw < 0f || yaw >= WorldSetting.MENU_CAMERA_YAW_TURN)
            throwException("World \"" + worldName + "\" placement of \"" + name + "\" has yaw " + yaw
                    + " — yaw must be at least 0 and below " + WorldSetting.MENU_CAMERA_YAW_TURN + " degrees.");

        if (Math.abs(pitch) > EngineSetting.CAMERA_MAX_PITCH_DEGREES)
            throwException("World \"" + worldName + "\" placement of \"" + name + "\" has pitch " + pitch
                    + " — pitch must be between " + -EngineSetting.CAMERA_MAX_PITCH_DEGREES + " and "
                    + EngineSetting.CAMERA_MAX_PITCH_DEGREES + " degrees.");

        return new WorldPlacementStruct(
                kind,
                name,
                ArpgUtility.getString(placementArpg, WorldSetting.WORLD_PLACEMENT_KEY_ARCHITECTURE, ""),
                layout,
                ArpgUtility.validateInt(placementArpg, WorldSetting.WORLD_PLACEMENT_KEY_X),
                ArpgUtility.validateInt(placementArpg, WorldSetting.WORLD_PLACEMENT_KEY_Z),
                quarterTurns,
                ArpgUtility.getInt(placementArpg, WorldSetting.WORLD_PLACEMENT_KEY_Y,
                WorldSetting.WORLD_PLACEMENT_ANCHOR_Y_GROUND),
                height,
                yaw,
                pitch,
                null);
    }

    // Write \\

    public static void writePlacements(ArpgObjectStruct worldArpg, WorldPlacementStruct[] placements) {

        ArpgArrayStruct placementsArpg = new ArpgArrayStruct();

        for (int i = 0; i < placements.length; i++)
            placementsArpg.add(toArpg(placements[i]));

        worldArpg.remove(WorldSetting.WORLD_PLACEMENT_KEY_PLACEMENTS);
        worldArpg.add(WorldSetting.WORLD_PLACEMENT_KEY_PLACEMENTS, placementsArpg);
    }

    private static ArpgObjectStruct toArpg(WorldPlacementStruct worldPlacementStruct) {

        ArpgObjectStruct placementArpg = new ArpgObjectStruct();

        placementArpg.addProperty(WorldSetting.WORLD_PLACEMENT_KEY_KIND,
                ArpgUtility.toEnumName(worldPlacementStruct.getKind()));
        placementArpg.addProperty(WorldSetting.WORLD_PLACEMENT_KEY_NAME, worldPlacementStruct.getName());

        if (worldPlacementStruct.hasArchitecture())
            placementArpg.addProperty(WorldSetting.WORLD_PLACEMENT_KEY_ARCHITECTURE,
                    worldPlacementStruct.getArchitectureName());

        if (worldPlacementStruct.hasLayout())
            placementArpg.addProperty(WorldSetting.WORLD_PLACEMENT_KEY_LAYOUT, worldPlacementStruct.getLayout());

        placementArpg.addProperty(WorldSetting.WORLD_PLACEMENT_KEY_X, worldPlacementStruct.getWorldX());
        placementArpg.addProperty(WorldSetting.WORLD_PLACEMENT_KEY_Z, worldPlacementStruct.getWorldZ());

        if (worldPlacementStruct.hasAnchorY())
            placementArpg.addProperty(WorldSetting.WORLD_PLACEMENT_KEY_Y, worldPlacementStruct.getAnchorY());

        if (worldPlacementStruct.getQuarterTurns() != 0)
            placementArpg.addProperty(WorldSetting.WORLD_PLACEMENT_KEY_ROTATION,
                    worldPlacementStruct.getQuarterTurns());

        if (worldPlacementStruct.getHeight() != 0f)
            placementArpg.addProperty(WorldSetting.WORLD_PLACEMENT_KEY_HEIGHT, worldPlacementStruct.getHeight());

        if (worldPlacementStruct.getYaw() != 0f)
            placementArpg.addProperty(WorldSetting.WORLD_PLACEMENT_KEY_YAW, worldPlacementStruct.getYaw());

        if (worldPlacementStruct.getPitch() != 0f)
            placementArpg.addProperty(WorldSetting.WORLD_PLACEMENT_KEY_PITCH, worldPlacementStruct.getPitch());

        return placementArpg;
    }
}
