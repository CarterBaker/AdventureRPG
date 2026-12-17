/*
 * The player position UBO, filled every frame by PlayerBufferSystem: the player's position and the chunk it stands
 * in.
 */

layout(std140) uniform PlayerPositionData {
    vec3  u_playerPosition;
    int   u_playerChunkX;
    int   u_playerChunkZ;
};
