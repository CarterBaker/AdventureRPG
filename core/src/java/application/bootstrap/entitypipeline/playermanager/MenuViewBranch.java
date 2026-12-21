package application.bootstrap.entitypipeline.playermanager;

import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.player.MenuViewInstance;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import engine.assets.camera.CameraInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class MenuViewBranch extends BranchPackage {

    /*
     * Seats a window's camera while its main menu looks out over the world.
     * The view is one of the world's hand-placed cameras, chosen at random as
     * the menu opens, or in a world without one the default view over the
     * column its player stands on. A camera the editor pins is shown by every
     * menu instead, followed live as it is edited. The camera is raised its
     * height above the player, whom PlayerManager carries to the camera's
     * column and stands on its ground, and turned by its yaw and pitch.
     */

    // Internal
    private WorldManager worldManager;

    // Pin
    private WorldPlacementStruct pinnedCameraWorldPlacementStruct;

    // Scratch
    private ObjectArrayList<WorldPlacementStruct> cameras;
    private Vector3 viewPosition;
    private Vector3 viewDirection;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.cameras = new ObjectArrayList<>();
        this.viewPosition = new Vector3();
        this.viewDirection = new Vector3();
    }

    @Override
    protected void get() {
        this.worldManager = get(WorldManager.class);
    }

    // Choose \\

    WorldPlacementStruct chooseCamera(EntityInstance entityInstance) {

        WorldPlacementStruct[] placements = worldManager.getPlacements(entityInstance.getWorldHandle());

        cameras.clear();

        for (int i = 0; i < placements.length; i++)
            if (placements[i].getKind() == WorldPlacementKind.CAMERA)
                cameras.add(placements[i]);

        if (!cameras.isEmpty())
            return cameras.get(ThreadLocalRandom.current().nextInt(cameras.size()));

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        long chunkCoordinate = worldPositionStruct.getChunkCoordinate();
        Vector3 position = worldPositionStruct.getPosition();

        return new WorldPlacementStruct(
                WorldPlacementKind.CAMERA,
                "",
                "",
                WorldSetting.WORLD_PLACEMENT_LAYOUT_CELL,
                (long) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE
                        + (long) Math.floor(position.x),
                (long) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE
                        + (long) Math.floor(position.z),
                0,
                EntitySetting.MENU_CAMERA_DEFAULT_HEIGHT,
                EntitySetting.MENU_CAMERA_DEFAULT_YAW,
                EntitySetting.MENU_CAMERA_DEFAULT_PITCH);
    }

    // Pin \\

    void pin(WorldPlacementStruct worldPlacementStruct) {
        this.pinnedCameraWorldPlacementStruct = worldPlacementStruct;
    }

    WorldPlacementStruct resolveCamera(MenuViewInstance menuViewInstance) {
        return pinnedCameraWorldPlacementStruct != null ? pinnedCameraWorldPlacementStruct
                : menuViewInstance.getCamera();
    }

    // Seat \\

    void seat(EntityInstance entityInstance, CameraInstance cameraInstance, WorldPlacementStruct worldPlacementStruct) {

        double yaw = Math.toRadians(worldPlacementStruct.getYaw());
        double pitch = Math.toRadians(worldPlacementStruct.getPitch());
        float level = (float) Math.cos(pitch);

        viewPosition.set(entityInstance.getWorldPositionStruct().getPosition()).add(0f,
                worldPlacementStruct.getHeight(), 0f);
        viewDirection.set(
                (float) Math.sin(yaw) * level,
                (float) Math.sin(pitch),
                (float) Math.cos(yaw) * level);

        cameraInstance.setPosition(viewPosition);
        cameraInstance.setDirection(viewDirection);
    }
}
