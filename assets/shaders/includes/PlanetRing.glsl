/*
 * What a planet's rings show at a distance from its centre, in the planet's radii: the color of every ring there and
 * how much together they hide, their edges softened. A point behind the planet, seen from the sun, stands in its
 * shadow, where only a little light thrown back by the rest of the rings is left.
 */

const float PLANET_RING_EDGE_SHARE    = 0.04;
const float PLANET_RING_SHADE_SOFT    = 0.03;
const float PLANET_RING_SHADE_AMBIENT = 0.06;

vec4 resolvePlanetRing(
    float radius,
    vec4 spans[ENGINE_PLANET_MAX_RINGS],
    vec4 colors[ENGINE_PLANET_MAX_RINGS],
    int count) {
    vec3  color = vec3(0.0);
    float cover = 0.0;

    for (int i = 0; i < count; i++) {
        float soft  = (spans[i].y - spans[i].x) * PLANET_RING_EDGE_SHARE;
        float share = smoothstep(spans[i].x, spans[i].x + soft, radius)
            * (1.0 - smoothstep(spans[i].y - soft, spans[i].y, radius)) * spans[i].z;

        color  = mix(color, colors[i].rgb, share / max(share + cover * (1.0 - share), 1e-5));
        cover += share * (1.0 - cover);
    }

    return vec4(color, cover);
}

float resolvePlanetShade(vec3 point, vec3 sunDir) {
    float along = dot(point, sunDir);

    if (along > 0.0)
        return 1.0;

    float apart = length(point - sunDir * along);

    return mix(PLANET_RING_SHADE_AMBIENT, 1.0,
        smoothstep(1.0 - PLANET_RING_SHADE_SOFT, 1.0 + PLANET_RING_SHADE_SOFT, apart));
}
