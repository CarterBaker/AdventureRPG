#version 330 core

/*
 * The squint laid over the view when the player looks into the sun: lids close in from top and bottom with soft
 * lashes and the view dims, as far as the sun is visible and the squint has grown.
 */

in  vec3 v_dir;
in  vec2 v_screenPos;
out vec4 fragColor;

uniform float u_squint;
uniform vec2  u_sunScreen;

uniform sampler2D u_sceneColor;

#include "includes/NoiseUtility.glsl"
#include "sky/util/SkySunVisibility.glsl"
#include "includes/Angles.glsl"

const float SQUINT_LID_CLOSURE   = 0.62;
const float SQUINT_LID_BOW       = 0.22;
const float SQUINT_LASH_SOFTNESS = 0.16;
const float SQUINT_LASH_GROWTH   = 0.12;
const float SQUINT_VIEW_DIMMING  = 0.15;
const vec3  SQUINT_LID_COLOR     = vec3(0.10, 0.035, 0.02);
const float SQUINT_CLEAR_OPEN    = 1.6;
const float SQUINT_CLEAR_CLOSED  = 0.12;
const float SQUINT_CLEAR_FALLOFF = 0.45;
const float SQUINT_BLUR_RADIUS   = 0.035;
const int   SQUINT_BLUR_TAPS     = 24;
const float SQUINT_GOLDEN_ANGLE  = 2.39996323;

float resolveLid(float towardLid, float across, float squint) {
    float softness = SQUINT_LASH_SOFTNESS + SQUINT_LASH_GROWTH * squint;
    float edge     = 1.0 + softness - squint * (SQUINT_LID_CLOSURE + SQUINT_LID_BOW * across * across);

    return smoothstep(edge - softness, edge, towardLid);
}

float resolveBlurAmount(vec2 screenPos, float aspect, float squint) {
    float clear    = mix(SQUINT_CLEAR_OPEN, SQUINT_CLEAR_CLOSED, squint);
    float distance = length(vec2(screenPos.x / aspect, screenPos.y));

    return smoothstep(clear, clear + SQUINT_CLEAR_FALLOFF, distance) * squint;
}

vec3 sampleBlurredScene(vec2 uv, float aspect, float amount) {
    vec2  scale = vec2(aspect, 1.0) * SQUINT_BLUR_RADIUS * amount;
    float turn  = interleavedGradientNoise(gl_FragCoord.xy) * TWO_PI;
    vec3  color = vec3(0.0);

    for (int i = 0; i < SQUINT_BLUR_TAPS; i++) {
        float radius = sqrt((float(i) + 0.5) / float(SQUINT_BLUR_TAPS));
        float angle  = float(i) * SQUINT_GOLDEN_ANGLE + turn;

        color += texture(u_sceneColor, uv + vec2(cos(angle), sin(angle)) * radius * scale).rgb;
    }

    return color / float(SQUINT_BLUR_TAPS);
}

void main() {
    float aspect = float(textureSize(u_sceneColor, 0).y) / float(textureSize(u_sceneColor, 0).x);
    float squint = clamp(u_squint, 0.0, 1.0) * resolveSunVisibility(u_sunScreen);
    float lids   = max(
        resolveLid(v_screenPos.y, v_screenPos.x, squint),
        resolveLid(-v_screenPos.y, v_screenPos.x, squint));
    float shade  = clamp(lids + squint * SQUINT_VIEW_DIMMING * (1.0 - lids), 0.0, 1.0);
    float blur   = lids < 1.0 ? resolveBlurAmount(v_screenPos, aspect, squint) : 0.0;
    vec3  scene  = vec3(0.0);

    if (blur > 0.0)
        scene = sampleBlurredScene(v_screenPos * 0.5 + 0.5, aspect, blur) * blur;

    fragColor = vec4(SQUINT_LID_COLOR * shade + scene * (1.0 - shade), shade + blur * (1.0 - shade));
}
