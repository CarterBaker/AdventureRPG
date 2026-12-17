#version 330 core

/*
 * The material chosen in the Materials tab shown on the Material Viewer's shape: every map read at its UV repeated
 * by the Tiling, the base color, normal strength and roughness and metallic offsets applied as the material brush
 * applies them, and lit by the editor viewers' light with a highlight as sharp as the surface is smooth and tinted
 * by its metalness.
 */

in vec3 vNormalView;
in vec3 vViewPosition;
in vec2 vUV;

#include "characters/includes/CharacterMaterial.glsl"
#include "editor/includes/ViewerLight.glsl"
#include "includes/MaterialSpecular.glsl"

uniform sampler2D u_albedoMap;
uniform sampler2D u_normalMap;
uniform sampler2D u_occlusionMap;
uniform sampler2D u_metallicMap;
uniform sampler2D u_roughnessMap;

uniform vec3 u_baseColor;
uniform vec4 u_surface;

out vec4 FragColor;

const float MATERIAL_VIEWER_CUTOUT           = 0.5;

void main() {
    vec2 uv = vUV * u_surface.x;
    vec2 imageUV = vec2(uv.x, 1.0 - uv.y);
    CharacterFrame frame = resolveCharacterFrame(normalize(vNormalView), vViewPosition, uv);

    vec4  albedo    = texture(u_albedoMap, imageUV);
    vec3  mapNormal = texture(u_normalMap, imageUV).rgb * 2.0 - 1.0;
    float ao        = texture(u_occlusionMap, imageUV).r;
    float metallic  = clamp(texture(u_metallicMap, imageUV).r + u_surface.w, 0.0, 1.0);
    float roughness = clamp(texture(u_roughnessMap, imageUV).r + u_surface.z, 0.0, 1.0);

    if (albedo.a < MATERIAL_VIEWER_CUTOUT)
        discard;

    vec3 base   = albedo.rgb * u_baseColor;
    vec3 bent   = normalize(vec3(mapNormal.xy * u_surface.y, mapNormal.z));
    vec3 normal = normalize(frame.basis * bent);

    vec3  lightView = resolveViewerLightView();
    vec3  halfway   = normalize(lightView + normalize(-vViewPosition));
    float facing    = max(dot(normal, lightView), 0.0);
    float shininess = resolveSpecularPower(1.0 - roughness);
    float highlight = pow(max(dot(normal, halfway), 0.0), shininess) * (1.0 - roughness) * facing;
    vec3  specular  = mix(vec3(MATERIAL_DIELECTRIC_REFLECTANCE), base, metallic) * highlight;
    vec3  diffuse   = base * resolveViewerLight(normal, ao) * mix(1.0, u_ambient, metallic);

    FragColor = vec4(diffuse + specular, 1.0);
}
