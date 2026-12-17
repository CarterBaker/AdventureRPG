/*
 * Unpacks a color packed into one whole number the way the engine packs every vertex and baked color: red, green
 * and blue a byte each from the top, read back to the unit range.
 */

vec3 unpackPackedColor(int packedColor) {
    return vec3(
        float((packedColor >> ENGINE_PACKED_COLOR_RED_SHIFT) & ENGINE_PACKED_COLOR_CHANNEL_MASK),
        float((packedColor >> ENGINE_PACKED_COLOR_GREEN_SHIFT) & ENGINE_PACKED_COLOR_CHANNEL_MASK),
        float(packedColor & ENGINE_PACKED_COLOR_CHANNEL_MASK)) * (1.0 / ENGINE_COLOR_CHANNEL_BYTE_MAX);
}
