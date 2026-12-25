#version 330 core

/*
 * The character view's wire overlay: the edges, vertices and markers the modelling tabs draw over the mesh, each a
 * quad whose corners are pushed out on screen, a line's across itself to its width in pixels and a point's by its
 * own offset, then drawn a little toward the camera so it shows over the surface it lies on. Where the mesh is so
 * fine on screen that its marks would hide the surface they lie on, they fade by how many pixels the edge a mark
 * stands for spans, a mark that spans nothing always drawn whole. A line running past the camera is cut at the near
 * plane before it is widened, so it keeps its width all the way.
 */

layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aOther;
layout(location = 2) in vec2 aShape;
layout(location = 3) in vec4 aColor;

#include "includes/CameraData.glsl"
#include "editor/includes/OverlayLine.glsl"

uniform float u_depthBias;
uniform float u_densityPixels;

const float DENSE_ALPHA = 0.08;
const float DENSE_SHARE = 0.25;

out vec4 vColor;

float resolveDensityFade(float depth) {
    float span = distance(aPos, aOther);

    if (u_densityPixels <= 0.0 || span <= 0.0)
        return 1.0;

    float pixels = span * u_projection[1][1] * 0.5 * u_viewport.y / depth;

    return mix(DENSE_ALPHA, 1.0, smoothstep(u_densityPixels * DENSE_SHARE, u_densityPixels, pixels));
}

vec4 clipToNear(vec4 point, vec4 other) {
    float inside = point.z + point.w;
    float otherInside = other.z + other.w;

    return inside < 0.0 && otherInside > 0.0 ? mix(point, other, inside / (inside - otherInside)) : point;
}

void main() {
    vec4 clip = u_viewProjection * vec4(aPos, 1.0);
    vec2 offset = aShape;

    if (aShape.y == 0.0) {
        vec4 otherClip = u_viewProjection * vec4(aOther, 1.0);
        vec4 nearClip = clipToNear(clip, otherClip);

        otherClip = clipToNear(otherClip, clip);
        clip = nearClip;

        vec2 direction = (otherClip.xy / otherClip.w - clip.xy / clip.w) * u_viewport;
        offset = resolveOverlayAcross(direction, aShape.x);
    }

    clip.xy += offset * 2.0 / u_viewport * clip.w;
    clip.z -= u_depthBias * clip.w;
    vColor = vec4(aColor.rgb, aColor.a * resolveDensityFade(max(clip.w, 0.0001)));
    gl_Position = clip;
}
