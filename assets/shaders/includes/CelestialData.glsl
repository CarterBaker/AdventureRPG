/*
 * The celestial UBO, filled per grid from its calendar: the star field's rotation and the sun's and moon's apparent
 * size and flattening near the horizon.
 */

layout(std140) uniform CelestialData {
    mat4  u_starRotation;
    float u_sunScale;
    float u_moonScale;
    float u_sunSquash;
    float u_moonSquash;
};
