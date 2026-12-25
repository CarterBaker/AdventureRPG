/*
 * The gas a weather fills the air with: a gas giant's own hydrogen, a planet's dust in a storm. It thins with height
 * and hides whatever lies behind it by how much of it the sight crosses, in slow banks that drift with the wind, so
 * nothing of a ray is ever covered evenly. A ray that strikes nothing climbs out through all the gas above it.
 */

#include "includes/NoiseUtility.glsl"
#include "includes/CameraData.glsl"
#include "includes/SkyColorData.glsl"

const int   GAS_STEPS        = 4;
const float GAS_STEP_FIRST   = 0.35;
const float GAS_DEEP_SHADE   = 0.5;
const float GAS_THIN_SHADE   = 1.75;
const float GAS_BANK_METERS  = 90.0;
const float GAS_CURL_METERS  = 31.0;
const float GAS_BANK_SHARE   = 0.65;
const float GAS_BANK_SQUASH  = 2.2;
const float GAS_MIN_CLIMB    = 0.02;
const float GAS_SIGHT_DEPTHS = 2.5;

float sampleGasBank(vec3 point) {
    vec3  place = vec3(point.x, point.y * GAS_BANK_SQUASH, point.z);
    float bank  = smoothNoise3D(place / GAS_BANK_METERS);

    return mix(smoothNoise3D(place / GAS_CURL_METERS + bank * 2.0), bank, GAS_BANK_SHARE);
}

vec3 applyGas(vec3 color, vec3 dir, float reach) {
    if (u_skyGas.w <= 0.0)
        return color;

    vec3  origin = vec3(u_skyGasFlow.x, u_cameraPosition.y, u_skyGasFlow.y);
    float sight  = min(reach, GAS_SIGHT_DEPTHS / u_skyGas.w);
    float bank   = 0.0;
    float share  = GAS_STEP_FIRST;
    float total  = 0.0;

    for (int i = 0; i < GAS_STEPS; i++) {
        float weight = 1.0 - share * 0.6;
        bank  += sampleGasBank(origin + dir * sight * share * share) * weight;
        total += weight;
        share += (1.0 - GAS_STEP_FIRST) / float(GAS_STEPS);
    }

    bank /= total;

    float depth = reach * u_skyGas.w * mix(1.0, 2.0 * bank, u_skyGasFlow.z);

    return mix(color, u_skyGas.rgb * mix(GAS_THIN_SHADE, GAS_DEEP_SHADE, bank), 1.0 - exp(-depth));
}

vec3 applyGasOverSky(vec3 color, vec3 dir) {
    return applyGas(color, dir, u_skyGasFlow.w / max(dir.y, GAS_MIN_CLIMB));
}
