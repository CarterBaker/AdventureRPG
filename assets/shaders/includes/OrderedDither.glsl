/*
 * A four by four ordered (Bayer) dither threshold for the fragment being drawn, sixteen evenly spread steps, for
 * every shader that fades a surface in or out by discarding a growing share of its pixels: trees handing over
 * between mesh and impostor, vehicles, ship previews and placement ghosts, so whatever fades hands over without
 * blending.
 */

const float ORDERED_DITHER_PATTERN[16] = float[16](
    0.0, 8.0, 2.0, 10.0,
    12.0, 4.0, 14.0, 6.0,
    3.0, 11.0, 1.0, 9.0,
    15.0, 7.0, 13.0, 5.0);
const float ORDERED_DITHER_STEPS = 16.0;
const int   ORDERED_DITHER_SIDE  = 4;

float resolveDitherThreshold() {
    ivec2 cell = ivec2(gl_FragCoord.xy) & (ORDERED_DITHER_SIDE - 1);

    return (ORDERED_DITHER_PATTERN[cell.y * ORDERED_DITHER_SIDE + cell.x] + 0.5) / ORDERED_DITHER_STEPS;
}
