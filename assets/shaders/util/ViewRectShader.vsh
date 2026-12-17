#version 330 core

/*
 * A quad laid over a rectangle of the view in clip space, carrying its place within the rectangle on, for passes
 * that draw into one part of a window: the world views, the map tiles, the editor canvases.
 */

layout(location = 0) in vec3  aPos;
layout(location = 1) in float aNorIndex;
layout(location = 2) in vec2  aUV;

uniform vec4 u_viewRect;

out vec2 vQuadUV;

void main() {
    vQuadUV     = aPos.xy;
    gl_Position = vec4(mix(u_viewRect.xy, u_viewRect.zw, aPos.xy), 0.0, 1.0);
}
