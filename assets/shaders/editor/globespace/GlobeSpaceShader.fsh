#version 330 core

/*
 * The space round a globe world in the World Editor and the World Map, drawn
 * after the globe with the globe's own rays and to scale: the game's own star
 * field turned by the sidereal clock, the sun at its true direction and
 * apparent size with its glare, every moon at its distance and radius lit in
 * its phase and eclipsed in the world's shadow, the rings round its equator,
 * and the air over the globe single-scattered by Rayleigh and Mie, marched
 * along each ray and toward the sun, then exposed. Each body is drawn only
 * while its layer's eye is open.
 */

#include "sky/util/StarField.glsl"
#include "includes/Angles.glsl"
#include "includes/PlanetRing.glsl"
#include "editor/includes/GlobeView.glsl"

in vec2 vQuadUV;

uniform float u_pixelAngle;

uniform float u_showStars;
uniform float u_showSun;
uniform float u_showAtmosphere;

uniform float u_siderealTurn;
uniform vec3  u_sunDirection;
uniform vec3  u_starColor;
uniform float u_sunRadius;
uniform vec4  u_moonBodies[ENGINE_PLANET_MAX_MOONS];
uniform vec4  u_moonColors[ENGINE_PLANET_MAX_MOONS];
uniform int   u_moonCount;
uniform vec4  u_ringSpans[ENGINE_PLANET_MAX_RINGS];
uniform vec4  u_ringColors[ENGINE_PLANET_MAX_RINGS];
uniform int   u_ringCount;
uniform sampler2D u_moonTexture;

uniform float u_atmosphereHeight;
uniform float u_rayleighHeight;
uniform float u_mieHeight;
uniform vec3  u_rayleighDepth;
uniform float u_mieDepth;
uniform float u_mieExtinction;
uniform float u_mieAnisotropy;
uniform float u_sunIntensity;
uniform float u_exposure;
uniform vec3  u_sunColor;
uniform float u_sunGlow;
uniform float u_sunGlowSpread;
uniform float u_starGain;
uniform float u_moonPictureFill;
uniform float u_moonBrightness;
uniform vec3  u_moonEarthshine;
uniform vec3  u_moonEclipseTint;

out vec4 FragColor;

const int   PRIMARY_STEPS       = 16;
const int   LIGHT_STEPS         = 6;
const float RAYLEIGH_PHASE      = 0.05968310;
const float STAR_FIELD_RADIUS   = 0.0008;
const float STAR_BRIGHT_RADIUS  = 0.0016;
const float STAR_FIELD_FALLOFF  = 4.0;
const float NO_HIT              = 1e30;
const float STAR_PIXEL_SHARE    = 0.6;
const float SUN_LIMB_DARKENING  = 0.4;
const float MOON_FACING_BIAS    = 1e-4;
const float RING_MIN_SLOPE      = 1e-5;

vec2 crossSphere(vec3 origin, vec3 ray, vec3 center, float radius) {
    vec3  offset = origin - center;
    float along  = dot(offset, ray);
    float reach  = along * along - (dot(offset, offset) - radius * radius);

    if (reach < 0.0)
        return vec2(NO_HIT);

    float root = sqrt(reach);

    return vec2(-along - root, -along + root);
}

float strikeSphere(vec3 origin, vec3 ray, vec3 center, float radius) {
    vec2 cross = crossSphere(origin, ray, center, radius);

    if (cross.x >= 0.0)
        return cross.x;

    return cross.y >= 0.0 && cross.y < NO_HIT ? 0.0 : NO_HIT;
}

vec3 toStarSphere(vec3 direction) {
    float c = cos(u_siderealTurn);
    float s = sin(u_siderealTurn);

    return vec3(direction.z * c - direction.x * s, direction.x * c + direction.z * s, direction.y);
}

vec3 starLight(vec3 sphereDir, float cells, float density, float salt, float radius) {
    float seed;
    vec4  star = dealStar(resolveStarCubeFace(sphereDir), cells, density, salt, seed);

    if (star.w <= 0.0)
        return vec3(0.0);

    float spread = max(radius, u_pixelAngle * STAR_PIXEL_SHARE);
    float energy = radius / spread;
    float offset = length(sphereDir - star.xyz) / spread;

    return resolveStarColor(seed) * pow(star.w, STAR_FIELD_FALLOFF) * energy * energy * exp(-offset * offset);
}

vec3 drawStars(vec3 ray) {
    vec3 sphereDir = toStarSphere(ray);

    return (starLight(sphereDir, SKY_STAR_FIELD_CELLS, SKY_STAR_FIELD_DENSITY, SKY_STAR_FIELD_SALT, STAR_FIELD_RADIUS)
        + starLight(sphereDir, SKY_STAR_BRIGHT_CELLS, SKY_STAR_BRIGHT_DENSITY, SKY_STAR_BRIGHT_SALT,
        STAR_BRIGHT_RADIUS)) * u_starGain;
}

vec3 drawSun(vec3 ray) {
    float apart = acos(clamp(dot(ray, u_sunDirection), -1.0, 1.0));
    float disc  = max(u_sunRadius, u_pixelAngle);
    float limb  = clamp(apart / disc, 0.0, 1.0);
    float body  = (1.0 - smoothstep(1.0 - u_pixelAngle / disc, 1.0, limb)) * (1.0 - SUN_LIMB_DARKENING * limb * limb);
    float glare = u_sunGlow * exp(-apart / (disc * u_sunGlowSpread));

    return u_sunColor * u_starColor * (body * u_sunIntensity + glare);
}

float worldShadow(vec3 point) {
    float along = dot(point, u_sunDirection);

    if (along > 0.0)
        return 0.0;

    float apart = length(point - u_sunDirection * along);

    return 1.0 - smoothstep(1.0 - u_sunRadius * -along, 1.0 + u_sunRadius * -along, apart);
}

vec3 drawMoon(vec3 point, int moon) {
    vec3  center  = u_moonBodies[moon].xyz;
    vec3  normal  = normalize(point - center);
    vec3  facing  = normalize(-center);
    vec3  right   = normalize(cross(vec3(0.0, 1.0, 0.0), facing));
    vec3  up      = cross(facing, right);
    vec2  plane   = vec2(dot(normal, right), dot(normal, up)) * sign(dot(normal, facing) + MOON_FACING_BIAS);
    vec3  picture = texture(u_moonTexture, 0.5 + 0.5 * plane * u_moonPictureFill).rgb * u_moonColors[moon].rgb;
    float lit     = max(dot(normal, u_sunDirection), 0.0);
    float shadow  = worldShadow(point);
    vec3  sunlit  = picture * lit * mix(vec3(1.0), u_moonEclipseTint, shadow);

    return sunlit * u_starColor * u_moonBrightness + picture * u_moonEarthshine;
}

vec4 drawRing(vec3 ray, float limit) {
    if (u_ringCount == 0 || abs(ray.y) < RING_MIN_SLOPE)
        return vec4(0.0);

    float reach = -u_globeCamera.y / ray.y;

    if (reach <= 0.0 || reach >= limit)
        return vec4(0.0);

    vec3 point = u_globeCamera + ray * reach;
    vec4 ring  = resolvePlanetRing(length(point), u_ringSpans, u_ringColors, u_ringCount);

    return vec4(ring.rgb * resolvePlanetShade(point, u_sunDirection), ring.a);
}

vec2 sunwardDepth(vec3 point) {
    if (strikeSphere(point, u_sunDirection, vec3(0.0), 1.0) < NO_HIT)
        return vec2(-1.0);

    float span = crossSphere(point, u_sunDirection, vec3(0.0), 1.0 + u_atmosphereHeight).y / float(LIGHT_STEPS);
    vec2  depth = vec2(0.0);

    for (int i = 0; i < LIGHT_STEPS; i++) {
        float height = length(point + u_sunDirection * span * (float(i) + 0.5)) - 1.0;
        depth += exp(-height / vec2(u_rayleighHeight, u_mieHeight)) * span;
    }

    return depth;
}

vec4 scatterAir(vec3 origin, vec3 ray, float limit) {
    vec2 shell = crossSphere(origin, ray, vec3(0.0), 1.0 + u_atmosphereHeight);

    if (shell.x >= NO_HIT)
        return vec4(0.0, 0.0, 0.0, 1.0);

    float start = max(shell.x, 0.0);
    float span  = (min(shell.y, limit) - start) / float(PRIMARY_STEPS);

    if (span <= 0.0)
        return vec4(0.0, 0.0, 0.0, 1.0);

    vec3  scatterR    = u_rayleighDepth / u_rayleighHeight;
    float scatterM    = u_mieDepth / u_mieHeight;
    vec3  extinctionR = scatterR;
    float extinctionM = scatterM * u_mieExtinction;
    vec2  viewDepth   = vec2(0.0);
    vec3  rayleigh    = vec3(0.0);
    vec3  mie         = vec3(0.0);

    for (int i = 0; i < PRIMARY_STEPS; i++) {
        vec3  point   = origin + ray * (start + span * (float(i) + 0.5));
        float height  = length(point) - 1.0;
        vec2  density = exp(-height / vec2(u_rayleighHeight, u_mieHeight)) * span;

        viewDepth += density;

        vec2 lightDepth = sunwardDepth(point);

        if (lightDepth.x < 0.0)
            continue;

        vec3 fade = exp(-(extinctionR * (viewDepth.x + lightDepth.x) + extinctionM * (viewDepth.y + lightDepth.y)));

        rayleigh += density.x * fade;
        mie      += density.y * fade;
    }

    float cosine     = dot(ray, u_sunDirection);
    float g          = u_mieAnisotropy;
    float phaseR     = RAYLEIGH_PHASE * (1.0 + cosine * cosine);
    float phaseM     = 3.0 / (8.0 * PI) * ((1.0 - g * g) * (1.0 + cosine * cosine))
        / ((2.0 + g * g) * pow(1.0 + g * g - 2.0 * g * cosine, 1.5));
    vec3  light      = u_sunIntensity * u_starColor * (rayleigh * scatterR * phaseR + mie * scatterM * phaseM);
    vec3  throughput = exp(-(extinctionR * viewDepth.x + extinctionM * viewDepth.y));

    return vec4(light, dot(throughput, vec3(1.0 / 3.0)));
}

vec3 expose(vec3 light) {
    return vec3(1.0) - exp(-light * u_exposure);
}

void main() {
    vec2  ndc   = vQuadUV * 2.0 - 1.0;
    vec3  ray   = resolveGlobeRay(ndc);
    float globe = strikeSphere(u_globeCamera, ray, vec3(0.0), 1.0);
    float moon  = NO_HIT;
    int   which = 0;

    for (int i = 0; i < u_moonCount; i++) {
        float hit = strikeSphere(u_globeCamera, ray, u_moonBodies[i].xyz, u_moonBodies[i].w);

        if (hit < moon) {
            moon  = hit;
            which = i;
        }
    }

    float body = min(globe, moon);
    vec4  air  = u_showAtmosphere > 0.5 ? scatterAir(u_globeCamera, ray, body) : vec4(0.0, 0.0, 0.0, 1.0);
    vec4  ring = drawRing(ray, body);

    if (moon < globe) {
        vec3 color = drawMoon(u_globeCamera + ray * moon, which) * air.a + air.rgb;
        FragColor  = vec4(mix(expose(color), ring.rgb, ring.a), 1.0);
        return;
    }

    if (globe < NO_HIT) {
        float airCover = 1.0 - air.a;
        float cover    = 1.0 - air.a * (1.0 - ring.a);

        if (cover <= 0.0)
            discard;

        vec3 haze = airCover > 0.0 ? min(expose(air.rgb) / airCover, vec3(1.0)) : vec3(0.0);

        FragColor = vec4((haze * airCover * (1.0 - ring.a) + ring.rgb * ring.a) / cover, cover);
        return;
    }

    vec3 space = vec3(0.0);

    if (u_showStars > 0.5)
        space += drawStars(ray);

    if (u_showSun > 0.5)
        space += drawSun(ray);

    FragColor = vec4(mix(expose(space * air.a + air.rgb), ring.rgb, ring.a), 1.0);
}
