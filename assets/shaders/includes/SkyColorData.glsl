/*
 * The sky colour UBO, filled per grid by the sky: the zenith, horizon, glow, belt, cloud and fog colours of the
 * hour, how they blend, the atmosphere's state, the gas in the air, and how far the ground has given way to the
 * planet's globe as the camera leaves its sky, with the distance from which it does.
 */

layout(std140) uniform SkyColorData {
    vec3  u_skyZenithColor;
    vec3  u_skyHorizonColor;
    vec3  u_skyGlowColor;
    vec3  u_skyBeltColor;
    vec3  u_skyCloudColor;
    vec3  u_skyCloudLightColor;
    vec3  u_skyCloudShadowColor;
    vec3  u_skyFogColor;
    vec4  u_skyBlend;
    vec4  u_skyAtmosphere;
    vec4  u_skyGas;
    vec4  u_skyGasFlow;
    vec4  u_skySpace;
};
