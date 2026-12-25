#version 330 core

/*
 * How hot or cold the player is, laid over the whole view after the scene: ice creeping in from every edge with
 * cartoon snowflakes caught among it, or flames climbing the lower edge while beads of sweat gather at the top and
 * run down. Every picture is a sprite in the star's style; this only slides, sways and layers them, premultiplied.
 */

in  vec2 v_screenPos;
out vec4 fragColor;

uniform vec4 u_thermal;
uniform sampler2D u_frostTexture;
uniform sampler2D u_flameTexture;
uniform sampler2D u_snowflakeTexture;
uniform sampler2D u_sweatTexture;

const float TAU = 6.2831853;

const vec3  GLAZE_COLOR        = vec3(0.80, 0.93, 1.00);
const float GLAZE_INNER        = 0.45;
const float GLAZE_OUTER        = 1.35;
const float GLAZE_STRENGTH     = 0.40;

const float FROST_WIDTH        = 1.55;
const float FROST_HEIGHT       = 0.3875;
const float FROST_EDGE_OFFSET  = 0.23;
const float FROST_CORNER_REACH = 0.60;
const float FROST_CORNER_SHARE = 0.45;
const float FROST_SOFTNESS     = 0.34;
const float FROST_OPACITY      = 0.92;
const float FROST_MIDDLE_TONE  = 0.60;
const vec3  FROST_DEEP_COLOR   = vec3(0.40, 0.60, 0.80);
const vec3  FROST_MIDDLE_COLOR = vec3(0.77, 0.89, 0.97);
const vec3  FROST_BRIGHT_COLOR = vec3(1.00, 1.00, 1.00);

const int   FLAKE_COUNT        = 14;
const float FLAKE_RADIUS_MIN   = 0.030;
const float FLAKE_RADIUS_MAX   = 0.062;
const float FLAKE_INSET_MIN    = 0.05;
const float FLAKE_INSET_MAX    = 0.17;
const float FLAKE_POP          = 0.16;
const float FLAKE_SPIN         = 0.25;

const vec3  HAZE_COLOR         = vec3(1.00, 0.42, 0.10);
const float HAZE_INNER         = 0.40;
const float HAZE_OUTER         = 1.45;
const float HAZE_STRENGTH      = 0.34;

const float FLAME_HEIGHT       = 0.30;
const float FLAME_MIDDLE_SHARE = 0.45;
const float FLAME_CELL         = 0.105;
const int   FLAME_LAYERS       = 3;
const float FLAME_LAYER_SCALE  = 0.72;
const float FLAME_WIDTH        = 0.62;
const float FLAME_LEAST_HEIGHT = 0.35;
const float FLAME_BEAT_RATE    = 1.3;
const float FLAME_NOISE_ACROSS = 1.7;
const float FLAME_NOISE_ALONG  = 0.85;
const float FLAME_RISE_RATE    = 0.55;
const float FLAME_BEND         = 1.55;
const float FLAME_EROSION      = 1.05;
const float FLAME_OPACITY      = 0.58;
const vec3  FLAME_OUTER_COLOR  = vec3(0.92, 0.30, 0.05);
const vec3  FLAME_MIDDLE_COLOR = vec3(1.00, 0.56, 0.12);
const vec3  FLAME_INNER_COLOR  = vec3(1.00, 0.88, 0.48);

const float SWEAT_CELL         = 0.115;
const float SWEAT_SIZE_MIN     = 0.030;
const float SWEAT_SIZE_MAX     = 0.052;
const float SWEAT_SECONDS_MIN  = 4.0;
const float SWEAT_SECONDS_MAX  = 8.0;
const float SWEAT_SWELL        = 0.45;
const float SWEAT_RUN          = 0.42;
const float SWEAT_FADE         = 0.88;
const float SWEAT_TRAIL_WIDTH  = 0.16;
const float SWEAT_TRAIL_ALPHA  = 0.30;
const vec3  SWEAT_TRAIL_COLOR  = vec3(0.78, 0.92, 1.00);
const int   SWEAT_LAYERS       = 2;

float hash11(float p) {
    p = fract(p * 0.1031);
    p *= p + 33.33;
    p *= p + p;
    return fract(p);
}

vec4 over(vec4 top, vec4 under) {
    return top + under * (1.0 - top.a);
}

vec4 premultiply(vec4 color) {
    return vec4(color.rgb * color.a, color.a);
}

vec4 sampleSprite(sampler2D sprite, vec2 uv, float radius) {
    float texels = float(textureSize(sprite, 0).x) * fwidth(v_screenPos.y) * 0.5 / (2.0 * radius);
    return textureLod(sprite, uv, log2(max(texels, 1.0)));
}

float resolveCorner(float along, float span) {
    float toCorner = min(along, span - along);
    return 1.0 - FROST_CORNER_SHARE * smoothstep(0.0, FROST_CORNER_REACH, toCorner);
}

vec4 layFrostEdge(vec4 layer, float along, float span, float depth, float cold, float seed) {
    float reach = depth / FROST_HEIGHT;

    if (reach >= 1.0)
        return layer;

    vec4  frost = texture(u_frostTexture, vec2(along / FROST_WIDTH + seed, reach));
    float grown = cold * resolveCorner(along, span) * (1.0 + FROST_SOFTNESS);
    float alpha = frost.a * smoothstep(frost.g, frost.g + FROST_SOFTNESS, grown) * FROST_OPACITY;
    vec3  color = frost.r < FROST_MIDDLE_TONE
        ? mix(FROST_DEEP_COLOR, FROST_MIDDLE_COLOR, frost.r / FROST_MIDDLE_TONE)
        : mix(FROST_MIDDLE_COLOR, FROST_BRIGHT_COLOR, (frost.r - FROST_MIDDLE_TONE) / (1.0 - FROST_MIDDLE_TONE));

    return over(vec4(color * alpha, alpha), layer);
}

vec4 layFlakes(vec4 layer, vec2 place, float aspect, float cold, float time) {
    for (int i = 0; i < FLAKE_COUNT; i++) {
        float seed  = float(i) + 1.0;
        float pop   = clamp((cold - 0.18 - 0.62 * hash11(seed * 3.1)) / FLAKE_POP, 0.0, 1.0);

        if (pop <= 0.0)
            continue;

        float side   = float(i % 2);
        float turn   = hash11(seed * 7.7);
        float inset  = mix(FLAKE_INSET_MIN, FLAKE_INSET_MAX, hash11(seed * 5.3));
        vec2  center = (i % 4) < 2
            ? vec2(side > 0.5 ? aspect - inset : inset, (float(i / 4) + turn) / 4.0)
            : vec2((float(i / 4) + turn) / 4.0 * aspect, side > 0.5 ? 1.0 - inset : inset);
        float radius = mix(FLAKE_RADIUS_MIN, FLAKE_RADIUS_MAX, hash11(seed * 9.1))
            * pop * (1.0 + 0.6 * pop * (1.0 - pop));
        vec2  local  = (place - center) / radius;

        if (max(abs(local.x), abs(local.y)) > 1.5)
            continue;

        float angle = TAU * turn + time * FLAKE_SPIN * (side > 0.5 ? 1.0 : -1.0);
        vec2  spin  = vec2(cos(angle), sin(angle));
        vec2  uv    = vec2(local.x * spin.x - local.y * spin.y, local.x * spin.y + local.y * spin.x) * 0.5 + 0.5;

        if (clamp(uv, 0.0, 1.0) == uv)
            layer = over(premultiply(sampleSprite(u_snowflakeTexture, uv, radius)), layer);
    }

    return layer;
}

float resolveTongue(vec2 place, float cell, float reach, float layer, float time) {
    float column = place.x / cell;
    float best   = 0.0;

    for (int i = -1; i <= 1; i++) {
        float index  = floor(column) + float(i);
        float seed   = hash11(index * 1.73 + layer * 37.0 + 5.0);
        float beat   = 0.5 + 0.5 * sin(time * FLAME_BEAT_RATE * (0.6 + seed) + seed * TAU);
        float tall   = reach * mix(FLAME_LEAST_HEIGHT, 1.0, seed * 0.6 + beat * 0.4);
        float height = place.y / max(tall, 0.001);

        if (height >= 1.0)
            continue;

        vec2  field  = vec2(place.x * FLAME_NOISE_ACROSS + layer * 0.37,
            place.y * FLAME_NOISE_ALONG - time * FLAME_RISE_RATE);
        vec2  noise  = texture(u_flameTexture, field).rg - 0.5;
        float middle = index + 0.5 + (seed - 0.5) * 0.7 + noise.r * FLAME_BEND * height * (0.4 + height);
        float width  = FLAME_WIDTH * (0.75 + 0.5 * seed) * pow(1.0 - height, 0.85) * (0.75 + 1.1 * height);
        float body   = 1.0 - abs(column - middle) / max(width, 0.001);

        best = max(best, body * (1.0 - 0.45 * height) - max(noise.g + 0.1, 0.0) * FLAME_EROSION * height);
    }

    return best;
}

vec4 layFlames(vec4 layer, vec2 place, float aspect, float heat, float time) {
    float toMiddle = 1.0 - abs(place.x / aspect * 2.0 - 1.0);
    float reach    = FLAME_HEIGHT * heat * mix(1.0, FLAME_MIDDLE_SHARE, smoothstep(0.0, 0.8, toMiddle));

    if (place.y >= reach)
        return layer;

    float size = 1.0;

    for (int i = 0; i < FLAME_LAYERS; i++) {
        float fire  = resolveTongue(place, FLAME_CELL * size, reach * size, float(i), time + float(i) * 3.7);
        float inner = smoothstep(0.24, 0.50, fire);
        float core  = smoothstep(0.52, 0.82, fire);
        float alpha = smoothstep(0.02, 0.16, fire) * mix(0.50, 1.0, inner) * FLAME_OPACITY;
        vec3  color = mix(mix(FLAME_OUTER_COLOR, FLAME_MIDDLE_COLOR, inner), FLAME_INNER_COLOR, core);

        layer = over(vec4(color * alpha, alpha), layer);
        size *= FLAME_LAYER_SCALE;
    }

    return layer;
}

vec4 laySweat(vec4 layer, vec2 place, float sweat, float time) {
    for (int i = 0; i < SWEAT_LAYERS; i++) {
        float shift  = float(i) * 0.5;
        float cell   = floor(place.x / SWEAT_CELL + shift);
        float seed   = cell * 1.37 + float(i) * 71.0;

        if (hash11(seed * 2.9 + 3.0) > sweat)
            continue;

        float period = mix(SWEAT_SECONDS_MIN, SWEAT_SECONDS_MAX, hash11(seed * 4.7 + 1.0));
        float cycle  = time / period + hash11(seed * 6.1);
        float phase  = fract(cycle);
        float fresh  = hash11(seed + floor(cycle) * 13.0);
        float size   = mix(SWEAT_SIZE_MIN, SWEAT_SIZE_MAX, fresh) * smoothstep(0.0, SWEAT_SWELL, phase);
        float run    = clamp((phase - SWEAT_SWELL) / (1.0 - SWEAT_SWELL), 0.0, 1.0);
        float start  = 1.0 - mix(0.03, 0.10, hash11(seed * 8.3));
        float fall   = run * run * SWEAT_RUN * (0.5 + 0.5 * fresh);
        float x      = (cell - shift + mix(0.35, 0.65, fresh)) * SWEAT_CELL;
        float alpha  = 1.0 - smoothstep(SWEAT_FADE, 1.0, phase);
        vec2  offset = place - vec2(x, start - fall);

        if (size <= 0.0)
            continue;

        if (offset.y > 0.0 && offset.y < fall) {
            float width = size * SWEAT_TRAIL_WIDTH * (1.0 - offset.y / fall * 0.6);
            float trail = (1.0 - smoothstep(width * 0.7, width, abs(offset.x))) * (1.0 - offset.y / fall);

            layer = over(vec4(SWEAT_TRAIL_COLOR, 1.0) * trail * SWEAT_TRAIL_ALPHA * alpha, layer);
        }

        vec2 uv = vec2(offset.x, offset.y) / size * 0.5 + 0.5;

        if (clamp(uv, 0.0, 1.0) == uv)
            layer = over(premultiply(sampleSprite(u_sweatTexture, uv, size)) * alpha, layer);
    }

    return layer;
}

void main() {
    float cold   = clamp(u_thermal.x, 0.0, 1.0);
    float heat   = clamp(u_thermal.y, 0.0, 1.0);
    float sweat  = clamp(u_thermal.z, 0.0, 1.0);
    float time   = u_thermal.w;
    float aspect = fwidth(v_screenPos.y) / fwidth(v_screenPos.x);
    vec2  place  = (v_screenPos * 0.5 + 0.5) * vec2(aspect, 1.0);
    float radius = length(v_screenPos);
    vec4  layer  = vec4(0.0);

    if (heat > 0.0) {
        float haze = smoothstep(HAZE_INNER, HAZE_OUTER, radius) * heat * HAZE_STRENGTH;

        layer = over(vec4(HAZE_COLOR * haze, haze), layer);
        layer = layFlames(layer, place, aspect, heat, time);
    }

    if (sweat > 0.0)
        layer = laySweat(layer, place, sweat, time);

    if (cold > 0.0) {
        float glaze = smoothstep(GLAZE_INNER, GLAZE_OUTER, radius) * cold * GLAZE_STRENGTH;

        layer = over(vec4(GLAZE_COLOR * glaze, glaze), layer);
        layer = layFrostEdge(layer, place.y, 1.0, place.x, cold, 0.0);
        layer = layFrostEdge(layer, place.y, 1.0, aspect - place.x, cold, FROST_EDGE_OFFSET);
        layer = layFrostEdge(layer, place.x, aspect, 1.0 - place.y, cold, FROST_EDGE_OFFSET * 2.0);
        layer = layFrostEdge(layer, place.x, aspect, place.y, cold, FROST_EDGE_OFFSET * 3.0);
        layer = layFlakes(layer, place, aspect, cold, time);
    }

    fragColor = layer;
}
