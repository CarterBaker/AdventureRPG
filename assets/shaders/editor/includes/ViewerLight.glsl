/*
 * The one light every editor viewport draws by, having no deferred lighting pass: a fixed light over an ambient
 * floor, darkened by the surface's own occlusion as the game's light darkens it. The normal it takes is the
 * view-space one the game's G-buffer would hold, so a tree, a ship, an item, a character or a material shaded as
 * the game shades it is lit alike in every viewer.
 */

#include "includes/CameraData.glsl"

uniform vec3  u_lightDirection;
uniform float u_ambient;

vec3 resolveViewerLightView() {
    return normalize(mat3(u_view) * -u_lightDirection);
}

float resolveViewerLight(vec3 viewNormal, float occlusion) {
    vec3  lightView = resolveViewerLightView();
    float diffuse   = max(dot(normalize(viewNormal), lightView), 0.0);

    return (u_ambient + (1.0 - u_ambient) * diffuse) * occlusion;
}
