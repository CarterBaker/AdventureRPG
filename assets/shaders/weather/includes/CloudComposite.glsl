/*
 * Lays the weather pass's clouds over a surface another pass draws. Beside its cloud color and cover, the
 * weather pass writes a distance target: x = distance along the view ray to the cloud surface it drew in that
 * pixel, y = density per block of the fog around a camera standing inside a cloud, z and w = where the rain shafts
 * in front of that cloud begin along the ray and their optical depth, which the precipitation pass lays
 * (CloudRain). Clouds are solid, so a surface takes exactly the clouds standing in front of it. The weather target
 * is drawn at reduced resolution, so each of the four texels around a pixel counts only when its own cloud is
 * nearer than the surface, and a cloud's edge against terrain stays as clean as its edge against the sky. Inside a
 * cloud the weather pass draws no surfaces, only the fog's color, and the fog thickens with the surface's distance.
 * How much of a surface the clouds and fog hide is read on its own by passes that treat clouds apart from what lies
 * behind them, as the depth of field keeps clouds sharp over a blurred surface.
 */

const float CLOUD_COMPOSITE_NO_SURFACE = 60000.0;

vec4 sampleCloudInFront(sampler2D cloudColor, sampler2D cloudDistance, vec2 uv, float fragmentDistance) {
    ivec2 size     = textureSize(cloudColor, 0);
    vec2  position = uv * vec2(size) - 0.5;
    ivec2 base     = ivec2(floor(position));
    vec2  blend    = position - vec2(base);
    vec4  cloud    = vec4(0.0);

    for (int y = 0; y <= 1; y++) {
        for (int x = 0; x <= 1; x++) {
            ivec2 texel  = clamp(base + ivec2(x, y), ivec2(0), size - 1);
            float weight = (x == 0 ? 1.0 - blend.x : blend.x) * (y == 0 ? 1.0 - blend.y : blend.y);

            if (texelFetch(cloudDistance, texel, 0).x < fragmentDistance) {
                vec4 picture = texelFetch(cloudColor, texel, 0);
                cloud += vec4(picture.rgb * picture.a, picture.a) * weight;
            }
        }
    }

    return cloud;
}

float resolveCloudFog(sampler2D cloudDistance, vec2 uv, float fragmentDistance) {
    float fogDensity = textureLod(cloudDistance, uv, 0.0).y;

    if (fogDensity <= 0.0)
        return 0.0;

    return 1.0 - exp(-fragmentDistance * fogDensity);
}

vec3 compositeCloudScene(sampler2D cloudColor, sampler2D cloudDistance, vec2 uv, vec3 color, float fragmentDistance) {
    vec4 cloud = sampleCloudInFront(cloudColor, cloudDistance, uv, fragmentDistance);

    color = color * (1.0 - cloud.a) + cloud.rgb;

    float fog = resolveCloudFog(cloudDistance, uv, fragmentDistance);

    if (fog <= 0.0)
        return color;

    return mix(color, textureLod(cloudColor, uv, 0.0).rgb, fog);
}

float resolveCloudCover(sampler2D cloudColor, sampler2D cloudDistance, vec2 uv, float fragmentDistance) {
    float cloud = sampleCloudInFront(cloudColor, cloudDistance, uv, fragmentDistance).a;
    float fog   = resolveCloudFog(cloudDistance, uv, fragmentDistance);

    return clamp(1.0 - (1.0 - cloud) * (1.0 - fog), 0.0, 1.0);
}
