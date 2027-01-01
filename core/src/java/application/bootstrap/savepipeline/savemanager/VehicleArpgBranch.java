package application.bootstrap.savepipeline.savemanager;

import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.savepipeline.SaveSetting;
import application.bootstrap.savepipeline.util.SaveAxisUtility;
import application.bootstrap.savepipeline.worldmemory.VehicleRecordStruct;
import application.bootstrap.shipwrightpipeline.shipwrightmanager.ShipwrightManager;
import application.bootstrap.shipwrightpipeline.shipyard.YardInstance;
import application.bootstrap.shipwrightpipeline.shipyardmanager.ShipyardManager;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleCargoSystem;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class VehicleArpgBranch extends BranchPackage {

    /*
     * Turns a vehicle into the tree it is saved as and back again: what it is, with the drawing it was built from when
     * a player drew it, so a drawing changed or thrown away since changes nothing built from it, where and how it
     * stands on the world's own axes, its sails, doors, anchors, gear and shield, the water in it and everything set
     * down aboard. One still being built is kept with its yard: the pieces fitted, the posts it stands on, what was
     * put in and what is on its way. An anchor let go takes hold afresh where the vehicle comes back.
     */

    // Internal
    private VehicleManager vehicleManager;
    private VehicleCargoSystem vehicleCargoSystem;
    private ShipwrightManager shipwrightManager;
    private ShipyardManager shipyardManager;
    private ItemArpgBranch itemArpgBranch;
    private BuildArpgBranch buildArpgBranch;

    // Scratch
    private Quaternion turnScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.turnScratch = new Quaternion();
    }

    @Override
    protected void get() {

        // Internal
        this.vehicleManager = get(VehicleManager.class);
        this.vehicleCargoSystem = get(VehicleCargoSystem.class);
        this.shipwrightManager = get(ShipwrightManager.class);
        this.shipyardManager = get(ShipyardManager.class);
        this.itemArpgBranch = get(ItemArpgBranch.class);
        this.buildArpgBranch = get(BuildArpgBranch.class);
    }

    // Build \\

    VehicleRecordStruct build(VehicleInstance vehicleInstance, GlobeFrameStruct globeFrameStruct) {

        ArpgObjectStruct vehicleArpg = new ArpgObjectStruct();
        YardInstance yardInstance = shipyardManager.findYard(vehicleInstance);
        VehicleHandle vehicleHandle = yardInstance != null
                ? yardInstance.getFinishedVehicle()
                : vehicleInstance.getVehicleHandle();
        long chunkCoordinate =
                SaveAxisUtility.resolveChunk(vehicleInstance.getWorldHandle(), globeFrameStruct);

        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_NAME, vehicleHandle.getVehicleName());

        if (vehicleHandle.getDrawing() != null)
            vehicleArpg.add(SaveSetting.VEHICLE_KEY_DRAWING, vehicleHandle.getDrawing());

        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_CHUNK_X, Coordinate2Long.unpackX(chunkCoordinate));
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_CHUNK_Z, Coordinate2Long.unpackY(chunkCoordinate));
        writePose(vehicleArpg, vehicleInstance, globeFrameStruct.getTurns());
        vehicleArpg.add(SaveSetting.VEHICLE_KEY_CARGO, buildCargo(vehicleInstance));

        if (yardInstance != null)
            vehicleArpg.add(SaveSetting.VEHICLE_KEY_YARD, buildYard(yardInstance));
        else
            writeState(vehicleArpg, vehicleInstance);

        return new VehicleRecordStruct(chunkCoordinate, vehicleArpg);
    }

    private void writePose(ArpgObjectStruct vehicleArpg, VehicleInstance vehicleInstance, int turns) {

        Vector3 position = vehicleInstance.getWorldPositionStruct().getPosition();
        Quaternion orientation = vehicleInstance.getOrientation();

        SaveAxisUtility.turn(orientation.getW(), orientation.getX(), orientation.getY(), orientation.getZ(), turns,
                turnScratch);
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_X, SaveAxisUtility.turnX(position.x, position.z, turns));
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_Y, position.y);
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_Z, SaveAxisUtility.turnZ(position.x, position.z, turns));
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_TURN_W, turnScratch.getW());
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_TURN_X, turnScratch.getX());
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_TURN_Y, turnScratch.getY());
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_TURN_Z, turnScratch.getZ());
    }

    private ArpgArrayStruct buildCargo(VehicleInstance vehicleInstance) {

        ArpgArrayStruct cargoArpg = new ArpgArrayStruct();
        ObjectArrayList<VehicleCargoInstance> cargo = vehicleInstance.getCargo();

        for (int i = 0; i < cargo.size(); i++) {

            VehicleCargoInstance vehicleCargoInstance = cargo.get(i);
            ArpgObjectStruct entryArpg = new ArpgObjectStruct();

            entryArpg.add(SaveSetting.VEHICLE_KEY_ITEM,
                    itemArpgBranch.buildItem(vehicleCargoInstance.getItemInstance()));
            entryArpg.addProperty(SaveSetting.VEHICLE_KEY_X, vehicleCargoInstance.getCornerX());
            entryArpg.addProperty(SaveSetting.VEHICLE_KEY_Y, vehicleCargoInstance.getCornerY());
            entryArpg.addProperty(SaveSetting.VEHICLE_KEY_Z, vehicleCargoInstance.getCornerZ());
            entryArpg.addProperty(SaveSetting.VEHICLE_KEY_ORIENTATION, vehicleCargoInstance.getOrientation());
            entryArpg.addProperty(SaveSetting.VEHICLE_KEY_OPEN, vehicleCargoInstance.isOpen());
            cargoArpg.add(entryArpg);
        }

        return cargoArpg;
    }

    private ArpgObjectStruct buildYard(YardInstance yardInstance) {

        ArpgObjectStruct yardArpg = new ArpgObjectStruct();
        ArpgArrayStruct postsArpg = new ArpgArrayStruct();

        for (int i = 0; i < yardInstance.getPosts().size(); i++)
            postsArpg.add(yardInstance.getPosts().getInt(i));

        yardArpg.add(SaveSetting.VEHICLE_KEY_POSTS, postsArpg);
        yardArpg.add(SaveSetting.VEHICLE_KEY_STORE, buildArpgBranch.buildStore(yardInstance.getStore()));

        return yardArpg;
    }

    private static void writeState(ArpgObjectStruct vehicleArpg, VehicleInstance vehicleInstance) {

        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();
        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();
        ArpgArrayStruct sailsArpg = new ArpgArrayStruct();
        ArpgArrayStruct doorsArpg = new ArpgArrayStruct();

        for (int i = 0; i < vehicleHandle.getSailCount(); i++)
            sailsArpg.add(vehicleInstance.isSailSet(i));

        for (int i = 0; i < vehicleHandle.getDoorCount(); i++)
            doorsArpg.add(vehicleInstance.isDoorOpen(i));

        vehicleArpg.add(SaveSetting.VEHICLE_KEY_SAILS, sailsArpg);
        vehicleArpg.add(SaveSetting.VEHICLE_KEY_DOORS, doorsArpg);
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_ANCHORED, vehicleInstance.isAnchored());
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_FLOOD, vehicleInstance.getFlood());
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_THROTTLE, vehicleInstance.getThrottle());
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_INFLATION, vehicleInstance.getInflation());
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_LANDED, vehicleFlightInstance.isLanded());
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_GEAR_DOWN, vehicleFlightInstance.isGearDown());
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_GEAR_OPENING, vehicleFlightInstance.getGearOpening());
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_SHIELD_UP, vehicleFlightInstance.isShieldUp());
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_SHIELD_CHARGE, vehicleFlightInstance.getShieldCharge());
        vehicleArpg.addProperty(SaveSetting.VEHICLE_KEY_DAMAGE, vehicleFlightInstance.getDamage());
    }

    // Restore \\

    boolean restore(VehicleRecordStruct vehicleRecordStruct, ChunkInstance chunkInstance) {

        ArpgObjectStruct vehicleArpg = vehicleRecordStruct.getArpg();
        String vehicleName = vehicleArpg.get(SaveSetting.VEHICLE_KEY_NAME).getAsString();
        VehicleHandle vehicleHandle = shipwrightManager.resolveVehicle(
                vehicleName,
                vehicleArpg.has(SaveSetting.VEHICLE_KEY_DRAWING)
                        ? vehicleArpg.getAsObject(SaveSetting.VEHICLE_KEY_DRAWING)
                        : null);

        if (vehicleHandle == null) {
            errorLog("A vehicle left in the world can no longer be built and stays in the save: " + vehicleName);
            return false;
        }

        int turns = -chunkInstance.getFrame().getTurns();
        Vector3 position = readPosition(vehicleArpg, turns);

        SaveAxisUtility.turn(
                vehicleArpg.get(SaveSetting.VEHICLE_KEY_TURN_W).getAsFloat(),
                vehicleArpg.get(SaveSetting.VEHICLE_KEY_TURN_X).getAsFloat(),
                vehicleArpg.get(SaveSetting.VEHICLE_KEY_TURN_Y).getAsFloat(),
                vehicleArpg.get(SaveSetting.VEHICLE_KEY_TURN_Z).getAsFloat(),
                turns,
                turnScratch);

        VehicleInstance vehicleInstance = vehicleArpg.has(SaveSetting.VEHICLE_KEY_YARD)
                ? restoreYard(vehicleArpg.getAsObject(SaveSetting.VEHICLE_KEY_YARD), vehicleHandle, chunkInstance,
                        position)
                : restoreFinished(vehicleArpg, vehicleHandle, chunkInstance, position);

        restoreCargo(vehicleArpg.getAsArray(SaveSetting.VEHICLE_KEY_CARGO), vehicleInstance);

        return true;
    }

    private static Vector3 readPosition(ArpgObjectStruct vehicleArpg, int turns) {

        float x = vehicleArpg.get(SaveSetting.VEHICLE_KEY_X).getAsFloat();
        float z = vehicleArpg.get(SaveSetting.VEHICLE_KEY_Z).getAsFloat();

        return new Vector3(
                SaveAxisUtility.turnX(x, z, turns),
                vehicleArpg.get(SaveSetting.VEHICLE_KEY_Y).getAsFloat(),
                SaveAxisUtility.turnZ(x, z, turns));
    }

    private VehicleInstance restoreYard(
            ArpgObjectStruct yardArpg,
            VehicleHandle vehicleHandle,
            ChunkInstance chunkInstance,
            Vector3 position) {

        ArpgArrayStruct postsArpg = yardArpg.getAsArray(SaveSetting.VEHICLE_KEY_POSTS);
        IntArrayList posts = new IntArrayList(postsArpg.size());

        for (int i = 0; i < postsArpg.size(); i++)
            posts.add(postsArpg.get(i).getAsInt());

        return shipyardManager.addYard(vehicleHandle, chunkInstance.getWorldHandle(), chunkInstance.getCoordinate(),
                position, turnScratch, posts, buildArpgBranch.restoreStore(
                        yardArpg.getAsObject(SaveSetting.VEHICLE_KEY_STORE))).getVehicle();
    }

    private VehicleInstance restoreFinished(
            ArpgObjectStruct vehicleArpg,
            VehicleHandle vehicleHandle,
            ChunkInstance chunkInstance,
            Vector3 position) {

        VehicleInstance vehicleInstance = vehicleManager.createVehicle(vehicleHandle, chunkInstance.getWorldHandle(),
                chunkInstance.getCoordinate(), position, turnScratch);
        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();
        ArpgArrayStruct sailsArpg = vehicleArpg.getAsArray(SaveSetting.VEHICLE_KEY_SAILS);
        ArpgArrayStruct doorsArpg = vehicleArpg.getAsArray(SaveSetting.VEHICLE_KEY_DOORS);

        for (int i = 0; i < Math.min(sailsArpg.size(), vehicleHandle.getSailCount()); i++) {
            vehicleInstance.setSailSet(i, sailsArpg.get(i).getAsBoolean());
            vehicleInstance.setSailHoist(i, sailsArpg.get(i).getAsBoolean() ? 1f : 0f);
        }

        for (int i = 0; i < Math.min(doorsArpg.size(), vehicleHandle.getDoorCount()); i++) {
            vehicleInstance.setDoorOpen(i, doorsArpg.get(i).getAsBoolean());
            vehicleInstance.setDoorOpening(i, doorsArpg.get(i).getAsBoolean() ? 1f : 0f);
        }

        vehicleInstance.setAnchored(vehicleArpg.get(SaveSetting.VEHICLE_KEY_ANCHORED).getAsBoolean());
        vehicleInstance.setFlood(vehicleArpg.get(SaveSetting.VEHICLE_KEY_FLOOD).getAsFloat());
        vehicleInstance.setThrottle(vehicleArpg.get(SaveSetting.VEHICLE_KEY_THROTTLE).getAsFloat());
        vehicleInstance.setInflation(vehicleArpg.get(SaveSetting.VEHICLE_KEY_INFLATION).getAsFloat());
        vehicleFlightInstance.setLanded(vehicleArpg.get(SaveSetting.VEHICLE_KEY_LANDED).getAsBoolean());
        vehicleFlightInstance.setGearDown(vehicleArpg.get(SaveSetting.VEHICLE_KEY_GEAR_DOWN).getAsBoolean());
        vehicleFlightInstance.setGearOpening(vehicleArpg.get(SaveSetting.VEHICLE_KEY_GEAR_OPENING).getAsFloat());
        vehicleFlightInstance.setShieldUp(vehicleArpg.get(SaveSetting.VEHICLE_KEY_SHIELD_UP).getAsBoolean());
        vehicleFlightInstance.setShieldCharge(vehicleArpg.get(SaveSetting.VEHICLE_KEY_SHIELD_CHARGE).getAsFloat());
        vehicleFlightInstance.setDamage(vehicleArpg.get(SaveSetting.VEHICLE_KEY_DAMAGE).getAsFloat());
        vehicleManager.enter(vehicleInstance);

        return vehicleInstance;
    }

    private void restoreCargo(ArpgArrayStruct cargoArpg, VehicleInstance vehicleInstance) {
        for (int i = 0; i < cargoArpg.size(); i++) {

            ArpgObjectStruct entryArpg = cargoArpg.get(i).getAsObject();
            ItemInstance itemInstance =
                    itemArpgBranch.restoreItem(entryArpg.getAsObject(SaveSetting.VEHICLE_KEY_ITEM));

            if (itemInstance == null)
                continue;

            vehicleCargoSystem.stand(
                    vehicleInstance,
                    itemInstance,
                    entryArpg.get(SaveSetting.VEHICLE_KEY_X).getAsInt(),
                    entryArpg.get(SaveSetting.VEHICLE_KEY_Y).getAsInt(),
                    entryArpg.get(SaveSetting.VEHICLE_KEY_Z).getAsInt(),
                    entryArpg.get(SaveSetting.VEHICLE_KEY_ORIENTATION).getAsInt())
                    .setOpen(ArpgUtility.getBoolean(entryArpg, SaveSetting.VEHICLE_KEY_OPEN, false));
        }
    }
}
