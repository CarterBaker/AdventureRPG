#version 330 core

/*
 * The ground the UV Editor lays its islands on: the canvas backdrop with the texture being unwrapped drawn over the
 * checkerboard at the share the user chooses, read through the same tile streaming the game uses, so the islands
 * can be laid against the picture they cut.
 */

in vec2 vUV;

#include "includes/TileTextures.glsl"
#include "editor/includes/CanvasBackdrop.glsl"

uniform int   u_tileID;
uniform float u_textureShare;

out vec4 FragColor;

void main() {
    vec2 dx    = dFdx(vUV);
    vec2 dy    = dFdy(vUV);
    vec2 pixel = fwidth(vUV);
    vec3 color = u_backgroundColor.rgb;

    if (isOnCanvas(vUV)) {
        color = resolveCanvasChecker(vUV);

        if (u_tileID >= 0) {
            vec4 texel = sampleTileAlbedo(resolveTileReadGrad(u_tileID, dx, dy), vUV, dx, dy);
            color = mix(color, texel.rgb, texel.a * u_textureShare);
        }
    }

    FragColor = vec4(applyCanvasBorder(color, vUV, pixel * u_borderWidth), 1.0);
}
