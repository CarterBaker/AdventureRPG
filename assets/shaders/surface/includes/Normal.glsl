/*
 * Tangent space from any normal, for voxel faces that carry no vertex tangents: an axis-aligned frame built about
 * the bevel-blended normal the evaluation stage hands on, so normal maps orient correctly on flat faces and
 * bevelled edges alike.
 */

const float TBN_POLE_COSINE = 0.999;

mat3 buildTBN(vec3 N) {
    vec3 up = abs(N.y) < TBN_POLE_COSINE ? vec3(0.0, 1.0, 0.0) : vec3(0.0, 0.0, 1.0);
    vec3 T  = normalize(cross(up, N));
    vec3 B  = cross(N, T);
    return mat3(T, B, N);
}

vec3 toViewSpaceNormal(vec3 tangentNormal, vec3 vNormal, mat4 viewMat) {
    mat3 TBN    = buildTBN(normalize(vNormal));
    vec3 worldN = normalize(TBN * tangentNormal);
    return normalize(mat3(viewMat) * worldN);
}
