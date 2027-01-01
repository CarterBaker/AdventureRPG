#version 330 core

/*
 * A book lying open: its cover, the pages before and behind the open ones at either side, the two open pages and, while
 * one is turned, that leaf bent over them with its shadow. All paper is read from one tile of grain, clouding and
 * spots, each page from a place of its own in it, and is as yellow as the book is old. The leaf is an arc of a circle
 * seen from above, so where a point on the screen lies on it is solved and never searched for. PageTurnStruct bends
 * the words on it the same way.
 */

in vec2 v_uv;
out vec4 out_color;

uniform sampler2D u_sprite;
uniform vec4 u_color;
uniform vec4 u_cover;
uniform vec4 u_book;
uniform vec4 u_sheets;
uniform vec4 u_turn;

const float ASPECT      = ENGINE_BOOK_SPREAD_ASPECT;
const float PAGE_WIDTH  = ENGINE_BOOK_PAGE_WIDTH * ENGINE_BOOK_SPREAD_ASPECT;
const float PAGE_HEIGHT = ENGINE_BOOK_PAGE_HEIGHT;
const float LIFT        = ENGINE_BOOK_LEAF_LIFT;

const float COVER_ROUND    = 0.018;
const float STACK_LEAST    = 0.004;
const float STACK_MOST     = 0.022;
const float STACK_LINES    = 1900.0;
const float SPINE_DIP      = 0.016;
const float SPINE_REACH    = 17.0;
const float SPINE_SHADE    = 0.52;
const float TILE_SCALE     = 0.83;
const float SHADOW_REACH   = 0.55;
const float SHADOW_DEPTH   = 0.42;
const float STAIN_SHARE    = 0.07;

const vec3 PAPER_NEW   = vec3(0.945, 0.915, 0.840);
const vec3 PAPER_OLD   = vec3(0.800, 0.665, 0.440);
const vec3 TINT_WARM   = vec3(1.025, 0.990, 0.930);
const vec3 TINT_COOL   = vec3(0.965, 0.995, 1.030);
const vec3 EDGE_BROWN  = vec3(0.740, 0.560, 0.360);
const vec3 SPOT_BROWN  = vec3(0.620, 0.430, 0.240);
const vec3 STACK_COLOR = vec3(0.780, 0.705, 0.560);

float hash(float value) {
    return fract(sin(value * 91.3458 + 4.137) * 47453.5453);
}

vec3 paper(vec2 page, float sheet) {

    float age   = clamp(u_book.x + (hash(sheet) - 0.5) * 0.12, 0.0, 1.0);
    vec2  place = vec2(hash(sheet + 0.31), hash(sheet + 0.67));
    vec2  side  = vec2(hash(sheet + 0.13) < 0.5 ? -1.0 : 1.0, hash(sheet + 0.91) < 0.5 ? -1.0 : 1.0);
    vec2  tile  = page * vec2(PAGE_WIDTH / PAGE_HEIGHT, 1.0) * side * TILE_SCALE + place;

    float grain = texture(u_sprite, tile * 1.6).r - 0.5;
    float cloud = texture(u_sprite, tile * 0.55 + place.yx).g - 0.5;
    float spots = texture(u_sprite, tile * 0.7 + place.yx * 2.0).b;

    vec3 color = mix(PAPER_NEW, PAPER_OLD, age) * mix(TINT_WARM, TINT_COOL, u_book.y);

    color *= 1.0 + grain * 0.16 + cloud * (0.10 + 0.26 * age);

    vec2  rim  = vec2(1.0 - page.x, min(page.y, 1.0 - page.y) * PAGE_HEIGHT / PAGE_WIDTH);
    float edge = min(rim.x, rim.y) + cloud * 0.10;

    color = mix(color, color * EDGE_BROWN, (1.0 - smoothstep(0.0, 0.05 + 0.13 * age, edge)) * (0.12 + 0.55 * age));
    color = mix(color, SPOT_BROWN, smoothstep(0.25, 0.9, spots) * (0.08 + 0.55 * age) * hash(sheet + 0.43));

    if (hash(sheet + 0.77) < STAIN_SHARE) {
        vec2  middle = vec2(0.25 + 0.5 * place.x, 0.2 + 0.6 * place.y);
        float ring   = length((page - middle) * vec2(PAGE_WIDTH / PAGE_HEIGHT, 1.0)) - 0.085 + cloud * 0.012;
        float mark   = exp(-ring * ring * 90000.0) * 0.30 + (1.0 - smoothstep(-0.02, 0.0, ring)) * 0.07;
        color = mix(color, SPOT_BROWN, mark);
    }

    return color;
}

float dip(float across) {
    return SPINE_DIP * exp(-across * SPINE_REACH) + 0.003 * sin(across * 3.14159);
}

float cover(vec2 place, float texel, out float border) {

    vec2  reach  = vec2(ASPECT, 1.0) * 0.5 - COVER_ROUND;
    vec2  beyond = abs(place) - reach;
    float away   = length(max(beyond, 0.0)) + min(max(beyond.x, beyond.y), 0.0) - COVER_ROUND;

    border = -away;

    return 1.0 - smoothstep(-texel, 0.0, away);
}

vec4 leaf(vec2 place) {

    float start = u_turn.x;
    float bend  = u_turn.y;
    float rise  = sin(start) - bend * place.x / PAGE_WIDTH;

    if (abs(rise) > 1.0)
        return vec4(0.0);

    float near   = asin(rise);
    vec2  angles = vec2(near, 3.14159265 - near);
    vec2  along  = (start - angles) / bend;
    vec2  height = (cos(angles) - cos(start)) / bend;
    bvec2 on     = bvec2(along.x >= 0.0 && along.x <= 1.0, along.y >= 0.0 && along.y <= 1.0);

    if (!on.x && !on.y)
        return vec4(0.0);

    bool  second = on.y && (!on.x || height.y > height.x);
    float angle  = second ? angles.y : angles.x;
    float across = second ? along.y : along.x;
    float high   = second ? height.y : height.x;
    float scale  = 1.0 + LIFT * high;
    float reach  = (PAGE_HEIGHT * 0.5 - dip(across)) * scale;

    if (abs(place.y) > reach)
        return vec4(0.0);

    bool  front = cos(angle) >= 0.0;
    vec2  page  = vec2(across, place.y / (PAGE_HEIGHT * scale) + 0.5);
    vec3  color = paper(page, front ? u_sheets.z : u_sheets.w);
    float light = 0.80 + 0.20 * abs(cos(angle)) + (front ? -0.10 : 0.05) * sin(angle);

    color *= light * (1.0 - SPINE_SHADE * exp(-across * SPINE_REACH));

    return vec4(color, 1.0);
}

float shadow(float x) {

    float start = u_turn.x;
    float bend  = u_turn.y;
    float end   = start - bend;
    float tip   = (sin(start) - sin(end)) / bend;
    float high  = (cos(end) - cos(start)) / bend;
    float away  = (x / PAGE_WIDTH - tip) * (tip >= 0.0 ? 1.0 : -1.0);
    float same  = x * tip >= 0.0 ? 1.0 : 0.0;

    return same * SHADOW_DEPTH * (1.0 - smoothstep(0.0, SHADOW_REACH * high + 0.02, max(away, 0.0)))
            * (1.0 - 0.5 * high);
}

void main() {

    vec2  place = (v_uv - 0.5) * vec2(ASPECT, 1.0);
    float texel = fwidth(place.y) * 1.5;
    float border;
    float shown = cover(place, texel, border);
    float grain = texture(u_sprite, v_uv * vec2(ASPECT, 1.0) * 1.9).r - 0.5;
    float cloud = texture(u_sprite, v_uv * vec2(ASPECT, 1.0) * 0.8).g - 0.5;

    vec3 color = u_cover.rgb * (1.0 + grain * 0.55 + cloud * 0.5);

    color *= mix(0.55, 1.0, smoothstep(0.0, 0.010, border));
    color *= 1.0 - 0.45 * exp(-abs(place.x) * 60.0);

    float across = abs(place.x) / PAGE_WIDTH;
    float stack  = mix(STACK_LEAST, STACK_MOST, place.x < 0.0 ? u_book.z : 1.0 - u_book.z) / PAGE_WIDTH;
    float tall   = PAGE_HEIGHT * 0.5 - dip(across);

    color *= 1.0 - 0.45 * (1.0 - smoothstep(0.0, 0.016, max(across - 1.0 - stack, 0.0) * PAGE_WIDTH))
            * step(abs(place.y), tall + 0.012);

    if (across > 1.0 && across <= 1.0 + stack && abs(place.y) < tall - (across - 1.0) * 0.12) {
        float lines = 0.5 + 0.5 * sin(across * PAGE_WIDTH * STACK_LINES + cloud * 9.0);
        color = mix(STACK_COLOR, PAPER_OLD, u_book.x * 0.7) * (0.66 + 0.30 * lines);
    }

    if (across <= 1.0 && abs(place.y) < tall) {
        vec2 page = vec2(across, place.y / PAGE_HEIGHT + 0.5);
        color  = paper(page, place.x < 0.0 ? u_sheets.x : u_sheets.y);
        color *= 1.0 - SPINE_SHADE * exp(-across * SPINE_REACH) - 0.05 * (place.x < 0.0 ? across : 1.0 - across);
        color *= 1.0 - 0.18 * (1.0 - smoothstep(0.0, 0.004, tall - abs(place.y)));

        if (u_turn.z > 0.5)
            color *= 1.0 - shadow(place.x);
    }

    if (u_turn.z > 0.5) {
        vec4 bent = leaf(place);
        color = mix(color, bent.rgb, bent.a);
        shown = max(shown, bent.a);
    }

    float alpha = shown * u_color.a;

    if (alpha <= 0.0)
        discard;

    out_color = vec4(color * u_color.rgb * alpha, alpha);
}
