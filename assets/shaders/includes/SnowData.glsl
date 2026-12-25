/*
 * The snow UBO, filled per grid from its SnowInstance: how deep the snow lies at every node of the window around the
 * grid and every height band above sea level, a byte each, packed four to an int; the window's first chunk, whether
 * any snow is known, and the deepest any lies; the snow's color with the share of its depth left under a foot; and
 * the snow fallen so far by the trail's own clock with how far round the player the trail reaches.
 */

layout(std140) uniform SnowData {
    ivec4 u_snowPack[ENGINE_SNOW_VECTOR_COUNT];
    ivec4 u_snowWindow;
    vec4  u_snowSurface;
    vec4  u_snowTrail;
};
