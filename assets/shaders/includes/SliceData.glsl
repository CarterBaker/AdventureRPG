/*
 * The nine-slice UBO, filled by SpriteManager for each sprite drawn: its border, its texture size and whether its
 * middle stretches.
 */

layout(std140) uniform SliceData {
    vec4 u_border;
    vec2 u_texSize;
    float u_stretch;
};
