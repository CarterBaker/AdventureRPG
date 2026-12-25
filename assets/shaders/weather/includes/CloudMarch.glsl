/*
 * Finds where a ray from the camera first meets solid cloud, the rain shafts hanging beneath rain-bearing cloud in
 * front of it, and the fog around a camera standing inside one. A layer is a column of cloud over its shape field
 * (WeatherMapUtility), so no cloud is integrated along the ray: it steps through the layer's shell reading only the
 * cheap, unbumped column, which always contains the true cloud, until it lands inside one; there it checks the
 * bumped column and bisects onto the true surface. Every cloud is opaque, so the nearest surface across all layers
 * is the only one seen: each layer is marched only up to the nearest surface found so far, and only that one
 * surface is shaded, with its own normal. Steps lengthen with distance, since far cloud covers fewer pixels per
 * block, and the first step is offset per pixel by a share of the caller's jitter: enough that neighbouring rows
 * never sample identical depths, little enough that a cloud's outline stays one crisp edge rather than a dither of
 * hits and misses. A camera inside a cloud sees no surfaces at all, only the cloud's fog, read from the same bumped
 * column the surface is drawn from, so the fog starts exactly where the camera passes through the surface. Only the
 * rain is integrated, in a short march under the rain clouds' undersides (CloudRain). The engine prepends every
 * include to every stage of a program, so nothing here touches fragment-only built-ins; callers pass the jitter in.
 */

#include "includes/CameraData.glsl"
#include "includes/WeatherMapData.glsl"
#include "includes/WeatherMapUtility.glsl"
#include "weather/includes/CloudDome.glsl"
#include "weather/includes/CloudVisual.glsl"
#include "weather/includes/CloudRain.glsl"
#include "sky/util/SkyGas.glsl"

const int   CLOUD_MARCH_STEP_BUDGET  = 64;
const int   CLOUD_MARCH_REFINE_STEPS = 5;

const float CLOUD_MARCH_EPSILON                = 0.001;
const float CLOUD_MARCH_STEP_THICKNESS_RATIO   = 0.15;
const float CLOUD_MARCH_STEP_FEATURE_RATIO     = 0.5;
const float CLOUD_MARCH_DISTANCE_STEP_RATIO    = 0.02;
const float CLOUD_MARCH_FAR_STEP_FEATURE_RATIO = 1.0;
const float CLOUD_MARCH_REFINE_RATIO           = 0.35;
const float CLOUD_MARCH_THIN_RATIO             = 0.5;
const float CLOUD_MARCH_GAP_STEP_RATIO         = 2.0;
const float CLOUD_MARCH_MIN_STEP_RATIO         = 0.1;
const float CLOUD_MARCH_JITTER_SCALE           = 0.25;
const float CLOUD_MARCH_NORMAL_OFFSET_RATIO    = 0.2;
const float CLOUD_MARCH_UNBOUNDED_DISTANCE     = 1.0e30;

const int   RAIN_SHAFT_STEPS      = 24;
const float RAIN_SHAFT_HAZE_SHARE = 0.7;

const float CLOUD_FOG_DENSITY_PER_BLOCK  = 0.15;
const float CLOUD_FOG_EDGE_DENSITY_SHARE = 0.3;
const float CLOUD_FOG_EDGE_BLOCKS        = 4.0;

float resolveCloudLayerStepTarget(int layer) {
    return min(
        resolveCloudLayerThickness(layer) * CLOUD_MARCH_STEP_THICKNESS_RATIO,
        resolveCloudLayerFeatureSize(layer) * CLOUD_MARCH_STEP_FEATURE_RATIO);
}

vec2 resolveCloudMarchBumpFade(int layer, float t) {
    float bumpSize = resolveCloudLayerBumpSize(layer);

    return vec2(
        resolveCloudDetailFade(bumpSize, t),
        resolveCloudDetailFade(bumpSize / CLOUD_LAYER_BUMP_FINE_RATIO, t));
}

struct CloudHit {
    float       t;
    float       heightFraction;
    CloudColumn column;
};

float resolveCloudLayerHeightFraction(int layer, vec3 relativePosition) {
    float altitude = resolveCloudDomeAltitude(relativePosition, resolveCloudLayerCurvature(layer));
    return (altitude - resolveCloudLayerBaseAltitude(layer)) / resolveCloudLayerThickness(layer);
}

CloudColumn sampleCloudMarchColumn(int layer, vec3 rayDir, float t, bool bumped, out float heightFraction) {
    vec3 relativePosition = rayDir * t;

    heightFraction = resolveCloudLayerHeightFraction(layer, relativePosition);

    if (heightFraction < 0.0 || heightFraction > 1.0)
        return CLOUD_COLUMN_EMPTY;

    return resolveCloudColumn(
        layer,
        u_cameraPosition.xz + relativePosition.xz,
        bumped ? resolveCloudMarchBumpFade(layer, t) : vec2(0.0));
}

float resolveCloudColumnSafeStep(int layer, vec3 rayDir, float t, CloudColumn column, float heightFraction) {
    if (column.top <= column.bottom)
        return CLOUD_MARCH_UNBOUNDED_DISTANCE;

    float thickness = resolveCloudLayerThickness(layer);
    float gap       = max(column.bottom - heightFraction, heightFraction - column.top);
    float curvature = resolveCloudLayerCurvature(layer);
    float climb     = max(abs(dot(rayDir, resolveCloudDomeNormal(rayDir * t, curvature))), CLOUD_MARCH_EPSILON);

    if (gap > 0.0)
        return gap * thickness * min(1.0 / climb, CLOUD_MARCH_GAP_STEP_RATIO);

    return (column.top - column.bottom) * CLOUD_MARCH_THIN_RATIO * thickness / climb;
}

bool findCloudLayerSurface(int layer, vec3 rayDir, float tEnter, float tExit, float jitter, out CloudHit hit) {
    float stepTarget = resolveCloudLayerStepTarget(layer);
    float stepCeil   = resolveCloudLayerFeatureSize(layer) * CLOUD_MARCH_FAR_STEP_FEATURE_RATIO;
    float tOutside   = tEnter;
    float t          = tEnter + stepTarget * jitter * CLOUD_MARCH_JITTER_SCALE;
    bool  refined    = false;

    hit = CloudHit(tExit, 0.0, CLOUD_COLUMN_EMPTY);

    for (int s = 0; s < CLOUD_MARCH_STEP_BUDGET; s++) {
        if (t > tExit)
            break;

        float       heightFraction;
        CloudColumn column = sampleCloudMarchColumn(layer, rayDir, t, false, heightFraction);
        bool        inside = isInsideCloudColumn(column, heightFraction);

        if (inside) {
            column  = sampleCloudMarchColumn(layer, rayDir, t, true, heightFraction);
            refined = true;
        } else {
            refined = false;
        }

        if (isInsideCloudColumn(column, heightFraction)) {
            hit = CloudHit(t, heightFraction, column);

            for (int r = 0; r < CLOUD_MARCH_REFINE_STEPS; r++) {
                float       tMiddle = (tOutside + hit.t) * 0.5;
                float       middleFraction;
                CloudColumn middle  = sampleCloudMarchColumn(layer, rayDir, tMiddle, true, middleFraction);

                if (isInsideCloudColumn(middle, middleFraction))
                    hit = CloudHit(tMiddle, middleFraction, middle);
                else
                    tOutside = tMiddle;
            }

            return true;
        }

        float stepLength = clamp(t * CLOUD_MARCH_DISTANCE_STEP_RATIO, stepTarget, max(stepCeil, stepTarget));
        stepLength = min(stepLength, resolveCloudColumnSafeStep(layer, rayDir, t, column, heightFraction));

        if (refined)
            stepLength *= CLOUD_MARCH_REFINE_RATIO;

        tOutside = t;
        t       += max(stepLength, stepTarget * CLOUD_MARCH_MIN_STEP_RATIO);
    }

    return false;
}

float sampleCloudColumnDepth(int layer, vec2 positionXZ, vec2 bumpFade, float heightFraction) {
    return resolveCloudColumnDepth(resolveCloudColumn(layer, positionXZ, bumpFade), heightFraction);
}

vec3 resolveCloudSurfaceNormal(int layer, vec3 rayDir, CloudHit hit) {
    vec3  relativePosition = rayDir * hit.t;
    vec3  up               = resolveCloudDomeNormal(relativePosition, resolveCloudLayerCurvature(layer));
    float offset           = resolveCloudLayerBumpSize(layer) * CLOUD_MARCH_NORMAL_OFFSET_RATIO;
    vec2  position         = u_cameraPosition.xz + relativePosition.xz;
    vec2  bumpFade         = resolveCloudMarchBumpFade(layer, hit.t);
    float height           = hit.heightFraction;

    float depth = resolveCloudColumnDepth(hit.column, height);
    float east  = sampleCloudColumnDepth(layer, position + vec2(offset, 0.0), bumpFade, height);
    float south = sampleCloudColumnDepth(layer, position + vec2(0.0, offset), bumpFade, height);

    vec2  slope    = vec2(east - depth, south - depth) * resolveCloudLayerThickness(layer) / offset;
    bool  crown    = hit.column.top - height < height - hit.column.bottom;
    float vertical = crown ? -1.0 : 1.0;

    return normalize(-(vec3(slope.x, 0.0, slope.y) + up * vertical));
}

bool findNearestCloudSurface(vec3 rayDir, float jitter, out int hitLayer, out CloudHit hit) {
    int   layerCount       = min(u_weatherLayerCount, ENGINE_WEATHER_MAP_MAX_LAYERS);
    float limit            = resolveCloudDomeGroundDistance(rayDir);
    float horizontalLength = length(rayDir.xz);

    if (horizontalLength > CLOUD_MARCH_EPSILON)
        limit = min(limit, resolveWeatherMapReach() / horizontalLength);

    hitLayer = -1;
    hit      = CloudHit(limit, 0.0, CLOUD_COLUMN_EMPTY);

    for (int layer = 0; layer < layerCount; layer++) {
        float baseAltitude = resolveCloudLayerBaseAltitude(layer);
        float tEnter;
        float tExit;

        if (!resolveCloudDomeInterval(
            baseAltitude, baseAltitude + resolveCloudLayerThickness(layer), resolveCloudLayerCurvature(layer),
            rayDir, limit, tEnter, tExit))
            continue;

        CloudHit layerHit;

        if (!findCloudLayerSurface(layer, rayDir, tEnter, tExit, jitter, layerHit))
            continue;

        hitLayer = layer;
        hit      = layerHit;
        limit    = layerHit.t;
    }

    return hitLayer >= 0;
}

vec3 shadeCloudHit(vec3 rayDir, int layer, CloudHit hit) {
    CloudColumn column       = hit.column;
    float       columnHeight = (hit.heightFraction - column.bottom)
        / max(column.top - column.bottom, CLOUD_MARCH_EPSILON);

    vec3 painted = shadeCloudSurface(
        resolveCloudLight(rayDir), resolveCloudLayerAlbedo(layer), resolveCloudSurfaceNormal(layer, rayDir, hit),
        clamp(columnHeight, 0.0, 1.0), column.crease, u_weatherLayerShape[layer].w, length(rayDir.xz) * hit.t);

    return applyGas(painted, normalize(rayDir), length(rayDir) * hit.t);
}

vec2 resolveRainShaft(vec3 rayDir, float tLimit, float jitter) {
    int   layerCount = min(u_weatherLayerCount, ENGINE_WEATHER_MAP_MAX_LAYERS);
    float tEnter     = CLOUD_DOME_NO_HIT;
    float tExit      = 0.0;

    for (int layer = 0; layer < layerCount; layer++) {
        if (resolveCloudLayerPrecipitation(layer) <= CLOUD_MARCH_EPSILON)
            continue;

        float ceiling = resolveCloudLayerBaseAltitude(layer)
            + resolveCloudLayerUndersideCeiling(layer) * resolveCloudLayerThickness(layer);
        vec2  below;

        if (!intersectCloudDome(ceiling, resolveCloudLayerCurvature(layer), rayDir, below) || below.y <= 0.0)
            continue;

        tEnter = min(tEnter, max(below.x, 0.0));
        tExit  = max(tExit, min(below.y, tLimit));
    }

    if (tExit <= tEnter)
        return vec2(0.0);

    float span     = tExit - tEnter;
    float stepNorm = span / float(RAIN_SHAFT_STEPS * RAIN_SHAFT_STEPS);
    float start    = tExit;
    float depth    = 0.0;

    for (int s = 0; s < RAIN_SHAFT_STEPS; s++) {
        float along = (float(s) + jitter) / float(RAIN_SHAFT_STEPS);
        float t     = tEnter + span * along * along;
        float dt    = float(2 * s + 1) * stepNorm;
        vec3  point = rayDir * t;
        float cover = resolveCloudRainCover(point, vec2(0.0));

        if (cover <= CLOUD_MARCH_EPSILON)
            continue;

        float haze = resolveCloudHaze(length(point.xz)) * RAIN_SHAFT_HAZE_SHARE;

        start  = min(start, max(t - dt * 0.5, tEnter));
        depth += cover * CLOUD_RAIN_SHAFT_DENSITY_PER_BLOCK * (1.0 - haze) * dt;
    }

    return depth > 0.0 ? vec2(start, depth) : vec2(0.0);
}

float resolveCloudFog(out vec3 fogColor) {
    int   layerCount     = min(u_weatherLayerCount, ENGINE_WEATHER_MAP_MAX_LAYERS);
    float cameraAltitude = resolveCloudDomeCameraAltitude();

    fogColor = vec3(0.0);

    for (int layer = 0; layer < layerCount; layer++) {
        float thickness      = resolveCloudLayerThickness(layer);
        float heightFraction = (cameraAltitude - resolveCloudLayerBaseAltitude(layer)) / thickness;

        if (heightFraction < 0.0 || heightFraction > 1.0)
            continue;

        CloudColumn column = resolveCloudColumn(layer, u_cameraPosition.xz, resolveCloudMarchBumpFade(layer, 0.0));

        if (!isInsideCloudColumn(column, heightFraction))
            continue;

        float depthBlocks = resolveCloudColumnDepth(column, heightFraction) * thickness;
        float edge        = mix(CLOUD_FOG_EDGE_DENSITY_SHARE, 1.0, smoothstep(0.0, CLOUD_FOG_EDGE_BLOCKS, depthBlocks));

        fogColor = shadeCloudFog(resolveCloudLight(vec3(0.0, 1.0, 0.0)), resolveCloudLayerAlbedo(layer));

        return CLOUD_FOG_DENSITY_PER_BLOCK * u_weatherLayerShape[layer].z * edge;
    }

    return 0.0;
}
