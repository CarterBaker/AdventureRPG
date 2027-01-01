package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcJourneyStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import engine.assets.camera.CameraInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate3Long;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;

class NpcSightBranch extends BranchPackage {

    /*
     * Decides which residents a view shows, so a city full of people costs only those in front of the camera. look()
     * takes the two sides of a camera's view, and isSeen() passes a resident standing between them, near enough to the
     * chunk the viewer is in, unless it is under a roof and too far off to be made out through a window. Whether one is
     * under a roof is asked of its home and of the places its day has it in, and kept until it steps to another block.
     */

    // Internal
    private NpcManager npcManager;
    private NpcPlaceBranch npcPlaceBranch;

    // View
    private Vector3 eye;
    private Vector3 leftNormal;
    private Vector3 rightNormal;
    private float leftDistance;
    private float rightDistance;

    // Internal \\

    @Override
    protected void create() {

        // View
        this.eye = new Vector3();
        this.leftNormal = new Vector3();
        this.rightNormal = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.npcManager = get(NpcManager.class);
        this.npcPlaceBranch = get(NpcPlaceBranch.class);
    }

    // View \\

    void look(CameraInstance cameraInstance) {

        Matrix4 viewProjection = cameraInstance.getViewProjection();

        eye.set(cameraInstance.getPosition());
        leftNormal.set(
                viewProjection.getM30() + viewProjection.getM00(),
                viewProjection.getM31() + viewProjection.getM01(),
                viewProjection.getM32() + viewProjection.getM02());
        rightNormal.set(
                viewProjection.getM30() - viewProjection.getM00(),
                viewProjection.getM31() - viewProjection.getM01(),
                viewProjection.getM32() - viewProjection.getM02());

        float leftLength = leftNormal.length();
        float rightLength = rightNormal.length();

        leftNormal.divide(leftLength);
        rightNormal.divide(rightLength);
        this.leftDistance = (viewProjection.getM33() + viewProjection.getM03()) / leftLength;
        this.rightDistance = (viewProjection.getM33() - viewProjection.getM03()) / rightLength;
    }

    boolean isSeen(int resident, long viewerChunkCoordinate) {

        EntityInstance entityInstance = npcManager.getResidents().getEntityInstance(resident);
        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                entityInstance.getWorldHandle(),
                viewerChunkCoordinate,
                entityInstance.getWorldPositionStruct().getChunkCoordinate());
        int chunkX = Coordinate2Long.unpackX(delta);
        int chunkZ = Coordinate2Long.unpackY(delta);

        if (Math.abs(chunkX) > EntitySetting.NPC_RENDER_CHUNK_RADIUS
                || Math.abs(chunkZ) > EntitySetting.NPC_RENDER_CHUNK_RADIUS)
            return false;

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        float x = chunkX * EngineSetting.CHUNK_SIZE + position.x;
        float z = chunkZ * EngineSetting.CHUNK_SIZE + position.z;

        if (isBeside(leftNormal, leftDistance, x, position.y, z)
                || isBeside(rightNormal, rightDistance, x, position.y, z))
            return false;

        float offsetX = x - eye.x;
        float offsetZ = z - eye.z;

        return offsetX * offsetX + offsetZ * offsetZ
                <= EntitySetting.NPC_INDOOR_SIGHT_BLOCKS * EntitySetting.NPC_INDOOR_SIGHT_BLOCKS
                || !isUnderRoof(resident);
    }

    private static boolean isBeside(Vector3 normal, float distance, float x, float y, float z) {
        return normal.x * x + normal.y * y + normal.z * z + distance < -EntitySetting.NPC_SIGHT_MARGIN_BLOCKS;
    }

    // Roof \\

    private boolean isUnderRoof(int resident) {

        NpcTableStruct npcTableStruct = npcManager.getResidents();
        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        long chunkCoordinate = entityInstance.getWorldPositionStruct().getChunkCoordinate();
        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        long block = Coordinate3Long.pack(
                (int) Math.floor(position.x), (int) Math.floor(position.y), (int) Math.floor(position.z));

        if (!npcTableStruct.isStandingAt(resident, chunkCoordinate, block)) {

            NpcJourneyStruct npcJourneyStruct = npcTableStruct.getJourney(resident);
            int home = npcPlaceBranch.getPlaces().find(npcTableStruct.getHomeIdentity(resident));

            npcTableStruct.stepTo(resident, chunkCoordinate, block,
                    npcPlaceBranch.isUnderRoof(entityInstance, home)
                            || npcPlaceBranch.isUnderRoof(entityInstance, npcJourneyStruct.getStation().getPlace())
                            || npcPlaceBranch.isUnderRoof(
                                    entityInstance, npcJourneyStruct.getPreviousStation().getPlace()));
        }

        return npcTableStruct.isRoofed(resident);
    }
}
