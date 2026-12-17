/*
 * The time UBO, filled per grid from its clock: the time of day and year, the shaders' own running clock and frame
 * time, the day's random value and the hour, minute and day.
 */

layout(std140) uniform TimeData {
    float u_timeOfDay;
    float u_timeOfYear;
    float u_rawTimeOfDay;
    float u_time;
    float u_randomNoiseFromDay;
    float u_deltaTime;
    int u_currentHour;
    int u_currentMinute;
    int u_currentDay;
};
