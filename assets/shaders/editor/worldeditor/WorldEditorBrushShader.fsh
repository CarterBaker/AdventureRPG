#version 330 core

/*
 * The World Editor's brush outline over its flat image: a quad about the cursor drawing only the shared brush tip's
 * ring, so the user sees where and how wide the next stroke lands.
 */

#include "editor/includes/BrushTip.glsl"

in vec2 vQuadUV;

out vec4 FragColor;

void main() {
    float ring = resolveBrushRing(resolveBrushTipDistance(vQuadUV * 2.0 - 1.0));

    if (ring <= 0.0)
        discard;

    FragColor = vec4(u_ringColor.rgb, u_ringColor.a * ring);
}
