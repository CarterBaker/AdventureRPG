/*
 * One bark fragment's G-buffer targets, for the fragment stage only: the rounded normal and crease TreeBark.glsl
 * works out, and the wood's tile read once per block at the wood's own position, dusted
 * with whatever snow lies about.
 */

#include "items/includes/BlockAlbedo.glsl"
#include "trees/includes/TreeBark.glsl"
#include "includes/SnowDust.glsl"

void shadeTreeBark(
    vec3 worldPos, vec3 modelPos, vec2 local, vec2 size, int tile, vec3 color, int face, int edges,
    mat3 rotation, out vec4 albedoOut, out vec4 normalOut, out vec4 materialOut) {
    float crease;
    vec3  normal = bevelTreeNormal(face, edges, local, size, crease);
    vec4  albedo = sampleBlockAlbedo(tile, modelPos, face);

    normal = normalize(rotation * normal);

    albedoOut   = vec4(dustWithSnow(albedo.rgb * color, worldPos, normal), 1.0);
    normalOut   = vec4(normalize(mat3(u_view) * normal), 1.0);
    materialOut = vec4(resolveCloudSunVisibility(worldPos), TREE_BARK_SPECULAR, crease, 1.0);
}
