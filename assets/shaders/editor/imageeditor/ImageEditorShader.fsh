#version 330 core

/*
 * The Image Editor's canvas: the image being painted, its layers already flattened, laid over the canvas backdrop's
 * checkerboard by its own alpha within the image's square, the square bordered so its edge reads at any zoom.
 */

#include "editor/includes/CanvasBackdrop.glsl"

in vec2 vUV;

uniform sampler2D u_imageTexture;
uniform int       u_hasImage;
uniform vec2      u_imageExtent;

out vec4 FragColor;

void main() {
    vec2 pixel = fwidth(vUV);
    vec2 local = vUV / u_imageExtent;
    vec3 color = u_backgroundColor.rgb;

    if (isOnCanvas(local)) {
        color = resolveCanvasChecker(vUV);

        if (u_hasImage != 0) {
            vec4 texel = texture(u_imageTexture, vec2(local.x, 1.0 - local.y));
            color = mix(color, texel.rgb, texel.a);
        }
    }

    FragColor = vec4(applyCanvasBorder(color, local, pixel * u_borderWidth / u_imageExtent), 1.0);
}
