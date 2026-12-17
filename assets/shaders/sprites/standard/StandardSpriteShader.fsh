#version 330 core

/*
 * A sprite in the menus, tinted by its color and written premultiplied: drawn whole when it has no borders, or
 * nine-sliced, its borders kept at their size in pixels and its middle stretched or tiled across the rectangle it
 * fills.
 */

#include "includes/SliceData.glsl"

in vec2 v_uv;
out vec4 out_color;

uniform sampler2D u_sprite;
uniform mat4 u_transform;
uniform vec4 u_color;

float sliceAxis(float pixel, float rectSize, float borderLow, float borderHigh, float texSize) {
    if (pixel < borderLow)
        return pixel;

    if (pixel >= rectSize - borderHigh)
        return texSize - borderHigh + (pixel - (rectSize - borderHigh));

    float centerTex = texSize - borderLow - borderHigh;

    if (u_stretch > 0.5) {
        float centerRect = max(rectSize - borderLow - borderHigh, 1.0);
        return borderLow + (pixel - borderLow) / centerRect * centerTex;
    }

    return borderLow + mod(pixel - borderLow, centerTex);
}

void main() {

    if (all(equal(u_border, vec4(0.0)))) {
        vec4 color = texture(u_sprite, v_uv) * u_color;

        if (color.a <= 0.0)
            discard;

        out_color = vec4(color.rgb * color.a, color.a);
        return;
    }

    float rectW = length(u_transform[0].xy);
    float rectH = length(u_transform[1].xy);
    vec2  pixel = v_uv * vec2(rectW, rectH);
    float u     = sliceAxis(pixel.x, rectW, u_border.x, u_border.z, u_texSize.x) / u_texSize.x;
    float v     = sliceAxis(pixel.y, rectH, u_border.y, u_border.w, u_texSize.y) / u_texSize.y;
    vec4  color = texture(u_sprite, vec2(u, v)) * u_color;

    if (color.a <= 0.0)
        discard;

    out_color = vec4(color.rgb * color.a, color.a);
}
