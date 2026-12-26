/*
 * The stars. Every star has its own place in the universe, so from every planet of a star system it keeps one place on
 * the star sphere, constellations hold their shapes and the sky can be steered by, while a flight to another star
 * slides the near ones across it and hardly moves the far. The sphere turns with the calendar: on a planet the bright
 * pole star stands still due north at the observer's latitude, a dimmer one marks the south pole, and the rest wheel
 * around them through the night and drift with the seasons. A dense field of faint points and the few brightest, drawn
 * as cartoon stars that swell from a point as they are neared, each have their own brightness, color and twinkle.
 * Twinkling grows toward the horizon where the air is thickest, faint stars drown first in moonlight, and all of them
 * fade as the sky brightens or clouds over. The stars themselves are read by StarField, which the editor's space views
 * share.
 */

#include "sky/util/StarField.glsl"
#include "includes/TimeData.glsl"
#include "includes/SkyColorData.glsl"
#include "includes/MoonLightData.glsl"
#include "includes/CelestialData.glsl"
#include "sky/util/SkyBodies.glsl"
#include "includes/Angles.glsl"

uniform sampler2D u_starTexture;

const float SKY_STAR_TWINKLE_SPEED_SPREAD   = 7.13;
const float SKY_STAR_TWINKLE_PHASE_SPREAD   = 13.0;
const float SKY_STAR_TWINKLE_BASE_SHARE     = 0.6;
const float SKY_STAR_TWINKLE_OVERTONE_PHASE = 1.91;
const float SKY_STAR_FIELD_RADIUS       = 0.0008;
const float SKY_STAR_FIELD_PIXEL_SHARE  = 0.6;
const float SKY_STAR_FIELD_FALLOFF      = 4.0;
const float SKY_STAR_FIELD_GAIN         = 1.4;

const float SKY_STAR_BRIGHT_RADIUS_MIN  = 0.0075;
const float SKY_STAR_BRIGHT_RADIUS_MAX  = 0.0130;
const float SKY_STAR_BRIGHT_TILT        = 0.35;
const float SKY_STAR_BRIGHT_PULSE       = 0.12;
const float SKY_STAR_BRIGHT_GLOW        = 0.12;
const float SKY_STAR_BRIGHT_GLOW_SPREAD = 1.4;
const float SKY_STAR_BRIGHT_TINT        = 0.35;
const float SKY_STAR_BRIGHT_REACH       = 1.5;
const float SKY_STAR_BRIGHT_SWELL       = 0.12;

const float SKY_STAR_POLE_NORTH_RADIUS  = 0.0170;
const float SKY_STAR_POLE_SOUTH_RADIUS  = 0.0120;
const float SKY_STAR_POLE_NORTH_TONE    = 0.97;
const float SKY_STAR_POLE_SOUTH_TONE    = 0.78;

const float SKY_STAR_TWINKLE_SPEED_MIN  = 1.5;
const float SKY_STAR_TWINKLE_SPEED_MAX  = 4.5;
const float SKY_STAR_TWINKLE_ZENITH     = 0.18;
const float SKY_STAR_TWINKLE_HORIZON    = 0.65;
const float SKY_STAR_TWINKLE_HEIGHT     = 0.6;
const float SKY_STAR_TWINKLE_OVERTONE   = 2.37;

const float SKY_STAR_DAYLIGHT_START     = 0.02;
const float SKY_STAR_DAYLIGHT_END       = 0.28;
const float SKY_STAR_EXTINCTION_HEIGHT  = 0.22;
const float SKY_STAR_EXTINCTION_FLOOR   = 0.25;
const float SKY_STAR_MOON_WASHOUT       = 4.2;
const float SKY_STAR_OVERCAST_FADE      = 1.0;

float resolveStarVisibility(vec3 dir) {
    float dark  = 1.0 - smoothstep(SKY_STAR_DAYLIGHT_START, SKY_STAR_DAYLIGHT_END, u_skyBlend.z * u_skyAtmosphere.w);
    float clear = clamp(1.0 - resolveSkyOvercast() * SKY_STAR_OVERCAST_FADE, 0.0, 1.0);
    float air   = mix(SKY_STAR_EXTINCTION_FLOOR, 1.0,
        smoothstep(0.0, SKY_STAR_EXTINCTION_HEIGHT, dir.y + u_skyAtmosphere.x));

    return dark * clear * air * resolveSkyBodyHorizon(dir);
}

float resolveStarTwinkleAmount(vec3 dir) {
    return mix(
        SKY_STAR_TWINKLE_HORIZON,
        SKY_STAR_TWINKLE_ZENITH,
        smoothstep(0.0, SKY_STAR_TWINKLE_HEIGHT, dir.y)) * (1.0 - u_skySpace.x);
}

float resolveStarTwinkle(float tone, float amount) {
    float speed = mix(SKY_STAR_TWINKLE_SPEED_MIN, SKY_STAR_TWINKLE_SPEED_MAX,
        fract(tone * SKY_STAR_TWINKLE_SPEED_SPREAD));
    float phase = tone * TWO_PI * SKY_STAR_TWINKLE_PHASE_SPREAD;
    float wave  = SKY_STAR_TWINKLE_BASE_SHARE * sin(u_time * speed + phase)
        + (1.0 - SKY_STAR_TWINKLE_BASE_SHARE)
        * sin(u_time * speed * SKY_STAR_TWINKLE_OVERTONE + phase * SKY_STAR_TWINKLE_OVERTONE_PHASE);

    return max(1.0 + amount * wave, 0.0);
}

vec3 resolveStarFieldLight(vec3 sphereDir, float pixelAngle, float twinkleAmount) {
    float tone;
    vec4  star = readFieldStar(resolveStarCubeFace(sphereDir), tone);

    if (star.w <= 0.0)
        return vec3(0.0);

    float magnitude = pow(star.w, SKY_STAR_FIELD_FALLOFF);
    float spread    = max(SKY_STAR_FIELD_RADIUS, pixelAngle * SKY_STAR_FIELD_PIXEL_SHARE);
    float energy    = SKY_STAR_FIELD_RADIUS / spread;
    float offset    = length(sphereDir - star.xyz) / spread;
    float washout   = clamp(1.0 - u_moonIntensity * SKY_STAR_MOON_WASHOUT * (1.0 - magnitude), 0.0, 1.0);

    return resolveStarColor(tone) * magnitude * energy * energy * exp(-offset * offset)
        * resolveStarTwinkle(tone, twinkleAmount) * washout * SKY_STAR_FIELD_GAIN;
}

vec3 drawStarPicture(
    vec3 color, vec3 dir, vec3 starDir, float radius, float tone,
    float pixelAngle, float visibility, float twinkleAmount) {
    float twinkle = resolveStarTwinkle(tone, twinkleAmount);
    float size    = radius * (1.0 + SKY_STAR_BRIGHT_PULSE * (twinkle - 1.0));
    vec2  plane   = resolveSkyBodyPlane(dir, starDir);
    float reach   = length(plane) / size;

    if (reach > SKY_STAR_BRIGHT_GLOW_SPREAD * 2.0)
        return color;

    vec3 starColor = mix(vec3(1.0), resolveStarColor(tone), SKY_STAR_BRIGHT_TINT);

    color += starColor * SKY_STAR_BRIGHT_GLOW * twinkle * visibility
        * exp(-reach * reach / (SKY_STAR_BRIGHT_GLOW_SPREAD * SKY_STAR_BRIGHT_GLOW_SPREAD));

    if (reach > SKY_STAR_BRIGHT_REACH)
        return color;

    vec2 local   = rotateSkyBodyPlane(plane, (tone * 2.0 - 1.0) * SKY_STAR_BRIGHT_TILT) / size;
    vec4 picture = sampleSkyBodyPicture(u_starTexture, 0.5 + 0.5 * local, pixelAngle / (2.0 * size));

    return layerSkyBodyPicture(color, picture, starColor, visibility);
}

vec3 drawBrightStars(
    vec3 color, vec3 dir, vec3 sphereDir, float pixelAngle, float visibility, float twinkleAmount) {
    vec3 face = resolveStarCubeFace(sphereDir);

    for (int slot = 0; slot < ENGINE_STAR_BRIGHT_SLOTS; slot++) {
        float tone;
        vec4  star = readBrightStar(face, slot, tone);

        if (star.w <= 0.0)
            continue;

        float radius = mix(SKY_STAR_BRIGHT_RADIUS_MIN, SKY_STAR_BRIGHT_RADIUS_MAX, star.w)
            * smoothstep(0.0, SKY_STAR_BRIGHT_SWELL, star.w);

        color = drawStarPicture(
            color, dir, transpose(mat3(u_starRotation)) * star.xyz, radius, tone,
            pixelAngle, visibility, twinkleAmount);
    }

    float poleVisibility = visibility * (1.0 - u_skySpace.x);

    if (poleVisibility <= 0.0)
        return color;

    color = drawStarPicture(
        color, dir, u_skyPole.xyz, SKY_STAR_POLE_NORTH_RADIUS, SKY_STAR_POLE_NORTH_TONE,
        pixelAngle, poleVisibility, twinkleAmount);

    return drawStarPicture(
        color, dir, -u_skyPole.xyz, SKY_STAR_POLE_SOUTH_RADIUS, SKY_STAR_POLE_SOUTH_TONE,
        pixelAngle, poleVisibility, twinkleAmount);
}

vec3 drawStars(vec3 color, vec3 dir, float pixelAngle) {
    float visibility = resolveStarVisibility(dir);

    if (visibility <= 0.0)
        return color;

    vec3  sphereDir     = normalize(mat3(u_starRotation) * dir);
    float twinkleAmount = resolveStarTwinkleAmount(dir);

    color += resolveStarFieldLight(sphereDir, pixelAngle, twinkleAmount) * visibility;

    return drawBrightStars(color, dir, sphereDir, pixelAngle, visibility, twinkleAmount);
}
