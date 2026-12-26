package application.bootstrap.savepipeline.savemanager;

import application.bootstrap.savepipeline.util.SaveAxisUtility;
import application.bootstrap.savepipeline.worldmemory.VehicleRecordStruct;
import application.bootstrap.savepipeline.worldmemory.WorldMemoryInstance;
import application.bootstrap.shipwrightpipeline.shipyard.YardInstance;
import application.bootstrap.shipwrightpipeline.shipyardmanager.ShipyardManager;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class VehicleSaveBranch extends BranchPackage {

    /*
     * Keeps every vehicle and building yard where it was left. One whose chunk is put away, or that drifted out of the
     * loaded world, is folded into the world's memory with everything aboard and taken out of the world, and unfolds
     * as its chunk comes near again; one somebody rides is never folded. When the world is written, those still
     * standing are noted beside the folded ones. A vehicle that can no longer be built is logged and stays in the
     * save untouched.
     */

    // Internal
    private WorldMemoryBranch worldMemoryBranch;
    private VehicleArpgBranch vehicleArpgBranch;
    private VehicleManager vehicleManager;
    private ShipyardManager shipyardManager;
    private WorldStreamManager worldStreamManager;

    // Scratch
    private GlobeFrameStruct globeFrameStruct;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.globeFrameStruct = new GlobeFrameStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.worldMemoryBranch = get(WorldMemoryBranch.class);
        this.vehicleArpgBranch = get(VehicleArpgBranch.class);
        this.vehicleManager = get(VehicleManager.class);
        this.shipyardManager = get(ShipyardManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    // Fold \\

    void fold(ChunkInstance chunkInstance) {

        ObjectArrayList<VehicleInstance> vehicles = vehicleManager.getVehicles();

        for (int i = vehicles.size() - 1; i >= 0; i--) {

            VehicleInstance vehicleInstance = vehicles.get(i);
            GlobeFrameStruct vehicleGlobeFrameStruct = isIn(vehicleInstance, chunkInstance)
                    ? chunkInstance.getFrame()
                    : findAdriftFrame(vehicleInstance);

            if (vehicleGlobeFrameStruct == null || vehicleManager.isRidden(vehicleInstance))
                continue;

            worldMemoryBranch.resolve(vehicleInstance.getWorldHandle()).addVehicle(
                    vehicleArpgBranch.build(vehicleInstance, vehicleGlobeFrameStruct));
            remove(vehicleInstance);
        }
    }

    private static boolean isIn(VehicleInstance vehicleInstance, ChunkInstance chunkInstance) {
        return vehicleInstance.getWorldHandle() == chunkInstance.getWorldHandle()
                && vehicleInstance.getWorldPositionStruct().getChunkCoordinate() == chunkInstance.getCoordinate();
    }

    private GlobeFrameStruct findAdriftFrame(VehicleInstance vehicleInstance) {
        return worldStreamManager.getChunkInstance(
                vehicleInstance.getWorldPositionStruct().getChunkCoordinate()) == null
                        ? findGridFrame(vehicleInstance)
                        : null;
    }

    private GlobeFrameStruct findGridFrame(VehicleInstance vehicleInstance) {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();

        for (int i = 0; i < grids.size(); i++)
            if (grids.get(i).getWorldHandle() == vehicleInstance.getWorldHandle()) {
                grids.get(i).resolveFrame(
                        vehicleInstance.getWorldPositionStruct().getChunkCoordinate(), globeFrameStruct);
                return globeFrameStruct;
            }

        return null;
    }

    private void remove(VehicleInstance vehicleInstance) {

        YardInstance yardInstance = shipyardManager.findYard(vehicleInstance);

        if (yardInstance != null)
            shipyardManager.remove(yardInstance);
        else
            vehicleManager.despawn(vehicleInstance);
    }

    // Unfold \\

    void unfold(ChunkInstance chunkInstance) {

        WorldMemoryInstance worldMemoryInstance = worldMemoryBranch.resolve(chunkInstance.getWorldHandle());
        ObjectArrayList<VehicleRecordStruct> records =
                worldMemoryInstance.takeVehicles(SaveAxisUtility.resolveChunk(chunkInstance));

        if (records == null)
            return;

        for (int i = 0; i < records.size(); i++)
            if (!vehicleArpgBranch.restore(records.get(i), chunkInstance))
                worldMemoryInstance.addVehicle(records.get(i));
    }

    // Keep \\

    void keep(WorldHandle worldHandle) {

        ObjectArrayList<VehicleInstance> vehicles = vehicleManager.getVehicles();
        ObjectArrayList<VehicleRecordStruct> nearVehicles = worldMemoryBranch.resolve(worldHandle).getNearVehicles();

        nearVehicles.clear();

        for (int i = 0; i < vehicles.size(); i++) {

            VehicleInstance vehicleInstance = vehicles.get(i);

            if (vehicleInstance.getWorldHandle() != worldHandle)
                continue;

            ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(
                    vehicleInstance.getWorldPositionStruct().getChunkCoordinate());
            GlobeFrameStruct vehicleGlobeFrameStruct = chunkInstance != null
                    ? chunkInstance.getFrame()
                    : findGridFrame(vehicleInstance);

            if (vehicleGlobeFrameStruct != null)
                nearVehicles.add(vehicleArpgBranch.build(vehicleInstance, vehicleGlobeFrameStruct));
        }
    }
}
