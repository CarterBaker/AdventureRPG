#version 330 core

/*
 * The flare of a shield where it was struck: white heat at the place itself, a sheet of cold light that thins out over
 * the shield and is brighter where the shield turns away from the eye, and rings running outward through it, all dying
 * away with the flare's age. Nothing at all is seen of the shield away from the blow.
 */

in vec3 vPoint;
in vec3 vViewPosition;
in vec3 vNormalView;
in vec4 vClip;
flat in vec3 vImpact;
flat in float vAge;
flat in float vReach;

#include "particles/includes/ParticleScene.glsl"

out vec4 fragColor;

const vec3  SHIELD_COLD         = vec3(0.16, 0.5, 1.0);
const vec3  SHIELD_PALE         = vec3(0.72, 0.93, 1.0);
const vec3  SHIELD_HEAT         = vec3(1.0, 0.72, 0.36);
const float SHIELD_SPREAD_SHARE = 0.75;
const float SHIELD_START_SHARE  = 0.3;
const float SHIELD_RING_COUNT   = 5.0;
const float SHIELD_RING_RUN     = 3.0;
const float SHIELD_RING_DEPTH   = 0.45;
const float SHIELD_FRONT_WIDTH  = 0.12;
const float SHIELD_THIN_POWER   = 1.4;
const float SHIELD_SHEET        = 0.95;
const float SHIELD_RIM          = 1.5;
const float SHIELD_RIM_POWER    = 2.5;
const float SHIELD_HEAT_REACH   = 1.6;
const float SHIELD_HEAT_FADE    = 3.0;
const float SHIELD_SOLID        = 0.7;
const float SHIELD_SOFT         = 0.4;
const float SHIELD_TURN         = 6.2831853;

void main() {
    float spread = vReach * SHIELD_SPREAD_SHARE;
    float away   = length(vPoint - vImpact);
    float along  = away / (spread * mix(SHIELD_START_SHARE, 1.0, sqrt(vAge)));

    if (along >= 1.0)
        discard;

    float visible = resolveParticleVisibility(resolveParticleScreen(vClip), length(vViewPosition), SHIELD_SOFT);

    if (visible <= 0.0)
        discard;

    float fade  = (1.0 - vAge) * (1.0 - vAge);
    float thin  = pow(1.0 - along, SHIELD_THIN_POWER);
    float rim   = pow(1.0 - abs(dot(normalize(vNormalView), normalize(vViewPosition))), SHIELD_RIM_POWER);
    float ring  = 1.0 - SHIELD_RING_DEPTH
                * (0.5 + 0.5 * cos(SHIELD_TURN * (along * SHIELD_RING_COUNT - vAge * SHIELD_RING_RUN)));
    float front = smoothstep(1.0 - 2.0 * SHIELD_FRONT_WIDTH, 1.0 - SHIELD_FRONT_WIDTH, along)
                * (1.0 - smoothstep(1.0 - SHIELD_FRONT_WIDTH, 1.0, along));
    float sheet = (thin * ring * (SHIELD_SHEET + SHIELD_RIM * rim) + front * SHIELD_SHEET * 0.5) * fade;
    float heat  = exp(-away * away / (SHIELD_HEAT_REACH * SHIELD_HEAT_REACH)) * pow(1.0 - vAge, SHIELD_HEAT_FADE);
    vec3  color = mix(SHIELD_COLD, SHIELD_PALE, clamp(thin * ring, 0.0, 1.0)) * sheet + SHIELD_HEAT * heat;
    float alpha = clamp((sheet * SHIELD_SOLID + heat) * visible, 0.0, 1.0);

    fragColor = vec4(min(color, vec3(1.0)) * visible, alpha);
}
