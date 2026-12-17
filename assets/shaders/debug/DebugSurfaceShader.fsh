#version 330 core

/*
 * The debug surface pass colors each face by the world axis its normal lies along: red for X, green for Y, blue for
 * Z.
 */

in vec3 vWorldNormal;
out vec4 FragColor;

void main() {
    vec3 n = abs(normalize(vWorldNormal));

    if (n.x > n.y && n.x > n.z)
        FragColor = vec4(1.0, 0.0, 0.0, 1.0);
    else if (n.y > n.x && n.y > n.z)
        FragColor = vec4(0.0, 1.0, 0.0, 1.0);
    else
        FragColor = vec4(0.0, 0.0, 1.0, 1.0);
}
