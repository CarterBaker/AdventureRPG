/*
 * The post-processing UBO, filled by SettingsSystem from the player's settings: outline, anti-aliasing, depth of
 * field, bloom, colour grading and the screen effects.
 */

layout(std140) uniform PostProcessData {
    bool  u_outlineEnabled;
    int   u_outlineThickness;
    float u_outlineStrength;

    bool  u_antiAliasing;

    bool  u_dofEnabled;
    float u_dofStrength;
    float u_dofBlur;

    bool  u_bloomEnabled;
    float u_bloomIntensity;

    float u_brightness;
    float u_contrast;
    float u_saturation;

    float u_vignette;
    float u_chromaticAberration;
    float u_filmGrain;
};
