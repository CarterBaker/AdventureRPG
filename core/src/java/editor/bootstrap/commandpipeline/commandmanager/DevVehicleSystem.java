package editor.bootstrap.commandpipeline.commandmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.commandpipeline.CommandSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;

public class DevVehicleSystem extends SystemPackage {

    /*
     * Spawns and removes vehicles around this Dev window's player for testing.
     * Driven by the command console's spawnvehicle command, which names a
     * vehicle by its full name or by a local or display name only one vehicle
     * carries, and its removevehicle command. A vehicle is launched beside the
     * player along its view through VehicleManager.spawnBeside(). A
     * free-flying window has no character to spawn beside.
     */

    // Internal
    private PlayerManager playerManager;
    private VehicleManager vehicleManager;

    // Internal \\

    @Override
    protected void get() {

        this.playerManager = get(PlayerManager.class);
        this.vehicleManager = get(VehicleManager.class);
    }

    // Management \\

    public void spawnVehicle(String vehicleQuery) {

        WindowInstance windowInstance = context.getWindow();
        int windowID = windowInstance.getWindowID();
        VehicleHandle vehicleHandle = vehicleManager.findVehicleHandle(vehicleQuery);

        if (vehicleHandle == null) {
            errorLog(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_VEHICLE_UNKNOWN + vehicleQuery);
            return;
        }

        if (!playerManager.hasPlayerForWindow(windowID) || playerManager.isFreeCameraForWindow(windowID)) {
            errorLog(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_VEHICLE_NO_CHARACTER
                    + vehicleHandle.getDisplayName());
            return;
        }

        vehicleManager.spawnBeside(
                vehicleHandle,
                playerManager.getPlayerForWindow(windowID),
                playerManager.getCameraForWindow(windowID).getDirection());

        log(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_VEHICLE_SPAWNED
                + vehicleHandle.getDisplayName());
    }

    public void removeVehicle() {

        WindowInstance windowInstance = context.getWindow();
        int windowID = windowInstance.getWindowID();

        if (!playerManager.hasPlayerForWindow(windowID)) {
            errorLog(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_VEHICLE_NONE_NEAR);
            return;
        }

        EntityInstance entityInstance = playerManager.getPlayerForWindow(windowID);
        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        Vector3 position = worldPositionStruct.getPosition();
        VehicleInstance vehicleInstance = vehicleManager.findVehicleNear(
                entityInstance.getWorldHandle(),
                worldPositionStruct.getChunkCoordinate(),
                position.x,
                position.y,
                position.z,
                CommandSetting.DEV_VEHICLE_REMOVE_REACH);

        if (vehicleInstance == null) {
            errorLog(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_VEHICLE_NONE_NEAR);
            return;
        }

        vehicleManager.despawn(vehicleInstance);
        log(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_VEHICLE_REMOVED
                + vehicleInstance.getVehicleHandle().getDisplayName());
    }
}
