/*
 * The highlight a surface stores from its maps, the one rule characters and items share: a dielectric's own
 * specular scaled by its roughness about the neutral roughness the maps default to, and a metal's highlight, as
 * sharp as the metal is smooth, taking its place by its metalness. It also holds what every lit pass reads that
 * highlight by: the reflectance of a dielectric seen head on, and the power a highlight sharpens to between a rough
 * and a smooth surface.
 */

const float MATERIAL_ROUGHNESS_NEUTRAL      = 0.5;
const float MATERIAL_DIELECTRIC_REFLECTANCE = 0.04;
const float MATERIAL_SPECULAR_POWER_MIN     = 4.0;
const float MATERIAL_SPECULAR_POWER_MAX     = 256.0;

float resolveMaterialSpecular(float baseSpecular, float metallic, float roughness) {
    float dielectric = baseSpecular * (1.0 - roughness) / (1.0 - MATERIAL_ROUGHNESS_NEUTRAL);

    return mix(dielectric, 1.0 - roughness, metallic);
}

float resolveSpecularPower(float smoothness) {
    return mix(MATERIAL_SPECULAR_POWER_MIN, MATERIAL_SPECULAR_POWER_MAX, smoothness);
}
