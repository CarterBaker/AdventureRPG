/*
 * The sun light UBO, filled per grid by the lighting pipeline: the sun's direction, intensity and colour.
 */

layout(std140) uniform SunLightData {
    vec3  u_sunDirection;
    float u_sunIntensity;
    vec3  u_sunColor;
};
