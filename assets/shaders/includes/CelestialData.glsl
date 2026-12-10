#ifndef CELESTIAL_DATA_GLSL
#define CELESTIAL_DATA_GLSL

layout(std140) uniform CelestialData {
    mat4  u_starRotation;  // world space into the star sphere, +Z the north celestial pole
    float u_sunScale;      // the sun's apparent size from its calendar star's distance
    float u_moonScale;     // the moon's apparent size from its orbit, 0.0 with no moon
    float u_sunSquash;     // the sun disc's height over its width, flattened by refraction near the horizon
    float u_moonSquash;    // the moon disc's height over its width, flattened by refraction near the horizon
};

#endif