/*
 * The precipitation UBO, filled per grid from its PrecipitationInstance: the top of every column of the
 * precipitation window in sub-voxels, packed two heights to an int and four ints to a vector, the window's
 * placement, the precipitation's state and how far around the viewer a vehicle's roof keeps it off.
 */

layout(std140) uniform PrecipitationData {
    ivec4 u_precipitationColumns[ENGINE_PRECIPITATION_COLUMN_VECTORS];
    ivec4 u_precipitationWindow;
    vec4  u_precipitationState;
    float u_precipitationShelter;
};
