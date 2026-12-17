#version 330 core

/*
 * The debug pass that paints the sky behind the camera orientation read-out: a checkerboard over the sphere of view
 * directions, tinted warm toward positive X and up, cool toward negative X and down, with the three great circles
 * where each world axis is zero traced in its axis color, so which way the camera faces reads at a glance.
 */

#include "includes/CameraData.glsl"

in vec3 v_dir;
in vec2 v_screenPos;

out vec4 fragColor;

const float BASE_CHECKER_SIZE  = 0.3;
const float BASE_DARK          = 0.2;
const float BASE_LIGHT         = 0.4;
const float BASE_DARK_TINT     = 0.3;
const float BASE_LIGHT_TINT    = 0.5;
const float BASE_LINE_WIDTH    = 0.005;
const float BASE_LINE_STRENGTH = 0.8;

vec3 tintByDirection(float shade, float tint, vec3 direction) {
    vec3 color = vec3(shade);

    color.r  += max(0.0, direction.x) * tint;
    color.gb += max(0.0, -direction.x) * tint;
    color.g  += max(0.0, direction.y) * tint;
    color.rb += max(0.0, -direction.y) * tint;

    return color;
}

void main() {
    vec3  direction = normalize(v_dir);
    float phi       = atan(direction.z, direction.x);
    float theta     = acos(clamp(direction.y, -1.0, 1.0));
    float checker   = mod(floor(phi / BASE_CHECKER_SIZE) + floor(theta / BASE_CHECKER_SIZE), 2.0);
    vec3  color     = mix(tintByDirection(BASE_DARK, BASE_DARK_TINT, direction),
        tintByDirection(BASE_LIGHT, BASE_LIGHT_TINT, direction), checker);

    if (abs(direction.z) <= BASE_LINE_WIDTH)
        color = mix(color, vec3(0.0, 0.0, 1.0), BASE_LINE_STRENGTH);

    if (abs(direction.y) <= BASE_LINE_WIDTH)
        color = mix(color, vec3(0.0, 1.0, 0.0), BASE_LINE_STRENGTH);

    if (abs(direction.x) <= BASE_LINE_WIDTH)
        color = mix(color, vec3(1.0, 0.0, 0.0), BASE_LINE_STRENGTH);

    fragColor = vec4(color, 1.0);
}
