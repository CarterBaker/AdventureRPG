#version 330 core

/*
 * The World Editor's Heights layer over its flat image: the height image read for the view's square and shown as
 * grey over the biomes, as bright as the ground stands high, at the overlay's share.
 */

in vec2 vQuadUV;

uniform sampler2D u_tileTexture;
uniform vec4      u_uvRect;
uniform float     u_overlayAlpha;

out vec4 FragColor;

void main() {
    vec2  quad  = vec2(vQuadUV.x, 1.0 - vQuadUV.y);
    vec2  uv    = mix(u_uvRect.xy, u_uvRect.zw, quad);
    float level = texture(u_tileTexture, uv).r;

    FragColor = vec4(vec3(level), u_overlayAlpha);
}
