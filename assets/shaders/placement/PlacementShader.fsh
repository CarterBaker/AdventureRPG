#version 330 core

in vec3 vViewPosition;

#include "includes/GBufferSurface.glsl"
#include "trees/includes/TreeDither.glsl"

layout(location = 0) out vec4 gAlbedo;
layout(location = 1) out vec4 gNormal;
layout(location = 2) out vec4 gMaterial;
layout(location = 3) out vec4 gSurface;

// The preview's colour in rgb and how strongly it glows in a; the share of its fragments drawn, the rest cut away in
// the trees' ordered pattern so what stands behind a ghost shows through it.
uniform vec4  u_placementColor;
uniform float u_placementCover;

/*
 * A placement preview writes the G-buffer flat: one colour, glowing as its
 * material says, so the frame and the ghost read green, red or black under
 * any light. The facet normal is rebuilt from screen-space derivatives, as
 * worn gear's is, since the frame is scaled to whatever cube it marks.
 */

void main() {
    if (resolveTreeFadeThreshold() > u_placementCover)
    discard;

    vec3 normalView = normalize(cross(dFdx(vViewPosition), dFdy(vViewPosition)));

    gAlbedo   = vec4(u_placementColor.rgb, 1.0);
    gNormal   = vec4(normalView, 1.0);
    gMaterial = vec4(1.0, 0.0, 1.0, 1.0);
    gSurface  = encodeGBufferSurface(0.0, u_placementColor.a);
}
