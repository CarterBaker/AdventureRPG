/*
 * The celestial UBO, filled per grid from its planet and clock: the turn onto the star sphere, which is fixed for the
 * whole star system, the pole the planet turns about, the sun's direction with its apparent size and its flattening
 * near the horizon, each moon's direction with its apparent size, below zero while it passes in front of its planet,
 * and its color with its flattening, below zero for a moon with a ground of its own, and, on the star sphere, the head
 * of every comet in the sky with its light, the end of its tail and its color, and both ends of every meteor's trail
 * with its light and its width.
 */

layout(std140) uniform CelestialData {
    mat4  u_starRotation;
    vec4  u_skyPole;
    vec4  u_sunPlace;
    vec4  u_moonPlaces[ENGINE_PLANET_MAX_MOONS];
    vec4  u_moonLooks[ENGINE_PLANET_MAX_MOONS];
    float u_sunSquash;
    int   u_moonCount;
    vec4  u_cometHeads[ENGINE_SYSTEM_MAX_COMETS];
    vec4  u_cometTails[ENGINE_SYSTEM_MAX_COMETS];
    vec4  u_cometColors[ENGINE_SYSTEM_MAX_COMETS];
    vec4  u_meteorHeads[ENGINE_SKY_MAX_METEORS];
    vec4  u_meteorTails[ENGINE_SKY_MAX_METEORS];
    int   u_cometCount;
    int   u_meteorCount;
};
