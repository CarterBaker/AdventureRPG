package application.bootstrap.universepipeline;

public class UniverseSetting {

    /*
     * Every constant the universe pipeline owns: the keys of atoms, particles,
     * substances and universes, the stars and the sky dealt from them, a
     * planet's orbit, moons, rings, showers, air and seasons, and the space
     * between the planets.
     */

    // Atom Loader
    public static final String ATOM_KEY_ATOMS = "atoms";
    public static final String ATOM_KEY_NAME = "name";

    // Atom Builder
    public static final String ATOM_KEY_SYMBOL = "symbol";
    public static final String ATOM_KEY_MASS = "mass";

    // Particle Loader
    public static final String PARTICLE_KEY_PARTICLES = "particles";
    public static final String PARTICLE_KEY_NAME = "name";

    // Particle Builder
    public static final String PARTICLE_KEY_SCATTERING = "scattering";
    public static final String PARTICLE_KEY_ATOMS = "atoms";
    public static final String PARTICLE_KEY_ATOM = "atom";
    public static final String PARTICLE_KEY_COUNT = "count";

    // Substance Loader
    public static final String SUBSTANCE_KEY_SUBSTANCES = "substances";
    public static final String SUBSTANCE_KEY_NAME = "name";

    // Substance Builder
    public static final String SUBSTANCE_KEY_DISPLAY_NAME = "display_name";
    public static final String SUBSTANCE_KEY_DENSITY = "density";
    public static final String SUBSTANCE_KEY_PARTICLES = "particles";
    public static final String SUBSTANCE_FORMULA_NONE = "";

    // Substance Manager
    public static final String MAKEUP_KEY_MADE_OF = "made_of";

    // Makeup Utility
    public static final float MAKEUP_TOTAL_TOLERANCE = 0.001f;

    // Universe Manager
    public static final String STARTING_UNIVERSE = "D14Delta";

    // Universe Builder
    public static final String UNIVERSE_KEY_NAME = "name";
    public static final String UNIVERSE_KEY_CALENDAR = "calendar";
    public static final String UNIVERSE_KEY_SCALE = "scale";
    public static final String UNIVERSE_KEY_SYSTEMS = "systems";
    public static final String UNIVERSE_KEY_WORLD_SEED = "world_seed";
    public static final String UNIVERSE_KEY_PERSONALITY_SEED = "personality_seed";
    public static final String STAR_KEY_PLACE = "place";
    public static final double STAR_SYSTEM_LEAST_APART_LIGHT_YEARS = 0.1;
    public static final String STAR_KEY_RADIUS = "radius";
    public static final String STAR_KEY_TEMPERATURE = "temperature";
    public static final String UNIVERSE_KEY_COMETS = "comets";
    public static final int SYSTEM_MAX_COMETS = 8;
    public static final String COMET_KEY_PERIOD_YEARS = "period_years";
    public static final String COMET_KEY_PERIHELION = "perihelion";
    public static final String COMET_KEY_BRIGHTNESS = "brightness";
    public static final String COMET_KEY_TAIL_LENGTH = "tail_length";
    public static final String COMET_KEY_FIRST_RETURN = "first_return";
    public static final String COMET_KEY_INCLINATION = "inclination";
    public static final String COMET_KEY_NODE = "node";
    public static final String COMET_KEY_PERIAPSIS = "periapsis";
    public static final String COMET_KEY_COLOR = "color";
    public static final String UNIVERSE_KEY_PLANETS = "planets";

    // Star
    public static final double SUN_TEMPERATURE_KELVIN = 5772.0;
    public static final double STAR_LUMINOSITY_EXPONENT = 4.0;
    public static final double PLANCK_RED_KELVIN = 23586.0;
    public static final double PLANCK_GREEN_KELVIN = 26160.0;
    public static final double PLANCK_BLUE_KELVIN = 30941.0;
    public static final double STAR_HOT_KELVIN = 10000.0;
    public static final double STAR_COOL_KELVIN = 3000.0;

    // Star Manager
    public static final int STAR_FACE_COUNT = 6;
    public static final int STAR_FIELD_CELLS = 80;
    public static final int STAR_BRIGHT_CELLS = 18;
    public static final int STAR_BRIGHT_SLOTS = 2;
    public static final int STAR_SKY_WIDTH = STAR_FIELD_CELLS * STAR_FACE_COUNT;
    public static final int STAR_SKY_HEIGHT = STAR_FIELD_CELLS + STAR_BRIGHT_CELLS;
    public static final int STAR_SKY_CHANNELS = 4;
    public static final int STAR_SKY_FLOATS = STAR_SKY_WIDTH * STAR_SKY_HEIGHT * STAR_SKY_CHANNELS;
    public static final int STAR_SKY_COUNT = 4;
    public static final double STAR_DRIFT_ANGLE = 2.0e-4;
    public static final String UNIFORM_STAR_SKY = "u_starSky";

    // Star Deal
    public static final double STAR_FIELD_EDGE = 0.15;
    public static final double STAR_BRIGHT_EDGE = 0.45;
    public static final int STAR_CELL_CORNERS = 4;
    public static final float STAR_SIGHT_FIRST_LIGHT_YEARS = 0.0016f;
    public static final float STAR_SIGHT_LAST_LIGHT_YEARS = 0.0064f;
    public static final double STAR_SYSTEM_LEAST_RANK = 0.6;
    public static final int STAR_LEVELS = 8;
    public static final double STAR_CELL_LIGHT_YEARS = 8.0;
    public static final double STAR_SIGHT_CELLS = 4.575;
    public static final int STAR_DEPTH_DRAW = 2;
    public static final int STAR_LIGHT_DRAW = 3;
    public static final int STAR_TONE_DRAW = 4;
    public static final int STAR_RANK_CHANNEL = 2;
    public static final int STAR_TONE_CHANNEL = 3;
    public static final double STAR_FAINTEST_LIGHT =
            1.0 / (STAR_CELL_LIGHT_YEARS * STAR_SIGHT_CELLS * STAR_CELL_LIGHT_YEARS * STAR_SIGHT_CELLS);
    public static final double STAR_LEVEL_LIGHT_SPAN = 3.0;
    public static final int STAR_LEVEL_REACH_CELLS = 10;
    public static final int STAR_LEVEL_REACH_SQUARED = 118;
    public static final long STAR_LEVEL_SALT = 0x9E3779B97F4A7C15L;
    public static final long STAR_DEPTH_SALT = 0xD6E8FEB86659FD93L;
    public static final int STAR_DRAW_BITS = 12;
    public static final int STAR_DRAW_VALUES = 1 << STAR_DRAW_BITS;
    public static final int STAR_DRAW_MASK = STAR_DRAW_VALUES - 1;
    public static final double STAR_BRIGHT_SHARE = 0.0146;

    // Planet Orbit
    public static final double STAR_TEMPERATURE_EXPONENT = 0.25;
    public static final double STAR_BRIGHTNESS_EXPONENT = 0.2;
    public static final double STAR_MIN_BRIGHTNESS = 0.2;
    public static final double STAR_MAX_BRIGHTNESS = 1.25;
    public static final String PLANET_KEY_ORBIT = "orbit";
    public static final String ORBIT_KEY_DISTANCE = "distance";
    public static final String ORBIT_KEY_ECCENTRICITY = "eccentricity";
    public static final String ORBIT_KEY_PERIHELION = "perihelion";
    public static final String ORBIT_KEY_EQUINOX = "equinox";
    public static final String ORBIT_KEY_LONGITUDE = "longitude";
    public static final float DEFAULT_ORBIT_ECCENTRICITY = 0f;
    public static final float DEFAULT_ORBIT_PERIHELION = 0f;
    public static final float DEFAULT_ORBIT_EQUINOX = 0f;
    public static final float DEFAULT_ORBIT_LONGITUDE = 0f;

    // Planet Moon
    public static final int PLANET_MAX_MOONS = 8;
    public static final int MOON_NONE = -1;
    public static final double MOON_SIZE_TOLERANCE = 0.02;
    public static final String PLANET_KEY_CIRCLES = "circles";
    public static final float REFERENCE_MOON_DISTANCE = 60.3f;
    public static final float REFERENCE_MOON_RADIUS = 0.2727f;
    public static final float REFERENCE_MOON_APPARENT_SIZE = REFERENCE_MOON_RADIUS / REFERENCE_MOON_DISTANCE;
    public static final String PLANET_KEY_MOONS = "moons";
    public static final String MOON_KEY_NAME = "name";
    public static final String MOON_KEY_CYCLE_DAYS = "cycle_days";
    public static final String MOON_KEY_PHASE_OFFSET = "phase_offset";
    public static final String MOON_KEY_INCLINATION = "inclination";
    public static final String MOON_KEY_NODAL_CYCLE_DAYS = "nodal_cycle_days";
    public static final String MOON_KEY_DISTANCE_CYCLE_DAYS = "distance_cycle_days";
    public static final String MOON_KEY_SIZE_VARIATION = "size_variation";
    public static final String MOON_KEY_DISTANCE = "distance";
    public static final String MOON_KEY_RADIUS = "radius";
    public static final String MOON_KEY_COLOR = "color";
    public static final float MOON_MAX_INCLINATION_DEGREES = 90f;

    // Planet Ring
    public static final int PLANET_MAX_RINGS = 8;
    public static final String PLANET_KEY_RINGS = "rings";
    public static final String RING_KEY_INNER_RADIUS = "inner_radius";
    public static final String RING_KEY_OUTER_RADIUS = "outer_radius";
    public static final String RING_KEY_COLOR = "color";
    public static final String RING_KEY_OPACITY = "opacity";

    // Meteor Shower
    public static final String PLANET_KEY_METEOR_SHOWERS = "meteor_showers";
    public static final String SHOWER_KEY_NAME = "name";
    public static final String SHOWER_KEY_START_MONTH = "start_month";
    public static final String SHOWER_KEY_START_DAY = "start_day";
    public static final String SHOWER_KEY_DAYS = "days";
    public static final String SHOWER_KEY_HOURLY_COUNT = "hourly_count";
    public static final String SHOWER_KEY_RIGHT_ASCENSION = "right_ascension";
    public static final String SHOWER_KEY_DECLINATION = "declination";
    public static final float SHOWER_MAX_DECLINATION_DEGREES = 90f;

    // Planet Atmosphere
    public static final float REFERENCE_PRESSURE_PASCALS = 101325f;
    public static final float ATMOSPHERE_SKY_FULL_PASCALS = 100f;
    public static final float ATMOSPHERE_MAX_SCATTERING = 1.2f;
    public static final double GAS_CONSTANT = 8.314462;
    public static final double GRAMS_PER_KILOGRAM = 1000.0;
    public static final double STANDARD_GRAVITY = 9.80665;
    public static final double ATMOSPHERE_HEIGHT_SHARE = 0.1779;
    public static final float ATMOSPHERE_SHARE_TOLERANCE = 0.001f;
    public static final String PLANET_KEY_ATMOSPHERE = "atmosphere";
    public static final String ATMOSPHERE_KEY_PRESSURE = "pressure";
    public static final String ATMOSPHERE_KEY_TEMPERATURE = "temperature";
    public static final String ATMOSPHERE_KEY_PARTICLES = "particles";
    public static final String ATMOSPHERE_KEY_PARTICLE = "particle";
    public static final String ATMOSPHERE_KEY_SHARE = "share";

    // Planet Seasons
    public static final String PLANET_KEY_SEASONS = "seasons";
    public static final String SEASON_KEY_NAME = "name";
    public static final String SEASON_KEY_START_MONTH = "start_month";
    public static final String SEASON_KEY_START_DAY = "start_day";
    public static final String SEASON_KEY_DAY_LENGTH = "day_length";

    // Space Manager
    public static final int SPACE_MAX_BODIES = 32;
    public static final double ASTRONOMICAL_UNIT_METERS = 1.495978707e11;
    public static final double LIGHT_YEAR_METERS = 9.4607304725808e15;
    public static final double SUN_RADIUS_METERS = 6.957e8;
    public static final double SPACE_MIN_CEILING_METERS = 3000.0;
    public static final double SPACE_CEILING_SCALE_HEIGHTS = 6.0;

    // Space Frame
    public static final float SKY_MOON_RADIUS = 0.060f;
    public static final double SPACE_SWELL_FIRST_RADII = 4.0;
    public static final double SPACE_SWELL_REACH =
            REFERENCE_MOON_DISTANCE / REFERENCE_MOON_RADIUS / SPACE_SWELL_FIRST_RADII;
    public static final double SPACE_SWELL_EXPONENT =
            Math.log(SKY_MOON_RADIUS / REFERENCE_MOON_APPARENT_SIZE) / Math.log(SPACE_SWELL_REACH);

    // Space Ground
    public static final double SPACE_MAP_NEAR_RADII = 5.0;
    public static final double SPACE_GROUND_NEAR_RADII = 3.0;
    public static final double SPACE_GROUND_FIRST_SHARE = 0.25;
    public static final double SPACE_GROUND_HORIZON_MARGIN = 1.1;
    public static final double SPACE_GROUND_DRIFT_SHARE = 0.12;
    public static final double SPACE_GROUND_GROWTH = 1.25;
    public static final int SPACE_GROUND_TEXELS = 512;
    public static final double SPACE_GROUND_POLE_LIMIT = 0.9;

    // Space Buffer
    public static final int SPACE_TURN_ROWS = SPACE_MAX_BODIES * 3;
    public static final int SPACE_BODY_NONE = -1;
    public static final double SPACE_RING_FARTHEST_RADII = 1500.0;
    public static final float SPACE_AIR_LEAST_SCATTERING = 0.001f;
    public static final double SPACE_POINT_REFERENCE_METERS = 1.8e14;
    public static final double SPACE_POINT_EXPONENT = 0.4;
    public static final double SPACE_POINT_FAINTEST = 0.45;
    public static final double SPACE_POINT_BRIGHTEST = 1.5;
    public static final String UNIFORM_SPACE_PLACES = "u_spacePlaces";
    public static final String UNIFORM_SPACE_SUNS = "u_spaceSuns";
    public static final String UNIFORM_SPACE_AIRS = "u_spaceAirs";
    public static final String UNIFORM_SPACE_TURNS = "u_spaceTurns";
    public static final String UNIFORM_RING_SPANS = "u_ringSpans";
    public static final String UNIFORM_RING_COLORS = "u_ringColors";
    public static final String UNIFORM_RING_PLACE = "u_ringPlace";
    public static final String UNIFORM_RING_POLE = "u_ringPole";
    public static final String UNIFORM_GROUND_CENTER = "u_groundCenter";
    public static final String UNIFORM_GROUND_AXIS_S = "u_groundAxisS";
    public static final String UNIFORM_GROUND_AXIS_T = "u_groundAxisT";
    public static final String UNIFORM_SPACE_VIEW = "u_spaceView";
}
