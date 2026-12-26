package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemActionStruct;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcDoorBranch extends BranchPackage {

    /*
     * The doors NPCs go through, for NpcManager. open() swings one ajar for whoever comes to it, or keeps it so for the
     * next, and advance() shuts each again once nobody has come to it for NPC_DOOR_OPEN_SECONDS and no player stands in
     * it. The door itself never changes: it stands where it stood, stops nobody while it is ajar, and nothing of it is
     * saved. One a player opened is left as it is, and one a player turns while it is ajar is theirs from then on.
     */

    // Internal
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private SoundCueManager soundCueManager;
    private NpcSteerBranch npcSteerBranch;

    // Doors
    private ObjectArrayList<WorldItemInstance> doorWorldItemInstances;
    private ObjectArrayList<WorldItemInstance> swungWorldItemInstances;
    private FloatArrayList openSeconds;

    // Scratch
    private Vector3 offsetScratch;
    private WorldPositionStruct placeWorldPositionStruct;

    // Internal \\

    @Override
    protected void create() {

        // Doors
        this.doorWorldItemInstances = new ObjectArrayList<>();
        this.swungWorldItemInstances = new ObjectArrayList<>();
        this.openSeconds = new FloatArrayList();

        // Scratch
        this.offsetScratch = new Vector3();
        this.placeWorldPositionStruct = new WorldPositionStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.soundCueManager = get(SoundCueManager.class);
        this.npcSteerBranch = get(NpcSteerBranch.class);
    }

    // Open \\

    void open(EntityInstance entityInstance, WorldItemInstance worldItemInstance) {

        int open = doorWorldItemInstances.indexOf(worldItemInstance);

        if (open >= 0) {
            openSeconds.set(open, EntitySetting.NPC_DOOR_OPEN_SECONDS);
            return;
        }

        if (worldItemInstance.getItemDefinitionHandle().isPickedUpAsOther()
                || !worldItemPlacementSystem.isPlaced(worldItemInstance))
            return;

        WorldItemInstance swungWorldItemInstance = worldItemPlacementSystem.swingItem(worldItemInstance);

        if (swungWorldItemInstance == null)
            return;

        doorWorldItemInstances.add(worldItemInstance);
        swungWorldItemInstances.add(swungWorldItemInstance);
        openSeconds.add(EntitySetting.NPC_DOOR_OPEN_SECONDS);
        playCue(worldItemInstance, entityInstance.getWorldHandle());
    }

    // Shut \\

    void advance(ObjectArrayList<EntityInstance> players, float deltaTime) {
        for (int i = doorWorldItemInstances.size() - 1; i >= 0; i--) {

            WorldItemInstance worldItemInstance = doorWorldItemInstances.get(i);
            boolean placed = worldItemPlacementSystem.isPlaced(worldItemInstance);

            openSeconds.set(i, openSeconds.getFloat(i) - deltaTime);

            if (placed && (openSeconds.getFloat(i) > 0f || isPlayerIn(players, worldItemInstance)))
                continue;

            worldItemPlacementSystem.shutItem(worldItemInstance, swungWorldItemInstances.get(i));

            if (placed && !players.isEmpty())
                playCue(swungWorldItemInstances.get(i), players.get(0).getWorldHandle());

            doorWorldItemInstances.remove(i);
            swungWorldItemInstances.remove(i);
            openSeconds.removeFloat(i);
        }
    }

    private boolean isPlayerIn(ObjectArrayList<EntityInstance> players, WorldItemInstance worldItemInstance) {

        Vector3 place = resolvePlace(worldItemInstance);

        for (int i = 0; i < players.size(); i++) {

            Vector3 offset = npcSteerBranch.resolveOffset(
                    players.get(i), worldItemInstance.getChunkCoordinate(), place.x, place.y, place.z, offsetScratch);

            if (offset.length() < EntitySetting.NPC_DOOR_PLAYER_BLOCKS)
                return true;
        }

        return false;
    }

    // Utility \\

    private Vector3 resolvePlace(WorldItemInstance worldItemInstance) {

        float scale = EngineSetting.HALF / EngineSetting.SUB_VOXEL_RESOLUTION;

        return placeWorldPositionStruct.getPosition().set(
                (worldItemInstance.getMinX() + worldItemInstance.getMaxX()) * scale,
                worldItemInstance.getMinY() / (float) EngineSetting.SUB_VOXEL_RESOLUTION,
                (worldItemInstance.getMinZ() + worldItemInstance.getMaxZ()) * scale);
    }

    private void playCue(WorldItemInstance worldItemInstance, WorldHandle worldHandle) {

        ItemActionStruct itemActionStruct = worldItemInstance.getItemDefinitionHandle().getHandAction();

        if (!itemActionStruct.hasCue())
            return;

        resolvePlace(worldItemInstance);
        placeWorldPositionStruct.setChunkCoordinate(worldItemInstance.getChunkCoordinate());
        soundCueManager.playCueAt(itemActionStruct.getCueID(), worldHandle, placeWorldPositionStruct);
    }
}
