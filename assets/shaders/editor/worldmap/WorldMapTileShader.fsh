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
uniform vec2      u_weatherTurn;
uniform sampler2D u_daylightTexture;

const vec3 MAP_FACING = vec3(0.0, 1.0, 0.0);
const vec3 MAP_LIGHT  = vec3(ENGINE_MAP_LIGHT_X, 0.0, ENGINE_MAP_LIGHT_Z);

out vec4 FragColor;

void main() {
    vec2 quad  = vec2(vQuadUV.x, 1.0 - vQuadUV.y);
    vec2 uv    = mix(u_uvRect.xy, u_uvRect.zw, quad);
    vec2 world = mix(u_worldRect.xy, u_worldRect.zw, quad);
    vec3 color = texture(u_tileTexture, uv).rgb;

    if (u_showWeather > 0.5) {
        vec2 drifted = world - u_weatherTurn;
        color = applyWorldMapWeather(color, world, 0, vec3(drifted.x, 0.0, drifted.y), MAP_FACING, MAP_LIGHT);
    }

    if (u_showDayNight > 0.5)
        color = applyWorldMapNight(color, texture(u_daylightTexture, world).r);

    FragColor = vec4(color, 1.0);
}
