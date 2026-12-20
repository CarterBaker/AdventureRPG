package application.bootstrap.entitypipeline.playermanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.shaderpipeline.ubo.UBOHandle;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;

class PlayerBufferSystem extends SystemPackage {

    /*
     * Pushes the player's current chunk coordinate and world position to the
     * PlayerPositionData UBO each frame. Wired to the player's
     * WorldPositionStruct via updatePlayerPosition().
     */

    // Internal
    private UBOManager uboManager;

    // UBO
    private UBOHandle uboHandle;

    // Internal \\

    @Override
    protected void get() {
        this.uboManager = get(UBOManager.class);
    }

    @Override
    protected void awake() {
        this.uboHandle = uboManager.getUBOHandleFromUBOName(EntitySetting.PLAYER_POSITION_UBO);
    }

    // Buffer \\

    void updatePlayerPosition(WorldPositionStruct worldPositionStruct) {

        long chunkCoordinate = worldPositionStruct.getChunkCoordinate();
        int chunkX = Coordinate2Long.unpackX(chunkCoordinate);
        int chunkZ = Coordinate2Long.unpackY(chunkCoordinate);

        uboHandle.updateUniform(EntitySetting.UNIFORM_PLAYER_CHUNK_X, chunkX);
        uboHandle.updateUniform(EntitySetting.UNIFORM_PLAYER_CHUNK_Z, chunkZ);
        uboHandle.updateUniform(EntitySetting.UNIFORM_PLAYER_POSITION, worldPositionStruct.getPosition());

        uboManager.push(uboHandle);
    }
}