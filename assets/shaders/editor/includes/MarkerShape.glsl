/*
 * A flat marker drawn as a polygon with an outline, the way the World Map draws its player arrow and the placement
 * icons draw houses, banners and cameras: the signed distance from a point to a polygon of up to six corners, inside
 * negative, and the marker's fill and outline colors laid by that distance with an edge one pixel soft. Corners past
 * the count a marker uses are ignored.
 */

uniform vec4  u_fillColor;
uniform vec4  u_outlineColor;
uniform float u_outlineWidth;

const int MARKER_SHAPE_CORNER_MAX = 6;

float signedDistanceToShape(vec2 point, vec2 corners[MARKER_SHAPE_CORNER_MAX], int count) {
    float distanceSq = dot(point - corners[0], point - corners[0]);
    float side       = 1.0;

    for (int i = 0, j = count - 1; i < count; j = i, i++) {
        vec2 edge    = corners[j] - corners[i];
        vec2 toPoint = point - corners[i];
        vec2 nearest = toPoint - edge * clamp(dot(toPoint, edge) / dot(edge, edge), 0.0, 1.0);

        distanceSq = min(distanceSq, dot(nearest, nearest));

        bvec3 crossing = bvec3(point.y >= corners[i].y,
            point.y < corners[j].y,
            edge.x * toPoint.y > edge.y * toPoint.x);

        if (all(crossing) || all(not(crossing)))
            side = -side;
    }

    return side * sqrt(distanceSq);
}

vec4 resolveMarkerColor(float distance) {
    float pixel = fwidth(distance);
    float shape = 1.0 - smoothstep(u_outlineWidth - pixel, u_outlineWidth + pixel, distance);
    float fill  = 1.0 - smoothstep(-pixel, pixel, distance);
    vec4  color = mix(u_outlineColor, u_fillColor, fill);

    return vec4(color.rgb, color.a * shape);
}
