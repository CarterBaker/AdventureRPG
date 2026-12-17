#version 330 core

/*
 * Fragment stage of the placement ghost: drawn in the color that says whether the game takes the placement, see-
 * through by the ordered dither at the ghost's cover, so the world shows through it without blending.
 */

in vec3 vViewPosition;

#include "includes/GBufferSurface.glsl"
#include "includes/OrderedDither.glsl"

layout(location = 0) out vec4 gAlbedo;
layout(location = 1) out vec4 gNormal;
layout(location = 2) out vec4 gMaterial;
layout(location = 3) out vec4 gSurface;

uniform vec4  u_placementColor;
uniform float u_placementCover;

void main() {
    if (resolveDitherThreshold() > u_placementCover)
        discard;

    vec3 normalView = normalize(cross(dFdx(vViewPosition), dFdy(vViewPosition)));

    gAlbedo   = vec4(u_placementColor.rgb, 1.0);
    gNormal   = vec4(normalView, 1.0);
    gMaterial = vec4(1.0, 0.0, 1.0, 1.0);
    gSurface  = encodeGBufferSurface(0.0, u_placementColor.a);
}
