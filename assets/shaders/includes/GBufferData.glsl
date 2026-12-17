/*
 * The world target's G-buffer as the passes after it read it: albedo, normal, material, surface and depth, and the
 * ambient occlusion the SSAO pass writes.
 */

uniform sampler2D u_gAlbedo;
uniform sampler2D u_gNormal;
uniform sampler2D u_gMaterial;
uniform sampler2D u_gSurface;
uniform sampler2D u_gDepth;
uniform sampler2D u_ssaoTex;
