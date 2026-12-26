package application.bootstrap.entitypipeline.playermanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.weatherpipeline.climatemanager.ClimateManager;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

class PlayerTravelBranch extends BranchPackage {

    /*
     * Carries players between planets and keeps the map of the planet each one
     * stands on in memory. A player sent off stays where it is until the other
     * planet's map has been read, then lands somewhere on it at random, as a
     * new character does. Entering a world keeps what the one left behind
     * remembers, makes the new one the world being played, and streams the
     * player's grid afresh from it. A player who flies there crosses over
     * where its ship stands.
     */

    // Internal
    private PlayerManager playerManager;
    private SaveManager saveManager;
    private VehicleManager vehicleManager;
    private WorldManager worldManager;
    private ClimateManager climateManager;
    private WorldStreamManager worldStreamManager;

    // Travel
    private Int2ObjectOpenHashMap<WorldHandle> windowID2Destination;

    // Internal \\

    @Override
    protected void create() {
        this.windowID2Destination = new Int2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {

        this.playerManager = get(PlayerManager.class);
        this.saveManager = get(SaveManager.class);
        this.vehicleManager = get(VehicleManager.class);
        this.worldManager = get(WorldManager.class);
        this.climateManager = get(ClimateManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    // Travel \\

    void keepMaps(Int2ObjectOpenHashMap<EntityInstance> windowID2Player) {

        ObjectIterator<Int2ObjectMap.Entry<EntityInstance>> iterator =
                windowID2Player.int2ObjectEntrySet().fastIterator();

        while (iterator.hasNext())
            worldManager.requestMap(iterator.next().getValue().getWorldHandle());
    }

    void send(int windowID, WorldHandle worldHandle) {
        windowID2Destination.put(windowID, worldHandle);
    }

    void advance() {

        if (windowID2Destination.isEmpty())
            return;

        ObjectIterator<Int2ObjectMap.Entry<WorldHandle>> iterator =
                windowID2Destination.int2ObjectEntrySet().fastIterator();

        while (iterator.hasNext()) {

            Int2ObjectMap.Entry<WorldHandle> entry = iterator.next();

            if (!worldManager.requestMap(entry.getValue()) || !climateManager.hasClimate(entry.getValue()))
                continue;

            land(entry.getIntKey(), entry.getValue());
            iterator.remove();
        }
    }

    private void land(int windowID, WorldHandle worldHandle) {

        EntityInstance entityInstance = playerManager.getPlayerForWindow(windowID);

        if (entityInstance == null)
            return;

        enterWorld(entityInstance, worldHandle);
        playerManager.teleportPlayerForWindow(windowID, WorldPositionUtility.getRandomChunk(worldHandle), 0, 0);
    }

    void enterWorld(EntityInstance entityInstance, WorldHandle worldHandle) {

        if (entityInstance.getWorldHandle() == worldHandle)
            return;

        vehicleManager.releaseEntity(entityInstance);
        crossTo(entityInstance, worldHandle);
    }

    void crossTo(EntityInstance entityInstance, WorldHandle worldHandle) {

        if (entityInstance.getWorldHandle() == worldHandle)
            return;

        saveManager.leaveWorld(entityInstance.getWorldHandle());
        worldManager.openMap(worldHandle);
        worldManager.activateWorld(worldHandle);
        entityInstance.setWorldHandle(worldHandle);
        worldStreamManager.restreamFor(entityInstance);
    }
}
