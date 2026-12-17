/*
 * The wind UBO, filled per grid every frame: the grid's live local wind and its ambient temperature, both derived
 * from its weather and season.
 */

layout(std140) uniform WindData {
    vec3  u_windDirection;
    float u_windSpeed;
    float u_temperature;
};

const float WIND_CALM_HEADING_SQ = 0.0001;
