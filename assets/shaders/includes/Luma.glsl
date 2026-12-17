/*
 * The perceived brightness of a color by the published luma coefficients: Rec. 601's for judging how bright a color
 * looks (antialiasing, clouds, rain shafts), and Rec. 709's, the primaries the frame is drawn in, for the photo
 * grade's contrast and saturation.
 */

const vec3 LUMA_REC601_WEIGHTS = vec3(0.299, 0.587, 0.114);
const vec3 LUMA_REC709_WEIGHTS = vec3(0.2126, 0.7152, 0.0722);

float resolveLuma(vec3 color) {
    return dot(color, LUMA_REC601_WEIGHTS);
}
