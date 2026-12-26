/*
 * The space UBO, filled per grid from where its camera stands in the star system: every planet, the farthest first,
 * with its place in its own radii and its row of the globe picture, the way to its sun and how bright a point it makes,
 * the color and thickness of its air, and the three rows that turn a direction onto its ground, each marked with 1 on a
 * moon of the planet the grid stands on; the rings of the ringed planet that stands largest, with its place and its
 * pole; the square of ground painted under a ship near a planet, with the slot of the planet it lies on; and how many
 * planets there are, which slot is the one the grid stands on, and how many rings.
 */

layout(std140) uniform SpaceData {
    vec4 u_spacePlaces[ENGINE_SPACE_MAX_BODIES];
    vec4 u_spaceSuns[ENGINE_SPACE_MAX_BODIES];
    vec4 u_spaceAirs[ENGINE_SPACE_MAX_BODIES];
    vec4 u_spaceTurns[ENGINE_SPACE_TURN_ROWS];
    vec4 u_ringSpans[ENGINE_PLANET_MAX_RINGS];
    vec4 u_ringColors[ENGINE_PLANET_MAX_RINGS];
    vec4 u_ringPlace;
    vec4 u_ringPole;
    vec4 u_groundCenter;
    vec4 u_groundAxisS;
    vec4 u_groundAxisT;
    vec4 u_spaceView;
};
