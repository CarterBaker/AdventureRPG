#version 330 core

/*
 * The full-screen pass laid over the scene while the camera is under water. The scene is read through a gentle
 * sway, lit by the light that reaches its depth and fogged by the thickness of water to it, and open water with
 * nothing behind it takes the fog at its full reach.
 */

in vec2 v_screenPos;
out vec4 fragColor;

#include "includes/CameraData.glsl"
#include "liquid/includes/OceanSurface.glsl"
#include "liquid/includes/WaterLight.glsl"
#include "liquid/includes/WaterSceneData.glsl"

const float UNDERWATER_SWAY_STRENGTH  = 0.0025;
const float UNDERWATER_SWAY_FREQUENCY = 22.0;
const float UNDERWATER_SWAY_SPEED     = 1.3;
const float UNDERWATER_OPEN_DISTANCE  = 4096.0;

void main() {
    vec2  uv     = v_screenPos * 0.5 + 0.5;
    float time   = u_oceanSurface.w * UNDERWATER_SWAY_SPEED;
    vec2  sway   = vec2(sin(uv.y * UNDERWATER_SWAY_FREQUENCY + time), cos(uv.x * UNDERWATER_SWAY_FREQUENCY + time))
        * UNDERWATER_SWAY_STRENGTH;
    vec2  swayUV = clamp(uv + sway, vec2(0.0), vec2(1.0));

    float cameraDepth = u_oceanCamera.z;
    float depth       = sampleWaterSceneDepth(swayUV);

    vec3 color;

    if (depth >= 1.0)
        color = applyUnderwaterFog(vec3(0.0), UNDERWATER_OPEN_DISTANCE, cameraDepth);
    else {
        vec3 viewPos  = reconstructWaterViewPos(swayUV, depth);
        vec3 worldPos = viewToWorld(viewPos);

        color = sampleWaterSceneColor(swayUV);

        if (worldPos.y < u_oceanCamera.y)
            color *= 1.0 + sampleWaterCaustics(resolveOceanLattice(worldPos.xz), u_oceanCamera.y - worldPos.y);

        color = applyUnderwaterFog(color, length(viewPos), cameraDepth);
    }

    fragColor = vec4(color, 1.0);
}
