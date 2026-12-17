/*
 * Shared noise primitives: a sine-free 3D hash, interleaved gradient noise for dithering, rotated 3D value noise and
 * its fractal sum, and periodic 2D gradient noise on a PCG hash, which tiles over any whole number of cells so a
 * field can wrap with the world. The hash multipliers and offsets are the published algorithms' own.
 */

const float HASH31_SCALE        = 0.1031;
const float HASH31_OFFSET       = 33.33;
const vec2  IGN_FREQUENCY       = vec2(0.06711056, 0.00583715);
const float IGN_SCALE           = 52.9829189;
const mat3  NOISE_BASIS         = mat3(0.00, 0.80, 0.60, -0.80, 0.36, -0.48, -0.60, -0.48, 0.64);
const int   FBM_OCTAVES         = 3;
const float FBM_FIRST_AMPLITUDE = 0.5;
const float FBM_LACUNARITY      = 2.0;
const float FBM_GAIN            = 0.5;
const uint  PCG_MULTIPLIER      = uint(ENGINE_OCEAN_NOISE_PCG_MULTIPLIER);
const uint  PCG_INCREMENT       = uint(ENGINE_OCEAN_NOISE_PCG_INCREMENT);
const uint  PCG_SEED_MULTIPLIER = uint(ENGINE_OCEAN_NOISE_PCG_SEED_MULTIPLIER);
const uint  PCG_SHIFT           = uint(ENGINE_OCEAN_NOISE_PCG_SHIFT);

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

float fbmNoise3D(vec3 p) {
    float sum       = 0.0;
    float amplitude = FBM_FIRST_AMPLITUDE;

    for (int i = 0; i < FBM_OCTAVES; i++) {
        sum       += amplitude * smoothNoise3D(p);
        p         *= FBM_LACUNARITY;
        amplitude *= FBM_GAIN;
    }

    return sum;
}

float fbmNoise2D(vec2 p) {
    return fbmNoise3D(vec3(p, 0.0));
}

uvec2 pcgHash2D(uvec2 v) {
    v = v * PCG_MULTIPLIER + PCG_INCREMENT;
    v.x += v.y * PCG_MULTIPLIER;
    v.y += v.x * PCG_MULTIPLIER;
    v = v ^ (v >> PCG_SHIFT);
    v.x += v.y * PCG_MULTIPLIER;
    v.y += v.x * PCG_MULTIPLIER;
    v = v ^ (v >> PCG_SHIFT);
    return v;
}

vec2 periodicGradient2D(vec2 lattice, uint seed) {
    uvec2 h = pcgHash2D(uvec2(lattice) + uvec2(seed, seed * PCG_SEED_MULTIPLIER));
    return vec2(h) * ENGINE_OCEAN_NOISE_GRADIENT_SCALE - 1.0;
}

float periodicGradientNoise2D(vec2 p, vec2 period, uint seed) {
    vec2 cell = floor(p);
    vec2 f = p - cell;
    vec2 u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);

    vec2 c0 = mod(cell, period);
    vec2 c1 = mod(cell + 1.0, period);

    float n00 = dot(periodicGradient2D(vec2(c0.x, c0.y), seed), f - vec2(0.0, 0.0));
    float n10 = dot(periodicGradient2D(vec2(c1.x, c0.y), seed), f - vec2(1.0, 0.0));
    float n01 = dot(periodicGradient2D(vec2(c0.x, c1.y), seed), f - vec2(0.0, 1.0));
    float n11 = dot(periodicGradient2D(vec2(c1.x, c1.y), seed), f - vec2(1.0, 1.0));

    return mix(mix(n00, n10, u.x), mix(n01, n11, u.x), u.y);
}
