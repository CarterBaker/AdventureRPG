#version 330 core

/*
 * The UV Editor's wire overlay: the islands' edges and corners drawn over the canvas in UV space, each a quad whose
 * corners are pushed out on screen, a line's across itself to its width in pixels and a point's by its own offset,
 * the same way the character view widens its wires.
 */

#include "editor/includes/OverlayLine.glsl"

layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aOther;
layout(location = 2) in vec2 aShape;
layout(location = 3) in vec4 aColor;

uniform vec4 u_uvToClip;
uniform vec2 u_viewSize;

out vec4 vColor;

void main() {
    vec2 clip   = aPos.xy * u_uvToClip.xy + u_uvToClip.zw;
    vec2 offset = aShape;

    if (aShape.y == 0.0) {
        vec2 other = aOther.xy * u_uvToClip.xy + u_uvToClip.zw;
        offset = resolveOverlayAcross((other - clip) * u_viewSize, aShape.x);
    }

    vColor      = aColor;
    gl_Position = vec4(clip + offset * 2.0 / u_viewSize, 0.0, 1.0);
}
