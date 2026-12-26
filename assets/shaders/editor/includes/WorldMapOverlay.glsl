/*
 * The World Map's Weather and Day And Night layers, laid over the world's image the same way on the flat map and on the
 * globe. The weather image says which weather stands over a place and what share of its fall is snow, a texel to two
 * channels, and the table beside it says what each weather looks like from above: its clouds' color and cover, its gas'
 * color and depth, and its fall, wind, fullness and swirl. The four weathers about a pixel are blended, a few texels
 * apart and at a place the cloud noise frays, so no weather ends in a straight line, and never across a face's edge,
 * where its neighbour reads the same; their cover cuts the clouds out of the baked cloud noise, read about the globe on
 * three axes at repeats eight times apart and turned with the weather's own flow, so there is detail at every zoom and
 * the clouds drift. The clouds are lit from the north west like the land under them and lay a shadow on it. Rain shows
 * blue, snow pale and a storm dark, and a gas veils the ground in streaks. The caller hands the place in the images, as
 * the flat map and the globe's faces lay them out differently, and the night's share, which darkens everything under
 * it.
 */

uniform sampler2D u_weatherTexture;
uniform sampler2D u_weatherTable;
uniform sampler2D u_cloudNoise;
uniform float     u_showDayNight;
uniform float     u_showWeather;
uniform vec4      u_nightColor;
uniform float     u_nightStrength;
uniform vec4      u_twilightColor;
uniform float     u_twilightStrength;
uniform vec4      u_rainColor;
uniform vec4      u_snowColor;
uniform vec4      u_stormColor;
uniform float     u_fallStrength;

const int   WEATHER_TEXELS     = ENGINE_MAP_WEATHER_TEXELS;
const int   WEATHER_PER_PIXEL  = ENGINE_MAP_WEATHER_TEXELS_PER_PIXEL;
const int   WEATHER_ROW_CLOUD  = ENGINE_MAP_WEATHER_ROW_CLOUD;
const int   WEATHER_ROW_GAS    = ENGINE_MAP_WEATHER_ROW_GAS;
const int   WEATHER_ROW_FALL   = ENGINE_MAP_WEATHER_ROW_FALL;
const float WEATHER_CHANNEL    = 255.0;
const float WEATHER_CELLS      = 170.0;
const float WEATHER_FRAY       = 2.4;
const float WEATHER_FRAY_SCALE = 14.0;

const int   CLOUD_OCTAVES      = 4;
const float CLOUD_REPEATS      = 0.75;
const float CLOUD_REPEAT_STEP  = 8.0;
const float CLOUD_OCTAVE_FADE  = 0.42;
const float CLOUD_FOOTPRINT_LO = 2.0;
const float CLOUD_FOOTPRINT_HI = 8.0;
const float CLOUD_CONTRAST     = 1.45;
const float CLOUD_WARP         = 0.14;
const float CLOUD_WARP_REPEATS = 0.25;
const float CLOUD_EDGE         = 0.16;
const float CLOUD_LIFT         = 0.012;
const float CLOUD_LIFT_PIXELS  = 3.0;
const float CLOUD_RELIEF       = 0.55;
const float CLOUD_SHADOW       = 0.4;
const float CLOUD_THIN_ALPHA   = 0.5;
const float CLOUD_FULL_ALPHA   = 0.96;
const float GAS_STREAK         = 0.5;
const float STORM_WIND_LO      = 0.35;
const float STORM_WIND_HI      = 0.75;

struct MapWeather {
    vec4  cloud;
    vec4  gas;
    vec4  fall;
    float snow;
};

void addMapWeather(inout MapWeather weather, vec2 cell, int span, float weight) {

    ivec2 inside = ivec2(clamp(cell / WEATHER_CELLS, 0.0, 1.0) * float(WEATHER_TEXELS - 1) + 0.5);
    int   column = span * WEATHER_TEXELS + inside.x;
    vec4  pair   = texelFetch(u_weatherTexture, ivec2(column / WEATHER_PER_PIXEL, inside.y), 0);
    vec2  entry = column % WEATHER_PER_PIXEL == 0 ? pair.rg : pair.ba;
    int   id     = int(entry.x * WEATHER_CHANNEL + 0.5);
    vec4  cloud  = texelFetch(u_weatherTable, ivec2(id, WEATHER_ROW_CLOUD), 0);
    vec4  gas    = texelFetch(u_weatherTable, ivec2(id, WEATHER_ROW_GAS), 0);

    weather.cloud += vec4(cloud.rgb * cloud.a, cloud.a) * weight;
    weather.gas   += vec4(gas.rgb * gas.a, gas.a) * weight;
    weather.fall  += texelFetch(u_weatherTable, ivec2(id, WEATHER_ROW_FALL), 0) * weight;
    weather.snow  += entry.y * weight;
}

vec3 readCloudNoise(vec3 point, vec3 facing) {
    return texture(u_cloudNoise, point.zy).rgb * facing.x
         + texture(u_cloudNoise, point.xz).rgb * facing.y
         + texture(u_cloudNoise, point.xy).rgb * facing.z;
}

MapWeather readMapWeather(vec2 share, int span, vec3 fray) {

    vec2       inner   = smoothstep(0.0, 1.0, min(share, 1.0 - share) * WEATHER_CELLS * 0.5);
    vec2       place   = share * WEATHER_CELLS + (fray.xy - 0.5) * WEATHER_FRAY * inner;
    vec2       corner  = floor(place);
    vec2       within  = smoothstep(0.0, 1.0, place - corner);
    MapWeather weather = MapWeather(vec4(0.0), vec4(0.0), vec4(0.0), 0.0);

    addMapWeather(weather, corner, span, (1.0 - within.x) * (1.0 - within.y));
    addMapWeather(weather, corner + vec2(1.0, 0.0), span, within.x * (1.0 - within.y));
    addMapWeather(weather, corner + vec2(0.0, 1.0), span, (1.0 - within.x) * within.y);
    addMapWeather(weather, corner + vec2(1.0, 1.0), span, within.x * within.y);

    weather.cloud.rgb /= max(weather.cloud.a, 0.001);
    weather.gas.rgb   /= max(weather.gas.a, 0.001);

    return weather;
}

float readCloudShape(vec3 point, vec3 facing, float footprint) {

    float repeats = CLOUD_REPEATS;
    float weight  = 1.0;
    float total   = 1.0;
    float shape   = readCloudNoise(point * repeats, facing).x;

    for (int i = 1; i < CLOUD_OCTAVES; i++) {

        weight  *= CLOUD_OCTAVE_FADE;
        repeats *= CLOUD_REPEAT_STEP;

        float shown = weight * (1.0 - smoothstep(CLOUD_FOOTPRINT_LO, CLOUD_FOOTPRINT_HI, footprint * repeats));

        if (shown <= 0.0)
            break;

        shape += readCloudNoise(point * repeats, facing).x * shown;
        total += shown;
    }

    return (shape / total - 0.5) * CLOUD_CONTRAST + 0.5;
}

float cutCloud(float shape, float cover) {
    float edge = 1.0 - cover;
    return smoothstep(edge - CLOUD_EDGE, edge + CLOUD_EDGE, shape) * smoothstep(0.0, CLOUD_EDGE, cover);
}

vec3 applyWorldMapWeather(vec3 color, vec2 share, int span, vec3 point, vec3 facing, vec3 light) {

    vec3       fray      = readCloudNoise(point * WEATHER_FRAY_SCALE, facing);
    MapWeather weather   = readMapWeather(share, span, fray);
    float      footprint = length(fwidth(point)) * float(textureSize(u_cloudNoise, 0).x);
    vec3       swirl     = readCloudNoise(point * CLOUD_WARP_REPEATS, facing);
    vec3       drifted   = point + (swirl.zxy - 0.5) * CLOUD_WARP;
    float      lift      = min(CLOUD_LIFT, length(fwidth(point)) * CLOUD_LIFT_PIXELS);
    float      shape     = readCloudShape(drifted, facing, footprint);
    float      toward    = readCloudShape(drifted + light * lift, facing, footprint);
    float      cover     = weather.cloud.a;
    float      density   = cutCloud(shape, cover);
    float      shadow    = cutCloud(toward, cover);
    float      storm     = smoothstep(STORM_WIND_LO, STORM_WIND_HI, weather.fall.y) * weather.fall.x;

    float veil = weather.gas.a * mix(1.0, 0.5 + shape, GAS_STREAK * weather.fall.w);
    vec3  fall = mix(mix(u_rainColor.rgb, u_snowColor.rgb, weather.snow), u_stormColor.rgb, storm);
    float wet  = clamp(weather.fall.x * u_fallStrength * (0.5 + shape), 0.0, 1.0);
    vec3  lit  = weather.cloud.rgb * (1.0 + (shape - toward) * CLOUD_RELIEF * CLOUD_CONTRAST);

    color = mix(color, weather.gas.rgb, clamp(veil, 0.0, 1.0));
    color *= 1.0 - shadow * CLOUD_SHADOW;
    color = mix(color, mix(lit, fall, wet), density * mix(CLOUD_THIN_ALPHA, CLOUD_FULL_ALPHA, weather.fall.z));

    return color;
}

vec3 applyWorldMapNight(vec3 color, float night) {

    float twilight = 4.0 * night * (1.0 - night) * u_twilightStrength;

    color = mix(color, color * u_twilightColor.rgb, twilight);

    return mix(color, color * u_nightColor.rgb, night * u_nightStrength);
}
