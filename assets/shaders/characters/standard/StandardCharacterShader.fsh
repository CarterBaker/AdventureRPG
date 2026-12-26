#version 330 core

/*
 * Fragment stage of every skinned character, writing the geometry buffer: fragments hidden by the instance's bone
 * mask or the material's alpha are discarded, the inside of a severed piece seen through its cuts is painted as
 * flesh, and the rest take the character's surface (skin, eyes, hair, cloth
 * and overlays painted from its appearance) with the normal map and detail fading with distance.
 */

in vec2 v_uv;
in vec3 v_viewPosition;
in vec3 v_viewNormal;
in vec3 v_surfacePosition;
in vec4 v_masks;
in float v_maskWeight;
flat in int v_zone;
flat in int v_instance;
flat in int v_tile;

#include "characters/includes/CharacterMaterial.glsl"
#include "characters/includes/CharacterSurface.glsl"
#include "characters/includes/CharacterHidden.glsl"
#include "characters/includes/CharacterNormal.glsl"
#include "characters/includes/CharacterSevered.glsl"
#include "includes/GBufferNormal.glsl"
#include "includes/GBufferSurface.glsl"

layout(location = 0) out vec4 gAlbedo;
layout(location = 1) out vec4 gNormal;
layout(location = 2) out vec4 gMaterial;
layout(location = 3) out vec4 gSurface;

void main() {
    if (isHiddenFragment(v_instance, v_maskWeight))
        discard;

    SeveredView severed = resolveSeveredView(v_instance, v_viewPosition, v_surfacePosition);

    if (severed.inside) {
        gAlbedo   = vec4(severed.color, 1.0);
        gNormal   = vec4(encodeSmoothNormal(severed.normal), 1.0);
        gMaterial = vec4(1.0, SEVERED_SPECULAR, 1.0, 1.0);
        gSurface  = encodeGBufferSurface(0.0, 0.0);
        return;
    }

    vec3           smoothView = resolveCharacterNormal(v_viewNormal, v_viewPosition);
    CharacterFrame frame      = resolveCharacterFrame(smoothView, v_viewPosition, v_uv);
    TileRead       tile       = resolveTileReadGrad(resolveCharacterTile(v_instance, v_tile), frame.uvDx, frame.uvDy);
    vec2           readUV     = clampCardUV(v_zone, v_uv, frame.uvDx, frame.uvDy);
    vec4           base       = sampleTileAlbedo(tile, readUV, frame.uvDx, frame.uvDy);

    if (base.a < TILE_ALPHA_CUTOFF)
        discard;

    CharacterMaterial material = sampleCharacterMaterial(tile, readUV, frame);
    CharacterSurface surface = resolveCharacterSurface(
        v_instance, v_zone, base.rgb, v_uv, v_masks, v_surfacePosition, v_viewPosition, frame, material);
    vec3 normalView = surface.normal;

    gAlbedo   = vec4(mix(surface.albedo, SEVERED_BLOOD_COLOR, severed.stain * SEVERED_STAIN_AMOUNT), 1.0);
    gNormal   = vec4(encodeSmoothNormal(normalView), 1.0);
    gMaterial = vec4(1.0, surface.specular, material.ao, 1.0);
    gSurface  = encodeGBufferSurface(material.metallic, material.emissive);
}
