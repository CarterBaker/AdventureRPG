#version 330 core

/*
 * A glyph of text drawn in the text's color by the coverage the font atlas holds, premultiplied, so text blends
 * cleanly over the menus.
 */

in vec2 v_uv;

uniform sampler2DArray u_fontAtlas;
uniform vec4 u_color;

out vec4 out_color;

void main() {
    float alpha = texture(u_fontAtlas, vec3(v_uv, 0.0)).a;

    if (alpha <= 0.0)
        discard;

    float coverage = u_color.a * alpha;
    out_color = vec4(u_color.rgb * coverage, coverage);
}
