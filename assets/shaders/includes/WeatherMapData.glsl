/*
 * The weather map UBO, filled per grid by WeatherMapBufferSystem: every cell of the weather window, packed layer by
 * layer, each cloud layer's colour, shape, noise, surface and precipitation, the window's origin and the weather
 * dome, with the baked cloud noise beside it.
 */

uniform sampler2D u_cloudNoise;

layout(std140) uniform WeatherMapData {
    ivec4 u_weatherCells[ENGINE_WEATHER_MAP_CELL_COUNT];
    vec4  u_weatherLayerColor[ENGINE_WEATHER_MAP_MAX_LAYERS];
    vec4  u_weatherLayerShape[ENGINE_WEATHER_MAP_MAX_LAYERS];
    vec4  u_weatherLayerNoise[ENGINE_WEATHER_MAP_MAX_LAYERS];
    vec4  u_weatherLayerSurface[ENGINE_WEATHER_MAP_MAX_LAYERS];
    vec4  u_weatherLayerPrecipitation[ENGINE_WEATHER_MAP_PRECIPITATION_VECTORS];
    vec4  u_weatherMapOrigin;
    vec2  u_weatherDome;
    int   u_weatherLayerCount;
};
