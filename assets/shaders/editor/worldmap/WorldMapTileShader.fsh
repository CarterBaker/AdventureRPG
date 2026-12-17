#version 330 core

/*
 * One tile of the flat World Map: the world's image for the tile's square of the map, with the map's Weather and
 * Day And Night layers laid over it at the same place in the world.
 */

#include "editor/includes/WorldMapOverlay.glsl"

in vec2 vQuadUV;

uniform sampler2D u_tileTexture;
uniform vec4      u_uvRect;
uniform vec4      u_worldRect;

out vec4 FragColor;

void main() {
    vec2 quad  = vec2(vQuadUV.x, 1.0 - vQuadUV.y);
    vec2 uv    = mix(u_uvRect.xy, u_uvRect.zw, quad);
    vec2 world = mix(u_worldRect.xy, u_worldRect.zw, quad);
    vec3 color = applyWorldMapOverlays(texture(u_tileTexture, uv).rgb, world, world);

    FragColor = vec4(color, 1.0);
}
