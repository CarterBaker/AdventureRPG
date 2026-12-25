/*
 * Shared by everything painted onto the sky. A body is a flat picture that faces the viewer and stays upright to
 * the camera, like a sticker on the dome, while its centre follows the body's true direction. Pictures are read
 * with a small rotated-grid supersample so their outlines stay clean however small they are drawn, and anything
 * below the horizon is clipped by a soft line rather than a hard one, the horizon dipping as the camera climbs.
 * Near the horizon the air flattens a disc by refraction, squashing its picture along the vertical. Daylight pales
 * a body only as far as there is air to light, and clouds hide it only from below them.
 */

#include "includes/CameraData.glsl"
#include "includes/SkyColorData.glsl"
#include "includes/RotatedGrid.glsl"

const float SKY_BODY_HORIZON_SOFTNESS = 0.004;
const float SKY_BODY_OFF_PLANE        = 1.0e4;
const float SKY_BODY_BASIS_EPSILON    = 1.0e-4;

bool resolveSkyBodyBasis(vec3 bodyDir, out vec3 right, out vec3 up) {
    vec3  cameraRight = u_inverseView[0].xyz;
    vec3  side        = cameraRight - bodyDir * dot(cameraRight, bodyDir);
    float sideLength  = length(side);

    right = vec3(1.0, 0.0, 0.0);
    up    = vec3(0.0, 1.0, 0.0);

    if (sideLength < SKY_BODY_BASIS_EPSILON)
        return false;

    right = side / sideLength;
    up    = cross(right, bodyDir);

    return true;
}

vec2 resolveSkyBodyPlane(vec3 dir, vec3 bodyDir) {
    float facing = dot(dir, bodyDir);
    vec3  right;
    vec3  up;

    if (facing <= 0.0 || !resolveSkyBodyBasis(bodyDir, right, up))
        return vec2(SKY_BODY_OFF_PLANE);

    vec3 onPlane = dir / facing;

    return vec2(dot(onPlane, right), dot(onPlane, up));
}

vec2 rotateSkyBodyPlane(vec2 point, float angle) {
    float s = sin(angle);
    float c = cos(angle);
    return vec2(c * point.x - s * point.y, s * point.x + c * point.y);
}

vec2 squashSkyBodyPlane(vec2 point, vec3 bodyDir, float squash) {
    vec3 right;
    vec3 up;

    if (squash >= 1.0 || !resolveSkyBodyBasis(bodyDir, right, up))
        return point;

    vec2  vertical = vec2(right.y, up.y);
    float span     = length(vertical);

    if (span < SKY_BODY_BASIS_EPSILON)
        return point;

    vertical /= span;

    return point + vertical * dot(point, vertical) * (1.0 / squash - 1.0);
}

vec4 sampleSkyBodyPicture(sampler2D picture, vec2 uv, float pixelSpan) {
    if (any(lessThan(uv, vec2(-pixelSpan))) || any(greaterThan(uv, vec2(1.0 + pixelSpan))))
        return vec4(0.0);

    return sampleRotatedGrid(picture, uv, vec2(pixelSpan));
}

vec3 layerSkyBodyPicture(vec3 color, vec4 picture, vec3 tint, float visibility) {
    return mix(color, picture.rgb * tint, clamp(picture.a * visibility, 0.0, 1.0));
}

float resolveSkyDaylight() {
    return clamp(u_skyBlend.z, 0.0, 1.0) * clamp(u_skyAtmosphere.w, 0.0, 1.0);
}

float resolveSkyOvercast() {
    return u_skyBlend.w * (1.0 - u_skySpace.x);
}

float resolveSkyBodyHorizon(vec3 dir) {
    return smoothstep(-SKY_BODY_HORIZON_SOFTNESS, SKY_BODY_HORIZON_SOFTNESS, dir.y + u_skyAtmosphere.x);
}
