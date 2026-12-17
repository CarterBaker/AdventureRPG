/*
 * The World Map's Weather and Day And Night layers, laid over the world's image the same way on the flat map and on
 * the globe: the weather image's rain and then its clouds tinting the ground by their strengths, then the night's
 * share darkening it toward the night color, each only while its layer's eye is open. The caller hands the place in
 * each overlay image, as the flat map and the globe's faces lay them out differently.
 */

uniform sampler2D u_daylightTexture;
uniform sampler2D u_weatherTexture;
uniform vec2      u_weatherOffset;
uniform float     u_showDayNight;
uniform float     u_showWeather;
uniform vec4      u_nightColor;
uniform float     u_nightStrength;
uniform vec4      u_cloudColor;
uniform float     u_cloudStrength;
uniform vec4      u_rainColor;
uniform float     u_rainStrength;

vec3 applyWorldMapOverlays(vec3 color, vec2 weatherUV, vec2 daylightUV) {

    if (u_showWeather > 0.5) {
        vec2 weather = texture(u_weatherTexture, weatherUV - u_weatherOffset).rg;
        color = mix(color, u_rainColor.rgb, weather.g * u_rainStrength);
        color = mix(color, u_cloudColor.rgb, weather.r * u_cloudStrength);
    }

    if (u_showDayNight > 0.5) {
        float night = texture(u_daylightTexture, daylightUV).r;
        color = mix(color, color * u_nightColor.rgb, night * u_nightStrength);
    }

    return color;
}
