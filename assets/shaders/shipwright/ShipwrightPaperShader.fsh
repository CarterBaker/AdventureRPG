#version 330 core

/*
 * The drafting table's surface, in the game and the editor alike: in its first mode the wooden table, planks of the
 * table's width shaded each its own way with a wavy grain, rings and dark seams between them; otherwise the paper
 * laid on it, ruled in cells with a stronger line every block, the mirror line down the middle while drawing is
 * mirrored, the ink of the drawing over it and the cursor's cells tinted, with its own cursor mirrored across the
 * keel; the last modes show finished ink without the ruling, with or without the cursor.
 */

#include "includes/NoiseUtility.glsl"

in vec2 vQuadUV;

uniform float     u_mode;
uniform sampler2D u_inkTexture;
uniform vec4      u_inkRect;
uniform vec4      u_contentRect;
uniform vec2      u_cells;
uniform vec4      u_cursor;
uniform vec2      u_mirror;
uniform vec4      u_woodLight;
uniform vec4      u_woodDark;
uniform float     u_woodPlank;
uniform vec4      u_paperColor;
uniform vec4      u_ruleColor;
uniform vec4      u_blockColor;
uniform vec4      u_centerColor;
uniform vec4      u_cursorColor;

out vec4 FragColor;

const float WOOD_SHADE_SPREAD   = 0.35;
const float WOOD_GRAIN_SCALE    = 0.012;
const float WOOD_GRAIN_SALT     = 7.0;
const float WOOD_GRAIN_OFFSET   = 40.0;
const float WOOD_WAVE_SCALE     = 0.05;
const float WOOD_WAVE_DEPTH     = 2.5;
const float WOOD_RING_START     = 0.2;
const float WOOD_RING_REPEAT    = 2.0;
const float WOOD_RING_SHARE     = 0.2;
const float WOOD_SEAM_WIDTH     = 0.04;
const float WOOD_SEAM_SHADE     = 0.55;
const float WOOD_BASE_SHARE     = 0.45;
const float PAPER_BLOCK_CELLS   = 2.0;
const float PAPER_LINE_EPSILON  = 1e-5;

vec3 wood(vec2 pixel) {
    float plank  = floor(pixel.y / u_woodPlank);
    float within = fract(pixel.y / u_woodPlank);
    float shade  = hash31(vec3(plank)) * WOOD_SHADE_SPREAD;
    float offset = hash31(vec3(plank + WOOD_GRAIN_SALT)) * WOOD_GRAIN_OFFSET;
    float grain  = sin(pixel.x * WOOD_GRAIN_SCALE + offset + sin(pixel.y * WOOD_WAVE_SCALE + plank) * WOOD_WAVE_DEPTH);
    float rings  = smoothstep(WOOD_RING_START, 1.0, fract(grain * WOOD_RING_REPEAT + within));
    float seam   = smoothstep(0.0, WOOD_SEAM_WIDTH, within) * smoothstep(1.0, 1.0 - WOOD_SEAM_WIDTH, within);
    float light  = clamp(WOOD_BASE_SHARE + shade + rings * WOOD_RING_SHARE, 0.0, 1.0);
    vec3  color  = mix(u_woodDark.rgb, u_woodLight.rgb, light);

    return color * mix(WOOD_SEAM_SHADE, 1.0, seam);
}

float rule(vec2 cell, float spacing) {
    vec2 scaled   = cell / spacing;
    vec2 distance = abs(fract(scaled - 0.5) - 0.5) / max(fwidth(scaled), vec2(PAPER_LINE_EPSILON));

    return 1.0 - min(min(distance.x, distance.y), 1.0);
}

bool inRect(vec2 point, vec4 rect) {
    return point.x >= rect.x && point.y >= rect.y && point.x < rect.z && point.y < rect.w;
}

void main() {

    if (u_mode < 0.5) {
        FragColor = vec4(wood(gl_FragCoord.xy), 1.0);
        return;
    }

    vec3 color = u_paperColor.rgb;
    vec2 local = (vQuadUV - u_contentRect.xy) / max(u_contentRect.zw - u_contentRect.xy, vec2(PAPER_LINE_EPSILON));

    if (local.x >= 0.0 && local.y >= 0.0 && local.x < 1.0 && local.y < 1.0) {
        vec4 ink = texture(u_inkTexture, mix(u_inkRect.xy, u_inkRect.zw, local));

        if (u_mode < 1.5) {
            vec2 cell = local * u_cells;

            color = mix(color, u_ruleColor.rgb, rule(cell, 1.0) * u_ruleColor.a);
            color = mix(color, u_blockColor.rgb, rule(cell, PAPER_BLOCK_CELLS) * u_blockColor.a);

            if (u_mirror.x > 0.5) {
                float center = 1.0 - min(abs(cell.y - u_mirror.y) / max(fwidth(cell.y), PAPER_LINE_EPSILON), 1.0);
                color = mix(color, u_centerColor.rgb, center * u_centerColor.a);
            }

            color = mix(color, ink.rgb, ink.a);

            vec4 mirrored = vec4(u_cursor.x, u_cells.y - u_cursor.w, u_cursor.z, u_cells.y - u_cursor.y);
            bool cursor   = inRect(cell, u_cursor) || (u_mirror.x > 0.5 && u_cursor.x >= 0.0 && inRect(cell, mirrored));

            if (cursor)
                color = mix(color, u_cursorColor.rgb, u_cursorColor.a);
        } else {
            color = mix(color, ink.rgb, ink.a);

            if (u_mode > 2.5 && inRect(local * u_cells, u_cursor))
                color = mix(color, u_cursorColor.rgb, u_cursorColor.a);
        }
    }

    FragColor = vec4(color, 1.0);
}
