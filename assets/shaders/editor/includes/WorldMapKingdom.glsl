/*
 * The World Map's Kingdoms layer on a globe: the land in the color of the banner of whoever holds it, with a line where
 * one holder's land meets another's, and nothing over the sea. The province image says which province each texel of the
 * globe's faces lies in, 24 bits across its colors, and by its alpha whether it is land; the holder image, a pixel to a
 * province, says who holds it in its lower rows, nobody at alpha 0, and in the rows above in what color. A pixel takes
 * the holder most of the four texels about it share, so borders run smooth when the map is close, and the line keeps
 * its width at every zoom.
 */

uniform sampler2D u_provinceTexture;
uniform sampler2D u_holderTexture;
uniform float     u_showKingdoms;

const int   KINGDOM_TEXELS      = ENGINE_MAP_KINGDOM_TEXELS;
const int   KINGDOM_CORNERS     = 4;
const int   KINGDOM_SIDES       = 4;
const int   KINGDOM_SEA         = -1;
const int   KINGDOM_FREE        = 0;
const float KINGDOM_TINT        = 0.56;
const float KINGDOM_LINE_PIXELS = 1.1;
const float KINGDOM_LINE_TINT   = 0.8;
const vec3  KINGDOM_LINE_COLOR  = vec3(0.07, 0.05, 0.04);
const vec2  KINGDOM_SIDE[4]     = vec2[4](vec2(1.0, 0.0), vec2(-1.0, 0.0), vec2(0.0, 1.0), vec2(0.0, -1.0));

int readKingdomBits(vec3 color) {
    ivec3 bytes = ivec3(color * 255.0 + 0.5);
    return bytes.r << 16 | bytes.g << 8 | bytes.b;
}

ivec2 toHolderPixel(int province) {
    int columns = textureSize(u_holderTexture, 0).x;
    return ivec2(province % columns, province / columns);
}

int readHolder(ivec2 texel, int face, out int province) {

    ivec2 inside = clamp(texel, ivec2(0), ivec2(KINGDOM_TEXELS - 1));
    vec4  ground = texelFetch(u_provinceTexture, ivec2(face * KINGDOM_TEXELS + inside.x, inside.y), 0);

    province = readKingdomBits(ground.rgb);

    if (ground.a < 0.5)
        return KINGDOM_SEA;

    vec4 holder = texelFetch(u_holderTexture, toHolderPixel(province), 0);

    return holder.a < 0.5 ? KINGDOM_FREE : readKingdomBits(holder.rgb) + 1;
}

int resolveHolder(vec2 place, int face, out int province) {

    ivec2 corner = ivec2(floor(place));
    vec2  within = place - vec2(corner);
    int   holders[KINGDOM_CORNERS];
    int   provinces[KINGDOM_CORNERS];
    float weights[KINGDOM_CORNERS];

    for (int i = 0; i < KINGDOM_CORNERS; i++) {
        ivec2 step = ivec2(i & 1, i >> 1);
        vec2  lean = mix(1.0 - within, within, vec2(step));
        holders[i] = readHolder(corner + step, face, provinces[i]);
        weights[i] = lean.x * lean.y;
    }

    int   best       = 0;
    float bestWeight = 0.0;

    for (int i = 0; i < KINGDOM_CORNERS; i++) {

        float weight = 0.0;

        for (int j = 0; j < KINGDOM_CORNERS; j++)
            weight += holders[j] == holders[i] ? weights[j] : 0.0;

        if (weight > bestWeight) {
            best       = i;
            bestWeight = weight;
        }
    }

    province = provinces[best];

    return holders[best];
}

vec3 applyWorldMapKingdoms(vec3 color, vec2 share, int face) {

    vec2 place = share * float(KINGDOM_TEXELS - 1);
    vec2 pixel = max(abs(dFdx(place)), abs(dFdy(place))) * KINGDOM_LINE_PIXELS;
    int  province;
    int  sideProvince;
    int  holder = resolveHolder(place, face, province);

    if (holder == KINGDOM_SEA)
        return color;

    if (holder != KINGDOM_FREE) {
        ivec2 row = ivec2(0, textureSize(u_holderTexture, 0).y / ENGINE_MAP_KINGDOM_HOLDER_ROWS);
        color = mix(color, texelFetch(u_holderTexture, toHolderPixel(province) + row, 0).rgb, KINGDOM_TINT);
    }

    for (int i = 0; i < KINGDOM_SIDES; i++) {

        int side = resolveHolder(place + KINGDOM_SIDE[i] * pixel, face, sideProvince);

        if (side != holder && side != KINGDOM_SEA)
            return mix(color, KINGDOM_LINE_COLOR, KINGDOM_LINE_TINT);
    }

    return color;
}
