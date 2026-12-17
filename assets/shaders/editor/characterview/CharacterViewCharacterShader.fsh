#version 330 core

/*
 * A character in the editor's character views, shaded exactly as the game shades it, its tile, material and surface
 * resolved through the shared character includes, then lit by the editor viewers' light through the game's toon
 * lighting with its sky reflection and the cornea's highlight, so the modelling tabs show the character as the game
 * will.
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

#include "includes/CameraData.glsl"
#include "characters/includes/CharacterMaterial.glsl"
#include "characters/includes/CharacterSurface.glsl"
#include "characters/includes/CharacterHidden.glsl"
#include "characters/includes/CharacterNormal.glsl"
#include "postprocessing/lighting/includes/ToonLighting.glsl"
#include "postprocessing/lighting/includes/SkyReflection.glsl"
#include "editor/includes/ViewerLight.glsl"

out vec4 FragColor;

void main() {
    if (isHiddenFragment(v_instance, v_maskWeight))
        discard;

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
    vec3  albedo    = surface.albedo;
    float specular  = surface.specular;

    vec3  viewDir   = normalize(-v_viewPosition);
    vec3  lightView = resolveViewerLightView();
    vec3  halfway   = normalize(lightView + viewDir);
    float diffuse   = max(dot(normalView, lightView), 0.0);
    float highlight = specular * pow(max(dot(normalView, halfway), 0.0), resolveSpecularPower(specular));
    vec3  light     = vec3(1.0 - u_ambient);

    vec3 reflection = resolveSkyReflection(mat3(u_inverseView) * normalView, mat3(u_inverseView) * viewDir, specular,
        material.ao)
        + resolveCorneaHighlight(normalView, halfway, specular, light);

    FragColor = vec4(resolveToonLight(albedo, normalView, viewDir, diffuse, 1.0, highlight, 0.0,
        u_ambient * material.ao, light, vec3(0.0)) + reflection, 1.0);
}
