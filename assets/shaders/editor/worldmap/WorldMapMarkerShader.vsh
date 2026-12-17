#version 330 core

/*
 * The World Map's player arrow placed on screen: a unit quad turned to the player's heading, scaled to the marker's
 * size and set at the player's place, carrying each corner's place in the arrow's own square for the shape.
 */

layout(location = 0) in vec3  aPos;
layout(location = 1) in float aNorIndex;
layout(location = 2) in vec2  aUV;

uniform vec2 u_markerCenter;
uniform vec2 u_markerDirection;
uniform vec2 u_markerScale;

out vec2 vLocal;

void main() {
    vec2 forward = normalize(u_markerDirection);
    vec2 right   = vec2(forward.y, -forward.x);

    vLocal = aPos.xy * 2.0 - 1.0;

    vec2 offset = right * vLocal.x + forward * vLocal.y;

    gl_Position = vec4(u_markerCenter + offset * u_markerScale, 0.0, 1.0);
}
