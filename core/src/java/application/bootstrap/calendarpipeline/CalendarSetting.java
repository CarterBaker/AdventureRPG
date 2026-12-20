package application.bootstrap.calendarpipeline;

public class CalendarSetting {

    /*
     * Every constant the calendar pipeline owns: calendar keys, time and the clock, celestial lighting and the clock
     * buffer.
     */

    // Calendar Builder
    public static final String CALENDAR_KEY_DAYS_OF_WEEK = "daysOfWeek";
    public static final String CALENDAR_KEY_MONTHS = "months";
    public static final String CALENDAR_KEY_NAME = "name";
    public static final String CALENDAR_KEY_DAYS = "days";
    public static final String CALENDAR_KEY_DAYS_PER_DAY = "daysPerDay";
    public static final String CALENDAR_KEY_HOURS_PER_DAY = "hoursPerDay";
    public static final String CALENDAR_KEY_MINUTES_PER_HOUR = "minutesPerHour";
    public static final String CALENDAR_KEY_LUNAR_CYCLE_DAYS = "lunarCycleDays";
    public static final String CALENDAR_KEY_MIDDAY_OFFSET = "middayOffset";
    public static final String CALENDAR_KEY_YEARS_PER_AGE = "yearsPerAge";
    public static final String CALENDAR_KEY_START = "start";
    public static final String CALENDAR_KEY_YEAR = "year";
    public static final String CALENDAR_KEY_AGE = "age";
    public static final String CALENDAR_KEY_MONTH = "month";
    public static final String CALENDAR_KEY_DAY_OF_MONTH = "dayOfMonth";
    public static final String CALENDAR_KEY_HOUR = "hour";
    public static final String CALENDAR_KEY_MINUTE = "minute";
    public static final String CALENDAR_KEY_STAR = "star";
    public static final String CALENDAR_KEY_DISTANCE = "distance";
    public static final String CALENDAR_KEY_LUMINOSITY = "luminosity";
    public static final String CALENDAR_KEY_ECCENTRICITY = "eccentricity";
    public static final String CALENDAR_KEY_PERIHELION = "perihelion";
    public static final String CALENDAR_KEY_EQUINOX = "equinox";
    public static final String CALENDAR_KEY_MOON = "moon";
    public static final String CALENDAR_KEY_PHASE_OFFSET = "phaseOffset";
    public static final String CALENDAR_KEY_INCLINATION = "inclination";
    public static final String CALENDAR_KEY_NODAL_CYCLE_DAYS = "nodalCycleDays";
    public static final String CALENDAR_KEY_DISTANCE_CYCLE_DAYS = "distanceCycleDays";
    public static final String CALENDAR_KEY_SIZE_VARIATION = "sizeVariation";
    public static final String CALENDAR_KEY_RADIUS = "radius";
    public static final String CALENDAR_KEY_SEASONS = "seasons";
    public static final String CALENDAR_KEY_START_MONTH = "startMonth";
    public static final String CALENDAR_KEY_START_DAY_OF_MONTH = "startDayOfMonth";
    public static final String CALENDAR_KEY_DAY_LENGTH = "dayLength";

    // Time & Clock
    public static final long CLOCK_DAILY_STREAM_NOISE = 0L;
    public static final long CLOCK_DAILY_STREAM_SALT = 0x9E3779B97F4A7C15L;
    public static final float CLOCK_NOISE_MIN = 0.001f;
    public static final double CLOCK_NOON = 0.5;
    public static final double CLOCK_QUARTER = 0.25;
    public static final double CLOCK_SUNRISE_MAX = 0.45;
    public static final double CLOCK_SUNRISE_MIN = 0.05;
    public static final double CLOCK_SUNSET_MAX = 0.95;
    public static final double CLOCK_SUNSET_MIN = 0.55;
    public static final double CLOCK_THREE_QUARTERS = 0.75;
    public static final float CALENDAR_DEFAULT_DAY_LENGTH = 0.5f;
    public static final long MILLIS_PER_REAL_DAY = 86400000L;

    // Lighting
    public static final int CELESTIAL_KEPLER_ITERATIONS = 6;
    public static final double CELESTIAL_CELSIUS_TO_KELVIN = 273.15;
    public static final double CELESTIAL_REFRACTION_SCALE = 1.02;
    public static final double CELESTIAL_REFRACTION_LIFT = 10.3;
    public static final double CELESTIAL_REFRACTION_OFFSET = 5.11;
    public static final double CELESTIAL_REFRACTION_REFERENCE_KELVIN = 283.0;
    public static final double CELESTIAL_REFRACTION_MIN_ALTITUDE_DEGREES = -1.9;
    public static final double CELESTIAL_REFRACTION_FADE_DEGREES = 3.0;
    public static final double CELESTIAL_ARC_MINUTES_PER_DEGREE = 60.0;
    public static final double CELESTIAL_REFRACTION_SQUASH_STEP_DEGREES = 0.5;
    public static final double CELESTIAL_REFRACTION_SQUASH_MIN = 0.5;
    public static final double CELESTIAL_AIR_MASS_SCALE = 0.50572;
    public static final double CELESTIAL_AIR_MASS_OFFSET_DEGREES = 6.07995;
    public static final double CELESTIAL_AIR_MASS_EXPONENT = -1.6364;
    public static final double CELESTIAL_AIR_CLEAR_TRANSMITTANCE = 0.7;
    public static final double CELESTIAL_AIR_TRANSMITTANCE_EXPONENT = 0.678;
    public static final float CELESTIAL_POLE_MAX_ELEVATION_DEGREES = 90f;
    public static final float DEFAULT_MOON_DISTANCE = 60.3f;
    public static final float DEFAULT_MOON_RADIUS = 0.2727f;
    public static final float DEFAULT_STAR_ECCENTRICITY = 0.0167f;
    public static final float DEFAULT_STAR_EQUINOX = 0.0f;
    public static final float DEFAULT_STAR_PERIHELION = 0.0f;
    public static final float MOON_MAX_INCLINATION_DEGREES = 90f;

    // Clock Buffer
    public static final String UNIFORM_TIME = "u_time";
    public static final String UNIFORM_DELTA_TIME = "u_deltaTime";
    public static final String UNIFORM_CURRENT_DAY = "u_currentDay";
    public static final String UNIFORM_CURRENT_HOUR = "u_currentHour";
    public static final String UNIFORM_CURRENT_MINUTE = "u_currentMinute";
    public static final String UNIFORM_TIME_OF_DAY = "u_timeOfDay";
    public static final String UNIFORM_RAW_TIME_OF_DAY = "u_rawTimeOfDay";
    public static final String UNIFORM_TIME_OF_YEAR = "u_timeOfYear";
    public static final String UNIFORM_RANDOM_NOISE_FROM_DAY = "u_randomNoiseFromDay";
}
