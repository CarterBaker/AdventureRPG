#version 330 core

/*
 * The UV Editor's canvas: a quad over the whole view, carrying to each pixel the place in UV space it shows by the
 * view's pan and zoom, so the canvas behind the islands slides and scales with them.
 */

layout(location = 0) in vec3  aPos;
layout(location = 1) in float aNorIndex;
layout(location = 2) in vec2  aUV;

uniform vec4 u_uvToClip;

out vec2 vUV;

void main() {
    vec2 clip   = aPos.xy * 2.0 - 1.0;
    vUV         = (clip - u_uvToClip.zw) / u_uvToClip.xy;
    gl_Position = vec4(clip, 0.0, 1.0);
}
