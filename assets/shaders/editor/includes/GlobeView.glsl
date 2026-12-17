/*
 * The one camera every globe view casts its rays from, as GlobeViewStruct hands it to the World Editor, the World
 * Map and the space around a globe: where the camera stands and the axes it looks along, in globe radii about the
 * globe's centre, the ray through a point of the view, and the point of the unit globe that ray strikes first.
 */

uniform vec3 u_globeCamera;
uniform vec3 u_globeForward;
uniform vec3 u_globeRight;
uniform vec3 u_globeUp;

vec3 resolveGlobeRay(vec2 ndc) {
    return normalize(u_globeForward + ndc.x * u_globeRight + ndc.y * u_globeUp);
}

bool strikeGlobe(vec3 ray, out vec3 point) {
    float along = dot(u_globeCamera, ray);
    float reach = along * along - (dot(u_globeCamera, u_globeCamera) - 1.0);

    point = vec3(0.0);

    if (reach < 0.0)
        return false;

    float distance = -along - sqrt(reach);

    if (distance < 0.0)
        return false;

    point = normalize(u_globeCamera + ray * distance);

    return true;
}
