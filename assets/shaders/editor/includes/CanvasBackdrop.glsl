/*
 * The ground a flat editor canvas lays an image on, as an image editor shows one: a checkerboard where the image's
 * square lies, so its transparency reads, the background color around it, and a border of a fixed width in pixels
 * traced round the square's edge. The UV Editor and the Image Editor both draw their canvas this way.
 */

uniform vec4  u_backgroundColor;
uniform vec4  u_checkerColor;
uniform vec4  u_borderColor;
uniform float u_checkerCells;
uniform float u_borderWidth;

vec3 resolveCanvasChecker(vec2 uv) {
    vec2 cell = floor(uv * u_checkerCells);

    return mix(u_backgroundColor.rgb, u_checkerColor.rgb, mod(cell.x + cell.y, 2.0));
}

bool isOnCanvas(vec2 local) {
    return all(greaterThanEqual(local, vec2(0.0))) && all(lessThanEqual(local, vec2(1.0)));
}

vec3 applyCanvasBorder(vec3 color, vec2 local, vec2 reach) {
    vec2  within = step(-reach, local) * step(local, vec2(1.0) + reach);
    vec2  line   = step(min(abs(local), abs(local - vec2(1.0))), reach);
    float onEdge = max(line.x * within.y, line.y * within.x);

    return mix(color, u_borderColor.rgb, onEdge * u_borderColor.a);
}
