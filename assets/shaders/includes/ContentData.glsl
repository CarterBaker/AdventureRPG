/*
 * The content UBO, filled by ContentBufferSystem: each content type's tiles, reveal colour and reveal shares by
 * content ID. Its size and the packed content word's layout are the engine's.
 */

layout(std140) uniform ContentData {
    vec4  u_contentTiles[ENGINE_CONTENT_ID_COUNT];
    vec4  u_contentReveal[ENGINE_CONTENT_ID_COUNT];
    ivec4 u_contentRevealShares[ENGINE_CONTENT_ID_COUNT];
};
