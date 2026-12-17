/*
 * The world target's surface layer: metalness in red, emission in green, and in blue whether the surface is distant
 * macro terrain painted as a backdrop, which the lighting pass lights in its own flat tones; alpha is always one.
 * Every shader drawing into the world target writes it.
 */

const vec4 GBUFFER_SURFACE_NONE    = vec4(0.0, 0.0, 0.0, 1.0);
const vec4 GBUFFER_SURFACE_PAINTED = vec4(0.0, 0.0, 1.0, 1.0);

vec4 encodeGBufferSurface(float metallic, float emissive) {
    return vec4(metallic, emissive, 0.0, 1.0);
}
