/*
 * A painted item's normal set by the cofactors of its model matrix, so an item stretched to fit its place stays lit
 * by its true shape.
 */

vec3 placeNormal(mat4 model, vec3 normal) {
    return mat3(cross(model[1].xyz, model[2].xyz), cross(model[2].xyz, model[0].xyz),
            cross(model[0].xyz, model[1].xyz)) * normal;
}
