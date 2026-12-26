#version 330 core

/*
 * The precipitation pass: rain and snow drawn as streaks and flakes in layers of cells about the camera, each layer
 * drifting with the wind and falling at its kind's pace, hidden where the column below is sheltered, and grey
 * shafts of rain hanging under raining clouds in the distance.
 */

in  vec3 v_dir;
in  vec2 v_screenPos;
out vec4 fragColor;

#include "includes/CameraData.glsl"
#include "includes/TimeData.glsl"
#include "includes/SkyColorData.glsl"
#include "includes/PrecipitationData.glsl"
#include "includes/NoiseUtility.glsl"
#include "includes/WeatherMapData.glsl"
#include "includes/WeatherMapUtility.glsl"
#include "weather/includes/CloudDome.glsl"
#include "weather/includes/CloudRain.glsl"
#include "includes/Luma.glsl"
#include "includes/RotatedGrid.glsl"
#include "includes/Angles.glsl"

uniform sampler2D u_sceneDepth;
uniform sampler2D u_waterDepth;

uniform sampler2D u_cloudDistance;

uniform sampler2D u_snowflakeTexture;
uniform sampler2D u_raindropTexture;

struct PrecipitationKind {
    float fallSpeed;
    float cellRatio;
    float spacingRatio;
    float streakShare;
    float dropRadius;
    float pictureRadius;
    float densityMin;
    float densityMax;
    float dropShare;
    float alpha;
    float sway;
    float swayFrequency;
    float seed;
    bool  streak;
};

const PrecipitationKind PRECIPITATION_RAIN =
    PrecipitationKind(11.0, 0.3, 2.0, 0.4, 0.005, 0.009, 0.3, 1.0, 0.75, 0.65, 0.0, 0.0, 0.0, true);
const PrecipitationKind PRECIPITATION_SNOW =
    PrecipitationKind(1.4, 0.3, 1.0, 0.0, 0.012, 0.03, 0.15, 0.7, 0.6, 0.9, 0.12, 1.3, 101.0, false);

const float PRECIPITATION_EPSILON         = 0.0001;
const int   PRECIPITATION_BAND_COUNT      = 6;
const int   PRECIPITATION_BAND_STEPS      = 24;
const float PRECIPITATION_BAND_START      = 1.0;
const float PRECIPITATION_BAND_OVERLAP    = 0.2;
const float PRECIPITATION_BAND_SEED       = 17.0;
const float PRECIPITATION_DROP_SEED       = 7.0;
const float PRECIPITATION_NEAR_START      = 0.3;
const float PRECIPITATION_CELL_MARGIN     = 0.15;
const float PRECIPITATION_STEEP_FADE_LOW  = 0.05;
const float PRECIPITATION_STEEP_FADE_HIGH = 0.2;
const float PRECIPITATION_MAX_LEAN        = 3.0;
const float PRECIPITATION_COVERAGE_LIMIT  = 0.99;
const float PRECIPITATION_ZENITH_SHARE    = 0.4;
const float PRECIPITATION_NO_SCENE        = 1.0e30;
const int   PRECIPITATION_HEIGHTS_PER_VECTOR =
    ENGINE_PRECIPITATION_HEIGHTS_PER_INT * ENGINE_PRECIPITATION_INTS_PER_VECTOR;
const float PRECIPITATION_POLE_COSINE        = 0.99;
const float PRECIPITATION_PHASE_SALT         = 3.0;

const float RAIN_SHAFT_SHADE        = 0.55;
const float RAIN_SHAFT_SATURATION   = 0.4;

const float RAIN_HEAD_SHARE    = 0.3;
const float RAIN_BRIGHTNESS    = 1.1;
const float SNOW_SWAY_ASPECT   = 0.7;
const float SNOW_SWAY_SEED     = 5.0;
const float SNOW_FLAKE_CORE    = 0.5;
const float SNOW_BRIGHTNESS    = 1.5;
const float SNOW_SPIN_SPEED    = 0.6;
const float SNOW_SPIN_SEED     = 11.0;

const float PRECIPITATION_PICTURE_PIXELS_LOW  = 1.5;
const float PRECIPITATION_PICTURE_PIXELS_HIGH = 4.0;

float resolveSceneDistance(vec2 uv) {
    float depth = min(texture(u_sceneDepth, uv).r, texture(u_waterDepth, uv).r);

    if (depth >= 1.0)
        return PRECIPITATION_NO_SCENE;

    vec4 view = u_inverseProjection * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);

    return length(view.xyz / view.w);
}

float resolveCloudSurfaceDistance(vec2 uv) {
    ivec2 size  = textureSize(u_cloudDistance, 0);
    float cloud = texelFetch(u_cloudDistance, clamp(ivec2(uv * vec2(size)), ivec2(0), size - 1), 0).x;

    return cloud > 0.0 ? cloud : PRECIPITATION_NO_SCENE;
}

int resolveColumnTop(vec2 positionXZ) {
    ivec2 column = u_precipitationWindow.zw + ivec2(floor(positionXZ));
    ivec2 local  = column - u_precipitationWindow.xy;

    if (any(lessThan(local, ivec2(0))) || any(greaterThanEqual(local, ivec2(ENGINE_PRECIPITATION_MAP_SIZE))))
        return 0;

    ivec2 slot  = column & (ENGINE_PRECIPITATION_MAP_SIZE - 1);
    int   index = slot.y * ENGINE_PRECIPITATION_MAP_SIZE + slot.x;
    int   word  = u_precipitationColumns[index / PRECIPITATION_HEIGHTS_PER_VECTOR]
        [(index / ENGINE_PRECIPITATION_HEIGHTS_PER_INT) % ENGINE_PRECIPITATION_INTS_PER_VECTOR];
    int   shift = (index % ENGINE_PRECIPITATION_HEIGHTS_PER_INT) * ENGINE_PRECIPITATION_HEIGHT_BITS;

    return (word >> shift) & ENGINE_PRECIPITATION_HEIGHT_MASK;
}

bool isSheltered(vec3 position) {
    return position.y < float(resolveColumnTop(position.xz)) / float(ENGINE_PRECIPITATION_HEIGHTS_PER_BLOCK);
}

float samplePrecipitationPicture(sampler2D picture, vec2 uv, float pixelSpan) {
    if (any(lessThan(uv, vec2(-pixelSpan))) || any(greaterThan(uv, vec2(1.0 + pixelSpan))))
        return 0.0;

    return sampleRotatedGridBaseAlpha(picture, uv, vec2(pixelSpan));
}

float resolvePictureShare(float pictureRadius, float pixelFootprint) {
    return smoothstep(
        PRECIPITATION_PICTURE_PIXELS_LOW, PRECIPITATION_PICTURE_PIXELS_HIGH,
        pictureRadius / max(pixelFootprint, PRECIPITATION_EPSILON));
}

vec2 resolveLean(PrecipitationKind kind) {
    vec2  lean   = u_precipitationState.zw / kind.fallSpeed;
    float amount = length(lean);

    return amount > PRECIPITATION_MAX_LEAN ? lean * (PRECIPITATION_MAX_LEAN / amount) : lean;
}

float resolveColumnApproach(vec3 dir, vec3 lineDir, vec3 linePoint, out vec3 closest) {
    float beta  = dot(dir, lineDir);
    float along = dot(lineDir, linePoint);
    float t     = (dot(dir, linePoint) - beta * along) / max(1.0 - beta * beta, PRECIPITATION_EPSILON);

    closest = linePoint + lineDir * (t * beta - along);

    return t;
}

float resolveBandInner(int band) {
    return PRECIPITATION_BAND_START * exp2(float(band));
}

float resolveBandStart(int band) {
    return band == 0 ? PRECIPITATION_NEAR_START : resolveBandInner(band) * (1.0 - PRECIPITATION_BAND_OVERLAP);
}

float resolveBandEnd(int band) {
    return resolveBandInner(band) * 2.0 * (1.0 + PRECIPITATION_BAND_OVERLAP);
}

float resolveBandWeight(int band, float t) {
    float inner  = resolveBandInner(band);
    float outer  = inner * 2.0;
    float fadeIn = band == 0
        ? smoothstep(PRECIPITATION_NEAR_START, inner, t)
        : smoothstep(inner * (1.0 - PRECIPITATION_BAND_OVERLAP), inner * (1.0 + PRECIPITATION_BAND_OVERLAP), t);

    return fadeIn * (1.0 - smoothstep(
        outer * (1.0 - PRECIPITATION_BAND_OVERLAP), outer * (1.0 + PRECIPITATION_BAND_OVERLAP), t));
}

float resolveDropCoordinate(PrecipitationKind kind, float height, float spacing, float phase) {
    return (height + u_time * kind.fallSpeed) / spacing + phase;
}

float resolveDropLot(vec2 cellId, float drop, float seed) {
    return hash31(vec3(cellId, seed + drop * PRECIPITATION_DROP_SEED));
}

bool isDropRainedOn(PrecipitationKind kind, vec3 relativePosition, float lot) {
    return lot <= kind.dropShare * resolveCloudRainCover(relativePosition, vec2(1.0, 0.0));
}

float resolveRainDrop(
    PrecipitationKind kind, int band, vec3 dir, vec3 lineDir, vec3 linePoint, vec2 cellId, float seed,
    float spacing, float phase, float pixelAngle, float sceneDistance) {
    vec3  closest;
    float t = resolveColumnApproach(dir, lineDir, linePoint, closest);

    if (t <= PRECIPITATION_EPSILON || t >= sceneDistance)
        return 0.0;

    float coordinate = resolveDropCoordinate(kind, u_cameraPosition.y + closest.y, spacing, phase);
    float along      = fract(coordinate) * spacing;
    float extent     = spacing * kind.streakShare;
    float head       = extent * RAIN_HEAD_SHARE;
    float streak     = smoothstep(0.0, head, along) * (1.0 - smoothstep(head, extent, along));
    float lot        = resolveDropLot(cellId, floor(coordinate), seed);

    if (along > extent || lot > kind.dropShare)
        return 0.0;

    float pixelFootprint = pixelAngle * t;
    float footprint      = max(kind.dropRadius, pixelFootprint);
    float pictureShare   = resolvePictureShare(kind.pictureRadius, pixelFootprint);
    vec3  offset         = dir * t - closest;
    float across         = (1.0 - smoothstep(0.0, footprint, length(offset))) * kind.dropRadius / footprint;
    float shape          = across * streak;

    if (pictureShare > PRECIPITATION_EPSILON) {
        vec3  side    = normalize(cross(lineDir, dir));
        vec2  uv      = vec2(0.5 + 0.5 * dot(offset, side) / kind.pictureRadius, along / extent);
        float picture = samplePrecipitationPicture(
            u_raindropTexture, uv, pixelFootprint / (2.0 * kind.pictureRadius));

        shape = mix(shape, picture, pictureShare);
    }

    if (shape <= PRECIPITATION_EPSILON || isSheltered(u_cameraPosition + closest)
        || !isDropRainedOn(kind, closest, lot))
        return 0.0;

    return shape * resolveBandWeight(band, t);
}

float resolveSnowFlake(
    PrecipitationKind kind, int band, vec3 dir, vec3 lineDir, vec3 linePoint, vec2 cellId, float seed,
    float spacing, float phase, float cellSize, float pixelAngle, float sceneDistance) {
    vec3 closest;
    resolveColumnApproach(dir, lineDir, linePoint, closest);

    float coordinate = resolveDropCoordinate(kind, u_cameraPosition.y + closest.y, spacing, phase);
    float drop       = floor(coordinate + 0.5);
    float lot        = resolveDropLot(cellId, drop, seed);

    if (lot > kind.dropShare)
        return 0.0;

    float swayPhase = hash31(vec3(cellId, seed + drop * PRECIPITATION_DROP_SEED + SNOW_SWAY_SEED));
    float swayAt    = u_time * kind.swayFrequency + swayPhase * TWO_PI;
    vec3  sway      = vec3(sin(swayAt), 0.0, cos(swayAt * SNOW_SWAY_ASPECT)) * kind.sway * cellSize;
    vec3  flake     = closest - lineDir * ((coordinate - drop) * spacing / lineDir.y) + sway;
    float t         = dot(flake, dir);

    if (t <= PRECIPITATION_EPSILON || t >= sceneDistance)
        return 0.0;

    float pixelFootprint = pixelAngle * t;
    float footprint      = max(kind.dropRadius, pixelFootprint);
    float cover          = kind.dropRadius / footprint;
    float pictureShare   = resolvePictureShare(kind.pictureRadius, pixelFootprint);
    vec3  offset         = flake - dir * t;
    float shape          = (1.0 - smoothstep(footprint * SNOW_FLAKE_CORE, footprint, length(offset)))
        * cover * cover;

    if (pictureShare > PRECIPITATION_EPSILON) {
        vec3  pole    = abs(dir.y) > PRECIPITATION_POLE_COSINE ? vec3(1.0, 0.0, 0.0) : vec3(0.0, 1.0, 0.0);
        vec3  right   = normalize(cross(dir, pole));
        vec3  up      = cross(right, dir);
        float spinAt  = u_time * SNOW_SPIN_SPEED * (swayPhase - 0.5)
            + hash31(vec3(cellId, seed + drop * PRECIPITATION_DROP_SEED + SNOW_SPIN_SEED)) * TWO_PI;
        vec2  spin    = vec2(cos(spinAt), sin(spinAt));
        vec2  local   = vec2(dot(offset, right), dot(offset, up)) / kind.pictureRadius;
        vec2  turned  = vec2(local.x * spin.x - local.y * spin.y, local.x * spin.y + local.y * spin.x);
        float picture = samplePrecipitationPicture(
            u_snowflakeTexture, 0.5 + 0.5 * turned, pixelFootprint / (2.0 * kind.pictureRadius));

        shape = mix(shape, picture, pictureShare);
    }

    if (shape <= PRECIPITATION_EPSILON || isSheltered(u_cameraPosition + flake)
        || !isDropRainedOn(kind, flake, lot))
        return 0.0;

    return shape * resolveBandWeight(band, t);
}

float integratePrecipitationBand(
    PrecipitationKind kind, int band, vec3 dir, vec2 lean, vec3 lineDir, float pixelAngle, float intensity,
    float sceneDistance, float coverage) {
    float tStart = max(resolveBandStart(band), u_precipitationShelter);
    float tEnd   = min(resolveBandEnd(band), sceneDistance);

    if (tStart >= tEnd)
        return coverage;

    float cellSize = resolveBandInner(band) * kind.cellRatio;
    float spacing  = cellSize * kind.spacingRatio;
    float density  = mix(kind.densityMin, kind.densityMax, intensity);
    float seed     = kind.seed + float(band) * PRECIPITATION_BAND_SEED;

    vec2 origin   = (u_cameraPosition.xz + lean * u_cameraPosition.y) / cellSize;
    vec2 baseCell = floor(origin);
    vec2 local    = origin - baseCell;
    vec2 velocity = (dir.xz + lean * dir.y) / cellSize;
    vec2 position = local + velocity * tStart;
    vec2 cell     = floor(position);
    vec2 stepDir  = sign(velocity);
    vec2 tDelta   = 1.0 / max(abs(velocity), vec2(PRECIPITATION_EPSILON));
    vec2 tNext    = tStart + mix(position - cell, cell + 1.0 - position, step(0.0, stepDir)) * tDelta;

    for (int s = 0; s < PRECIPITATION_BAND_STEPS; s++) {
        vec2 cellId = baseCell + cell;

        if (hash31(vec3(cellId, seed)) <= density) {
            vec2 offset = mix(
                vec2(PRECIPITATION_CELL_MARGIN), vec2(1.0 - PRECIPITATION_CELL_MARGIN),
                vec2(hash31(vec3(cellId, seed + 1.0)), hash31(vec3(cellId, seed + 2.0))));
            vec2  column    = (cell + offset - local) * cellSize;
            vec3  linePoint = vec3(column.x, 0.0, column.y);
            float phase     = hash31(vec3(cellId, seed + PRECIPITATION_PHASE_SALT));
            float drop      = kind.streak
                ? resolveRainDrop(
                kind, band, dir, lineDir, linePoint, cellId, seed, spacing, phase, pixelAngle, sceneDistance)
                : resolveSnowFlake(
                kind, band, dir, lineDir, linePoint, cellId, seed, spacing, phase, cellSize, pixelAngle,
                sceneDistance);

            coverage += (1.0 - coverage) * drop * kind.alpha;
        }

        float tCell = min(tNext.x, tNext.y);

        if (tCell > tEnd || coverage > PRECIPITATION_COVERAGE_LIMIT)
            break;

        if (tNext.x < tNext.y) {
            tNext.x += tDelta.x;
            cell.x  += stepDir.x;
        } else {
            tNext.y += tDelta.y;
            cell.y  += stepDir.y;
        }
    }

    return coverage;
}

float integratePrecipitation(
    PrecipitationKind kind, vec3 dir, float pixelAngle, float intensity, float sceneDistance) {
    vec2  lean      = resolveLean(kind);
    vec3  lineDir   = normalize(vec3(-lean.x, 1.0, -lean.y));
    float alignment = dot(dir, lineDir);
    float steepFade = smoothstep(
        PRECIPITATION_STEEP_FADE_LOW, PRECIPITATION_STEEP_FADE_HIGH, sqrt(max(1.0 - alignment * alignment, 0.0)));
    float coverage  = 0.0;

    if (steepFade <= PRECIPITATION_EPSILON)
        return 0.0;

    for (int band = 0; band < PRECIPITATION_BAND_COUNT; band++) {
        coverage = integratePrecipitationBand(
            kind, band, dir, lean, lineDir, pixelAngle, intensity, sceneDistance, coverage);

        if (coverage > PRECIPITATION_COVERAGE_LIMIT)
            break;
    }

    return coverage * steepFade;
}

void main() {
    vec3  dir        = normalize(v_dir);
    float pixelAngle = length(fwidth(dir));
    float intensity  = u_precipitationState.x;
    float snow       = u_precipitationState.y;
    vec2  uv         = v_screenPos * 0.5 + 0.5;
    vec2  shaft      = sampleRainShaft(u_cloudDistance, uv);
    bool  falling    = intensity > PRECIPITATION_EPSILON;

    if (!falling && shaft.y <= PRECIPITATION_EPSILON)
        discard;

    float sceneDistance = resolveSceneDistance(uv);
    float shaftCover    = resolveRainShaftOpacity(shaft, sceneDistance);
    float dropDistance  = min(sceneDistance, resolveCloudSurfaceDistance(uv));
    float rain          = falling && snow < 1.0
        ? integratePrecipitation(PRECIPITATION_RAIN, dir, pixelAngle, intensity, dropDistance)
        : 0.0;
    float flakes        = falling && snow > 0.0
        ? integratePrecipitation(PRECIPITATION_SNOW, dir, pixelAngle, intensity, dropDistance)
        : 0.0;
    float coverage      = mix(rain, flakes, snow);

    if (coverage <= PRECIPITATION_EPSILON && shaftCover <= PRECIPITATION_EPSILON)
        discard;

    vec3  skyLight   = mix(u_skyHorizonColor, u_skyZenithColor, PRECIPITATION_ZENITH_SHARE);
    vec3  dropColor  = skyLight * mix(RAIN_BRIGHTNESS, SNOW_BRIGHTNESS, snow);
    vec3  shaftColor = mix(vec3(resolveLuma(skyLight)), skyLight, RAIN_SHAFT_SATURATION)
        * RAIN_SHAFT_SHADE;
    float shaftShown = shaftCover * (1.0 - coverage);

    fragColor = vec4(dropColor * coverage + shaftColor * shaftShown, coverage + shaftShown);
}
