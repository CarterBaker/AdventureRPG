/*
 * The moon light UBO, filled per grid by the lighting pipeline: the moon's direction, intensity and colour.
 */

layout(std140) uniform MoonLightData {
    vec3  u_moonDirection;
    float u_moonIntensity;
    vec3  u_moonColor;
};

const vec3 MOON_LIGHT_TINT = vec3(0.58, 0.74, 1.00);
