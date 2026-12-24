/*
 * The values the character shading models share: the smallest amount worth painting, the grazing limit a view ray
 * through the surface is held to so a relief shift never runs away at the edge of a silhouette, and the specular of
 * plain skin, which a model keeps unless it sets its own.
 */

const float CHARACTER_DETAIL_EPSILON = 0.001;
const float CHARACTER_RELIEF_GRAZING = 0.25;
const float CHARACTER_SKIN_SPECULAR  = 0.08;
