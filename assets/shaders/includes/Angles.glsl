/*
 * The circle's constants every shader turns angles by: pi, its double for a full turn, its half and quarter for the
 * right angle and the diagonal, and four over pi for the octahedral and cube face mappings, kept once here so no
 * shader types its own.
 */

const float PI           = 3.14159265359;
const float TWO_PI       = 6.28318530718;
const float HALF_PI      = 1.57079632679;
const float QUARTER_PI   = 0.78539816340;
const float FOUR_OVER_PI = 1.27323954474;
