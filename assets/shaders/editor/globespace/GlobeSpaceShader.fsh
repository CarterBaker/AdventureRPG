#version 330 core

#include "sky/util/StarField.glsl"

in vec2 vQuadUV;

uniform vec3 u_globeCamera;
uniform vec3 u_globeForward;
uniform vec3 u_globeRight;
uniform vec3 u_globeUp;
uniform float u_pixelAngle;

uniform float u_showStars;
uniform float u_showSun;
uniform float u_showMoon;
uniform float u_showAtmosphere;

uniform float u_siderealTurn;
uniform vec3  u_sunDirection;
uniform float u_sunRadius;
uniform vec3  u_moonCenter;
uniform float u_moonRadius;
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

// A globe world seen from space, worked to scale in globe radii, drawn once over the window after the globe itself
// with the very ray the globe's shader and the pick ray cast. Stars are the game's own catalogue (StarField) on the
// star sphere, turned by the world's sidereal time so the pole star stands over the north pole; the sun is a disc of
// its true apparent size at its true direction with a glare around it; the moon is a ball at its true distance and
// size, always turning the same face to the world as a tidally locked moon does, lit by the sun so its phase shows
// from wherever the camera stands, and darkened and reddened where it passes through the world's shadow. The
// atmosphere is single scattering through a shell of air (Rayleigh and Mie, each thinning with height by its own
// scale height, taken from the world's, and each as clear straight up as Earth's air), lit by the sun and shadowed
// by the world, which gives the blue limb, the bright day side haze and the red ring of sunsets around the
// terminator. Where the ray meets the globe only the air in front of it is laid over, so the globe beneath shows
// through.

const float PI                  = 3.14159265;
const int   PRIMARY_STEPS       = 16;
const int   LIGHT_STEPS         = 6;
const float RAYLEIGH_PHASE      = 0.05968310;
const float STAR_FIELD_RADIUS   = 0.0008;
const float STAR_BRIGHT_RADIUS  = 0.0016;
const float STAR_FIELD_FALLOFF  = 4.0;
const float NO_HIT              = 1e30;

// ── Geometry ───────────────────────────────────────────────────────────────

// The near and far distances along a ray at which it crosses a sphere, both NO_HIT when it misses
vec2 crossSphere(vec3 origin, vec3 ray, vec3 center, float radius) {
    vec3  offset = origin - center;
    float along  = dot(offset, ray);
    float reach  = along * along - (dot(offset, offset) - radius * radius);

    if (reach < 0.0)
        return vec2(NO_HIT);

    float root = sqrt(reach);

    return vec2(-along - root, -along + root);
}

// The distance at which a ray first strikes a ball ahead of its origin, NO_HIT when it does not
float strikeSphere(vec3 origin, vec3 ray, vec3 center, float radius) {
    vec2 cross = crossSphere(origin, ray, center, radius);

    if (cross.x >= 0.0)
        return cross.x;

    return cross.y >= 0.0 && cross.y < NO_HIT ? 0.0 : NO_HIT;
}

// ── Stars ──────────────────────────────────────────────────────────────────

// A direction in the globe's frame, north +Y and longitudes east of +Z, turned onto the star sphere, whose +Z is the
// north celestial pole and +X the vernal equinox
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

    float spread = max(radius, u_pixelAngle * 0.6);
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

// ── Sun ────────────────────────────────────────────────────────────────────

vec3 drawSun(vec3 ray) {
    float apart = acos(clamp(dot(ray, u_sunDirection), -1.0, 1.0));
    float disc  = max(u_sunRadius, u_pixelAngle);
    float limb  = clamp(apart / disc, 0.0, 1.0);
    float body  = (1.0 - smoothstep(1.0 - u_pixelAngle / disc, 1.0, limb)) * (1.0 - 0.4 * limb * limb);
    float glare = u_sunGlow * exp(-apart / (disc * u_sunGlowSpread));

    return u_sunColor * (body * u_sunIntensity + glare);
}

// ── Moon ───────────────────────────────────────────────────────────────────

// How far into the world's shadow a point stands: 1 deep in it, the edge softened by the sun's own width
float worldShadow(vec3 point) {
    float along = dot(point, u_sunDirection);

    if (along > 0.0)
        return 0.0;

    float apart = length(point - u_sunDirection * along);

    return 1.0 - smoothstep(1.0 - u_sunRadius * -along, 1.0 + u_sunRadius * -along, apart);
}

vec3 drawMoon(vec3 point) {
    vec3  normal  = normalize(point - u_moonCenter);
    vec3  facing  = normalize(-u_moonCenter);
    vec3  right   = normalize(cross(vec3(0.0, 1.0, 0.0), facing));
    vec3  up      = cross(facing, right);
    vec2  plane   = vec2(dot(normal, right), dot(normal, up)) * sign(dot(normal, facing) + 1e-4);
    vec3  picture = texture(u_moonTexture, 0.5 + 0.5 * plane * u_moonPictureFill).rgb;
    float lit     = max(dot(normal, u_sunDirection), 0.0);
    float shadow  = worldShadow(point);
    vec3  sunlit  = picture * lit * mix(vec3(1.0), u_moonEclipseTint, shadow);

    return sunlit * u_moonBrightness + picture * u_moonEarthshine;
}

// ── Atmosphere ─────────────────────────────────────────────────────────────

// The air's optical depth from a point toward the sun, Rayleigh in x and Mie in y; negative when the world blocks it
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

// Light the air scatters toward the camera along a ray up to a distance (rgb) and how much of what lies behind it
// still shows through (a)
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
    vec3  light      = u_sunIntensity * (rayleigh * scatterR * phaseR + mie * scatterM * phaseM);
    vec3  throughput = exp(-(extinctionR * viewDepth.x + extinctionM * viewDepth.y));

    return vec4(light, dot(throughput, vec3(1.0 / 3.0)));
}

// ── Main ───────────────────────────────────────────────────────────────────

vec3 expose(vec3 light) {
    return vec3(1.0) - exp(-light * u_exposure);
}

void main() {
    vec2  ndc   = vQuadUV * 2.0 - 1.0;
    vec3  ray   = normalize(u_globeForward + ndc.x * u_globeRight + ndc.y * u_globeUp);
    float globe = strikeSphere(u_globeCamera, ray, vec3(0.0), 1.0);
    float moon  = u_showMoon > 0.5 ? strikeSphere(u_globeCamera, ray, u_moonCenter, u_moonRadius) : NO_HIT;
    vec4  air   = u_showAtmosphere > 0.5 ? scatterAir(u_globeCamera, ray, min(globe, moon)) : vec4(0.0, 0.0, 0.0, 1.0);

    if (moon < globe) {
        vec3 color = drawMoon(u_globeCamera + ray * moon) * air.a + air.rgb;
        FragColor  = vec4(expose(color), 1.0);
        return;
    }

    if (globe < NO_HIT) {
        float cover = 1.0 - air.a;

        if (cover <= 0.0)
            discard;

        FragColor = vec4(min(expose(air.rgb) / cover, vec3(1.0)), cover);
        return;
    }

    vec3 space = vec3(0.0);

    if (u_showStars > 0.5)
        space += drawStars(ray);

    if (u_showSun > 0.5)
        space += drawSun(ray);

    FragColor = vec4(expose(space * air.a + air.rgb), 1.0);
}
