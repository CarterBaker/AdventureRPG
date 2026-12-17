#version 330 core

/*
 * Vertex stage of items lying in the world, one instance to an item: the instance's chunk and place set it against
 * the player's chunk, its rotation turns it about its centre, and it is curved toward the horizon and projected.
 */

layout(location = 0) in vec3  aPos;
layout(location = 1) in float aNorIndex;
layout(location = 2) in float aTile;
layout(location = 3) in vec4  aInstance0;
layout(location = 4) in vec2  aInstance1;

#include "includes/CameraData.glsl"
#include "includes/WorldCurvature.glsl"
#include "includes/PlayerPositionData.glsl"
#include "includes/ItemRotationData.glsl"
#include "includes/SettingsData.glsl"
#include "includes/FaceDirection.glsl"

out vec3 vNormalView;
out vec3 vViewPosition;
flat out int vTile;
out vec3 vModelPosition;
flat out int vFace;

void main() {
    mat4 R      = u_rotations[int(aInstance1.y)];
    vec3 rotPos = (R * vec4(aPos - vec3(0.5), 1.0)).xyz + vec3(0.5);
    vNormalView = normalize(mat3(u_view) * (mat3(R) * vec3(FACE_NORMALS[int(aNorIndex)])));
    vTile          = int(aTile + 0.5);
    vModelPosition = aPos;
    vFace          = int(aNorIndex);

    int chunkX = floatBitsToInt(aInstance0.x);
    int chunkZ = floatBitsToInt(aInstance0.y);
    float relChunkX = float(chunkX - u_playerChunkX);
    float relChunkZ = float(chunkZ - u_playerChunkZ);

    vec3 worldPos = vec3(
        relChunkX * float(ENGINE_CHUNK_SIZE) + aInstance0.z + rotPos.x,
        aInstance1.x            + rotPos.y,
        relChunkZ * float(ENGINE_CHUNK_SIZE) + aInstance0.w + rotPos.z);

    vViewPosition = (u_view * vec4(worldPos, 1.0)).xyz;
    gl_Position   = u_viewProjection * vec4(curveToHorizon(worldPos), 1.0);
}
