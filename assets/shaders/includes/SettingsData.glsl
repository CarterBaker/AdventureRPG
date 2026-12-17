/*
 * The settings UBO, filled from the player's settings by SettingsSystem and per grid by GridBuildSystem: the render
 * distance, the radius of near surface detail, the distance characters keep their fine detail to, and the
 * anisotropic filtering every tile pool samples with.
 */

layout(std140) uniform SettingsData {
    float u_renderDistance;
    float u_detailRadius;
    float u_characterDetail;
    float u_textureAnisotropy;
};
