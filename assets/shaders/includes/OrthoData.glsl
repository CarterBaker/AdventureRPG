/*
 * The orthographic UBO, filled by CameraBufferSystem: the screen-space projection and the screen's size in pixels,
 * for menus and sprites.
 */

layout(std140) uniform OrthoData {
    mat4 u_orthoProjection;
    vec2 u_screenSize;
};
