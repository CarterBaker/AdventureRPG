#version 330 core

/*
 * Copies a texture into another target, optionally resolving it by averaging the texels about each one, and
 * optionally undoing premultiplied alpha so a premultiplied source reads as a plain picture.
 */

in vec2 v_uv;
out vec4 o_color;

uniform sampler2D u_source;
uniform bool u_premultiplied;
uniform bool u_resolve;

const int BLIT_RESOLVE_RADIUS = 1;

vec4 resolveSource(vec2 uv) {
    vec2 texelSize = 1.0 / vec2(textureSize(u_source, 0));
    vec4 color     = vec4(0.0);

    for (int y = -BLIT_RESOLVE_RADIUS; y <= BLIT_RESOLVE_RADIUS; y++) {
        for (int x = -BLIT_RESOLVE_RADIUS; x <= BLIT_RESOLVE_RADIUS; x++)
            color += texture(u_source, uv + vec2(x, y) * texelSize);
    }

    return color / float((BLIT_RESOLVE_RADIUS * 2 + 1) * (BLIT_RESOLVE_RADIUS * 2 + 1));
}

void main() {
    vec4 color = u_resolve ? resolveSource(v_uv) : texture(u_source, v_uv);

    if (u_premultiplied) {
        if (color.a <= 0.0)
            discard;

        color.rgb /= color.a;
    }

    o_color = color;
}
