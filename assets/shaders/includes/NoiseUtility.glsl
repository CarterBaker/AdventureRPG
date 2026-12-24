/*
 * Shared noise primitives: a sine-free 3D hash, interleaved gradient noise for dithering, and rotated 3D value noise.
 * The hash multipliers and offsets are the published algorithms' own. Noise that tiles or never moves is baked into a
 * map and read instead (the ocean detail noise, the sky gradient noise); what stays here is per-pixel or per-cell
 * randomness and the few fields a bake would blur.
 */

const float HASH31_SCALE        = 0.1031;
const float HASH31_OFFSET       = 33.33;
const vec2  IGN_FREQUENCY       = vec2(0.06711056, 0.00583715);
const float IGN_SCALE           = 52.9829189;
const mat3  NOISE_BASIS         = mat3(0.00, 0.80, 0.60, -0.80, 0.36, -0.48, -0.60, -0.48, 0.64);

float hash31(vec3 p) {
    p = fract(p * HASH31_SCALE);
    p += dot(p, p.yzx + HASH31_OFFSET);
    return fract((p.x + p.y) * p.z);
}

float interleavedGradientNoise(vec2 pixel) {
    return fract(IGN_SCALE * fract(dot(pixel, IGN_FREQUENCY)));
}

float smoothNoise3D(vec3 p) {
    p = NOISE_BASIS * p;
    vec3 i = floor(p);
    vec3 f = fract(p);
    vec3 u = f * f * (3.0 - 2.0 * f);

    float n000 = hash31(i + vec3(0, 0, 0));
    float n100 = hash31(i + vec3(1, 0, 0));
    float n010 = hash31(i + vec3(0, 1, 0));
    float n110 = hash31(i + vec3(1, 1, 0));
    float n001 = hash31(i + vec3(0, 0, 1));
    float n101 = hash31(i + vec3(1, 0, 1));
    float n011 = hash31(i + vec3(0, 1, 1));
    float n111 = hash31(i + vec3(1, 1, 1));

    float nx00 = mix(n000, n100, u.x);
    float nx10 = mix(n010, n110, u.x);
    float nx01 = mix(n001, n101, u.x);
    float nx11 = mix(n011, n111, u.x);

    float nxy0 = mix(nx00, nx10, u.y);
    float nxy1 = mix(nx01, nx11, u.y);

    return mix(nxy0, nxy1, u.z);
}
