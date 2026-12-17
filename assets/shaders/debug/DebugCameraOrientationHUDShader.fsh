#version 330 core

/*
 * The debug pass that reads out the camera's orientation over the view: a crosshair turned by the camera's roll, four
 * corner rings that turn from green to red as the roll grows, the world's X and Y axes in the top left, the camera's
 * own axes projected in the top right, the pitch in the bottom left with the up marker above it, a compass with its
 * cardinal, ordinal and minor ticks and its north arrow in the bottom right, and a heading bar along the top and a
 * pitch bar down the left, each marking where the camera points now.
 */

#include "includes/CameraData.glsl"
#include "includes/Angles.glsl"

in vec3 v_dir;
in vec2 v_screenPos;

out vec4 fragColor;

const float HUD_CORNER_OFFSET        = 0.85;
const float HUD_CROSSHAIR_LENGTH     = 0.1;
const float HUD_CROSSHAIR_THICKNESS  = 0.003;
const float HUD_RING_RADIUS          = 0.08;
const float HUD_RING_THICKNESS       = 0.01;
const float HUD_ROLL_LEVEL           = 0.05;
const float HUD_ROLL_GAIN            = 2.0;
const float HUD_AXIS_LENGTH          = 0.06;
const float HUD_AXIS_THICKNESS       = 0.005;
const float HUD_AXIS_MIN_SHARE       = 0.15;
const float HUD_ORIGIN_INNER         = 0.006;
const float HUD_ORIGIN_OUTER         = 0.01;
const float HUD_UP_OFFSET            = 0.02;
const float HUD_UP_HEIGHT            = 0.025;
const float HUD_UP_HALF_WIDTH        = 0.015;
const float HUD_TICK_THICKNESS       = 0.002;
const float HUD_TICK_INSET           = 0.005;
const float HUD_TICK_CARDINAL_REACH  = 0.035;
const float HUD_TICK_ORDINAL_REACH   = 0.025;
const float HUD_TICK_MINOR_REACH     = 0.015;
const float HUD_TICK_MINOR_THINNING  = 0.8;
const int   HUD_TICK_MINOR_COUNT     = 24;
const int   HUD_TICK_MINOR_PER_OCTANT = 3;
const float HUD_ARROW_LENGTH         = 0.035;
const float HUD_ARROW_WIDTH          = 0.015;
const float HUD_ARROW_SHAFT_SHARE    = 0.6;
const float HUD_ARROW_SHAFT_WIDTH    = 0.3;
const float HUD_BAR_LENGTH           = 0.5;
const float HUD_BAR_THICKNESS        = 0.03;
const float HUD_BAR_ALPHA            = 0.8;
const float HUD_BAR_BASE             = 0.3;
const float HUD_BAR_TINT             = 0.7;
const float HUD_BAR_MARK_WIDTH       = 0.02;
const vec3  HUD_RED                  = vec3(1.0, 0.0, 0.0);
const vec3  HUD_GREEN                = vec3(0.0, 1.0, 0.0);
const vec3  HUD_BLUE                 = vec3(0.0, 0.0, 1.0);
const vec3  HUD_YELLOW               = vec3(1.0, 1.0, 0.0);
const vec3  HUD_UP_COLOR             = vec3(0.0, 1.0, 0.5);
const vec3  HUD_NORTH_COLOR          = vec3(1.0, 0.2, 0.2);
const vec3  HUD_TICK_CARDINAL_COLOR  = vec3(0.8);
const vec3  HUD_TICK_ORDINAL_COLOR   = vec3(0.6);
const vec3  HUD_TICK_MINOR_COLOR     = vec3(0.4);

vec4 hud = vec4(0.0);

void paint(bool shown, vec3 color) {

    if (shown)
        hud = vec4(color, 1.0);
}

bool isOnRay(vec2 point, vec2 axis, float thickness) {
    float span = length(axis);

    if (span <= 0.0)
        return false;

    return abs(point.y * axis.x - point.x * axis.y) / span < thickness && dot(point, axis) > 0.0;
}

bool isOnTick(vec2 point, float angle, float reach, float thickness) {
    vec2  direction = vec2(sin(angle), cos(angle));
    float inner     = HUD_RING_RADIUS + HUD_TICK_INSET;
    float along     = clamp(dot(point, direction) - inner, 0.0, reach + HUD_RING_RADIUS - inner);

    return length(point - direction * (inner + along)) < thickness;
}

float resolveRoll(vec3 view) {
    vec3 cameraUp   = normalize(vec3(u_view[0][1], u_view[1][1], u_view[2][1]));
    vec3 right      = normalize(cross(vec3(0.0, 1.0, 0.0), view));
    vec3 level      = normalize(cross(view, right));
    vec3 cameraFlat = normalize(cameraUp - dot(cameraUp, view) * view);
    vec3 levelFlat  = normalize(level - dot(level, view) * view);

    return atan(dot(cross(levelFlat, cameraFlat), view), dot(levelFlat, cameraFlat));
}

void main() {
    vec3  view   = normalize(v_dir);
    float aspect = u_viewport.x / u_viewport.y;
    vec2  uv     = vec2(v_screenPos.x * aspect, v_screenPos.y);
    vec2  corner = vec2(HUD_CORNER_OFFSET * aspect, HUD_CORNER_OFFSET);
    float roll   = resolveRoll(view);
    float pitch  = asin(clamp(view.y, -1.0, 1.0));
    vec3  right  = normalize(vec3(u_view[0][0], u_view[1][0], u_view[2][0]));
    vec3  up     = normalize(vec3(u_view[0][1], u_view[1][1], u_view[2][1]));
    vec3  ahead  = -normalize(vec3(u_view[0][2], u_view[1][2], u_view[2][2]));
    vec3  ground = normalize(vec3(ahead.x, 0.0, ahead.z));
    float heading = atan(ground.x, ground.z);

    vec2  turned     = vec2(uv.x * cos(-roll) - uv.y * sin(-roll), uv.x * sin(-roll) + uv.y * cos(-roll));
    bool  horizontal = abs(turned.y) <= HUD_CROSSHAIR_THICKNESS && abs(turned.x) <= HUD_CROSSHAIR_LENGTH;
    bool  vertical   = abs(turned.x) <= HUD_CROSSHAIR_THICKNESS && abs(turned.y) <= HUD_CROSSHAIR_LENGTH;
    float rollShare  = abs(roll) / PI;
    vec3  ringColor  = rollShare < HUD_ROLL_LEVEL
        ? HUD_GREEN
        : mix(HUD_YELLOW, HUD_RED, clamp(rollShare * HUD_ROLL_GAIN, 0.0, 1.0));

    paint(vertical, HUD_BLUE);
    paint(horizontal, HUD_GREEN);

    for (int i = 0; i < 4; i++) {
        vec2 center = corner * vec2(i % 2 == 0 ? -1.0 : 1.0, i < 2 ? -1.0 : 1.0);

        paint(abs(distance(uv, center) - HUD_RING_RADIUS) <= HUD_RING_THICKNESS, ringColor);
    }

    vec2 topLeft = uv - vec2(-corner.x, corner.y);

    paint(abs(topLeft.y) < HUD_AXIS_THICKNESS && topLeft.x > 0.0 && topLeft.x < HUD_AXIS_LENGTH, HUD_RED);
    paint(abs(topLeft.x) < HUD_AXIS_THICKNESS && topLeft.y > 0.0 && topLeft.y < HUD_AXIS_LENGTH, HUD_GREEN);
    paint(length(topLeft) < HUD_ORIGIN_OUTER && length(topLeft) > HUD_ORIGIN_INNER, HUD_BLUE);

    vec2 topRight = uv - corner;

    if (length(topRight) < HUD_RING_RADIUS) {
        vec2 axisX = vec2(-right.x, up.x);
        vec2 axisY = vec2(-right.y, up.y);
        vec2 axisZ = vec2(-right.z, up.z);

        paint(length(axisX) > HUD_AXIS_MIN_SHARE && isOnRay(topRight, axisX, HUD_AXIS_THICKNESS), HUD_RED);
        paint(length(axisY) > HUD_AXIS_MIN_SHARE && isOnRay(topRight, axisY, HUD_AXIS_THICKNESS), HUD_GREEN);
        paint(length(axisZ) > HUD_AXIS_MIN_SHARE && isOnRay(topRight, axisZ, HUD_AXIS_THICKNESS), HUD_BLUE);
    }

    vec2 bottomLeft = uv + corner;
    vec2 upMarker   = bottomLeft - vec2(0.0, HUD_RING_RADIUS + HUD_UP_OFFSET);
    bool upShown    = upMarker.y >= 0.0 && upMarker.y <= HUD_UP_HEIGHT
        && abs(upMarker.x) <= mix(HUD_UP_HALF_WIDTH, 0.0, upMarker.y / HUD_UP_HEIGHT);

    paint(length(bottomLeft) < HUD_RING_RADIUS
        && isOnRay(bottomLeft, vec2(cos(pitch), sin(pitch)), HUD_AXIS_THICKNESS), HUD_RED);
    paint(upShown, HUD_UP_COLOR);

    vec2 bottomRight = uv - vec2(corner.x, -corner.y);

    paint(length(bottomRight) < HUD_RING_RADIUS
        && isOnRay(bottomRight, vec2(sin(heading), cos(heading)), HUD_AXIS_THICKNESS), HUD_YELLOW);

    for (int i = 0; i < 4; i++) {
        float cardinal = float(i) * HALF_PI;

        paint(isOnTick(bottomRight, cardinal, HUD_TICK_CARDINAL_REACH, HUD_TICK_THICKNESS), HUD_TICK_CARDINAL_COLOR);
        paint(isOnTick(bottomRight, cardinal + QUARTER_PI, HUD_TICK_ORDINAL_REACH, HUD_TICK_THICKNESS),
            HUD_TICK_ORDINAL_COLOR);
    }

    for (int i = 0; i < HUD_TICK_MINOR_COUNT; i++) {

        if (i % HUD_TICK_MINOR_PER_OCTANT == 0)
            continue;

        float minor = float(i) * TWO_PI / float(HUD_TICK_MINOR_COUNT);

        paint(isOnTick(bottomRight, minor, HUD_TICK_MINOR_REACH, HUD_TICK_THICKNESS * HUD_TICK_MINOR_THINNING),
            HUD_TICK_MINOR_COLOR);
    }

    vec2  arrow     = bottomRight - vec2(0.0, HUD_RING_RADIUS + HUD_TICK_INSET);
    float shaftEnd  = HUD_ARROW_LENGTH * HUD_ARROW_SHAFT_SHARE;
    float headShare = clamp((arrow.y - shaftEnd) / (HUD_ARROW_LENGTH - shaftEnd), 0.0, 1.0);
    bool  shaft     = abs(arrow.x) <= HUD_ARROW_WIDTH * HUD_ARROW_SHAFT_WIDTH && arrow.y >= 0.0 && arrow.y <= shaftEnd;
    bool  head      = abs(arrow.x) <= HUD_ARROW_WIDTH * (1.0 - headShare)
        && arrow.y >= shaftEnd && arrow.y <= HUD_ARROW_LENGTH;

    paint(shaft || head, HUD_NORTH_COLOR);

    bool topBar = v_screenPos.y >= HUD_CORNER_OFFSET && v_screenPos.y <= HUD_CORNER_OFFSET + HUD_BAR_THICKNESS
        && abs(uv.x) <= HUD_BAR_LENGTH;

    if (topBar) {
        float across = sin(uv.x / HUD_BAR_LENGTH * PI);

        hud = vec4(vec3(HUD_BAR_BASE) + vec3(max(across, 0.0), 0.0, max(-across, 0.0)) * HUD_BAR_TINT, HUD_BAR_ALPHA);
        paint(abs(uv.x - heading / PI * HUD_BAR_LENGTH) < HUD_BAR_MARK_WIDTH, vec3(0.0));
    }

    bool leftBar = abs(uv.x + corner.x) <= HUD_BAR_THICKNESS * 0.5 && abs(uv.y) <= HUD_BAR_LENGTH;

    if (leftBar) {
        float rise = sin(uv.y / HUD_BAR_LENGTH * HALF_PI);

        hud = vec4(vec3(HUD_BAR_BASE) + vec3(max(-rise, 0.0), max(rise, 0.0), 0.0) * HUD_BAR_TINT, HUD_BAR_ALPHA);
        paint(abs(uv.y - pitch / HALF_PI * HUD_BAR_LENGTH) < HUD_BAR_MARK_WIDTH, vec3(0.0));
    }

    fragColor = hud;
}
