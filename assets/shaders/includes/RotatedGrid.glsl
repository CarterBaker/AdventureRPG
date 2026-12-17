/*
 * Four-tap rotated-grid supersampling of a picture, the pattern hardware antialiasing uses: four reads spread over
 * one pixel's footprint on a turned grid and averaged, so a small picture drawn over the sky or a particle keeps a
 * clean edge at any size without a mip chain of its own.
 */

const int  ROTATED_GRID_TAP_COUNT = 4;
const vec2 ROTATED_GRID_TAPS[ROTATED_GRID_TAP_COUNT] = vec2[](
    vec2(-0.125, -0.375),
    vec2( 0.375, -0.125),
    vec2( 0.125,  0.375),
    vec2(-0.375,  0.125));

vec4 sampleRotatedGrid(sampler2D picture, vec2 uv, vec2 span) {
    vec4 sum = vec4(0.0);

    for (int i = 0; i < ROTATED_GRID_TAP_COUNT; i++)
        sum += texture(picture, uv + ROTATED_GRID_TAPS[i] * span);

    return sum / float(ROTATED_GRID_TAP_COUNT);
}

float sampleRotatedGridBaseAlpha(sampler2D picture, vec2 uv, vec2 span) {
    float sum = 0.0;

    for (int i = 0; i < ROTATED_GRID_TAP_COUNT; i++)
        sum += textureLod(picture, uv + ROTATED_GRID_TAPS[i] * span, 0.0).a;

    return sum / float(ROTATED_GRID_TAP_COUNT);
}
