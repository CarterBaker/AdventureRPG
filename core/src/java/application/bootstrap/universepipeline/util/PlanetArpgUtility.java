package application.bootstrap.universepipeline.util;

import application.bootstrap.calendarpipeline.calendar.SeasonRangeStruct;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.particle.ParticleHandle;
import application.bootstrap.universepipeline.particlemanager.ParticleManager;
import application.bootstrap.universepipeline.planet.MeteorShowerStruct;
import application.bootstrap.universepipeline.planet.PlanetAtmosphereStruct;
import application.bootstrap.universepipeline.planet.PlanetMoonStruct;
import application.bootstrap.universepipeline.planet.PlanetOrbitStruct;
import application.bootstrap.universepipeline.planet.PlanetRingStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.PeriodUtility;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class PlanetArpgUtility extends EngineUtility {

    /*
     * Reads what stands round a planet out of its ARPG file: the orbit it
     * keeps, its moons, its rings, its meteor showers and its atmosphere, each
     * checked against the range it can truly take, and the seasons its year
     * runs through. How high an atmosphere stands follows from its
     * temperature, the mass of its particles and the pull of its planet. A
     * planet without moons, rings or an atmosphere leaves them out and has
     * none.
     */

    // Orbit \\

    public static PlanetOrbitStruct parseOrbit(ArpgObjectStruct arpg, String planetName) {

        ArpgObjectStruct orbitArpg = ArpgUtility.validateObject(arpg, UniverseSetting.PLANET_KEY_ORBIT);
        float distance = ArpgUtility.validateFloat(orbitArpg, UniverseSetting.ORBIT_KEY_DISTANCE);
        float eccentricity = ArpgUtility.getFloat(
                orbitArpg, UniverseSetting.ORBIT_KEY_ECCENTRICITY, UniverseSetting.DEFAULT_ORBIT_ECCENTRICITY);
        float perihelion = ArpgUtility.getFloat(
                orbitArpg, UniverseSetting.ORBIT_KEY_PERIHELION, UniverseSetting.DEFAULT_ORBIT_PERIHELION);
        float equinox = ArpgUtility.getFloat(
                orbitArpg, UniverseSetting.ORBIT_KEY_EQUINOX, UniverseSetting.DEFAULT_ORBIT_EQUINOX);

        double longitude = Math.toRadians(ArpgUtility.getFloat(
                orbitArpg, UniverseSetting.ORBIT_KEY_LONGITUDE, UniverseSetting.DEFAULT_ORBIT_LONGITUDE));

        requirePositive(planetName, UniverseSetting.ORBIT_KEY_DISTANCE, distance);
        requireFraction(planetName, UniverseSetting.ORBIT_KEY_ECCENTRICITY, eccentricity);
        requireFraction(planetName, UniverseSetting.ORBIT_KEY_PERIHELION, perihelion);
        requireFraction(planetName, UniverseSetting.ORBIT_KEY_EQUINOX, equinox);

        return new PlanetOrbitStruct(distance, eccentricity, perihelion, equinox, longitude);
    }

    // Moons \\

    public static PlanetMoonStruct[] parseMoons(ArpgObjectStruct arpg, String planetName) {

        if (!arpg.has(UniverseSetting.PLANET_KEY_MOONS))
            return new PlanetMoonStruct[0];

        ArpgArrayStruct moonsArpg = ArpgUtility.validateArray(arpg, UniverseSetting.PLANET_KEY_MOONS);

        requireAtMost(planetName, UniverseSetting.PLANET_KEY_MOONS, moonsArpg.size(), UniverseSetting.PLANET_MAX_MOONS);

        PlanetMoonStruct[] planetMoonStructs = new PlanetMoonStruct[moonsArpg.size()];

        for (int i = 0; i < planetMoonStructs.length; i++)
            planetMoonStructs[i] = parseMoon(moonsArpg.get(i).getAsObject(), planetName);

        return planetMoonStructs;
    }

    private static PlanetMoonStruct parseMoon(ArpgObjectStruct moonArpg, String planetName) {

        String moonName = ArpgUtility.validateString(moonArpg, UniverseSetting.MOON_KEY_NAME);
        String owner = planetName + EngineSetting.PATH_SEPARATOR + moonName;
        float cycleDays = ArpgUtility.validateFloat(moonArpg, UniverseSetting.MOON_KEY_CYCLE_DAYS);
        float phaseOffset = ArpgUtility.validateFloat(moonArpg, UniverseSetting.MOON_KEY_PHASE_OFFSET);
        float inclination = ArpgUtility.validateFloat(moonArpg, UniverseSetting.MOON_KEY_INCLINATION);
        float nodalCycleDays = ArpgUtility.validateFloat(moonArpg, UniverseSetting.MOON_KEY_NODAL_CYCLE_DAYS);
        float distanceCycleDays = ArpgUtility.validateFloat(moonArpg, UniverseSetting.MOON_KEY_DISTANCE_CYCLE_DAYS);
        float sizeVariation = ArpgUtility.validateFloat(moonArpg, UniverseSetting.MOON_KEY_SIZE_VARIATION);
        float distance = ArpgUtility.validateFloat(moonArpg, UniverseSetting.MOON_KEY_DISTANCE);
        float radius = ArpgUtility.validateFloat(moonArpg, UniverseSetting.MOON_KEY_RADIUS);

        requirePositive(owner, UniverseSetting.MOON_KEY_CYCLE_DAYS, cycleDays);
        requireFraction(owner, UniverseSetting.MOON_KEY_PHASE_OFFSET, phaseOffset);
        requirePositive(owner, UniverseSetting.MOON_KEY_NODAL_CYCLE_DAYS, nodalCycleDays);
        requirePositive(owner, UniverseSetting.MOON_KEY_DISTANCE_CYCLE_DAYS, distanceCycleDays);
        requireFraction(owner, UniverseSetting.MOON_KEY_SIZE_VARIATION, sizeVariation);
        requirePositive(owner, UniverseSetting.MOON_KEY_RADIUS, radius);

        if (inclination < 0f || inclination > UniverseSetting.MOON_MAX_INCLINATION_DEGREES)
            throwException("Planet \"" + owner + "\" inclination " + inclination
                    + " is out of range — must be between 0.0 and " + UniverseSetting.MOON_MAX_INCLINATION_DEGREES);

        if (distance <= 1f + radius)
            throwException("Planet \"" + owner + "\" distance " + distance
                    + " is out of range — a moon must clear its planet, above 1.0 plus its radius");

        return new PlanetMoonStruct(
                moonName, cycleDays, phaseOffset, (float) Math.toRadians(inclination), nodalCycleDays,
                distanceCycleDays, sizeVariation, distance, radius,
                parseColor(moonArpg, UniverseSetting.MOON_KEY_COLOR));
    }

    // Parent \\

    public static int resolveParentMoon(WorldHandle parentWorldHandle, String moonName, double faceBlocks) {

        if (parentWorldHandle == null)
            return UniverseSetting.MOON_NONE;

        String parentName = parentWorldHandle.getWorldName();
        PlanetMoonStruct[] planetMoonStructs = parentWorldHandle.getMoons();

        if (parentWorldHandle.isMoon())
            throwException("Moon \"" + moonName + "\" circles \"" + parentName
                    + "\", which is a moon itself — a moon circles a planet");

        for (int i = 0; i < planetMoonStructs.length; i++) {

            if (!planetMoonStructs[i].getMoonName().equals(moonName))
                continue;

            double radius = faceBlocks / parentWorldHandle.getWorldScale().y;

            if (Math.abs(radius / planetMoonStructs[i].getRadius() - 1.0) > UniverseSetting.MOON_SIZE_TOLERANCE)
                throwException("Moon \"" + moonName + "\" is " + radius + " times the size of \"" + parentName
                        + "\", whose file gives it a radius of " + planetMoonStructs[i].getRadius()
                        + " — the two must agree");

            return i;
        }

        return throwException("Moon \"" + moonName + "\" circles \"" + parentName
                + "\", which has no moon of that name — list it under its moons");
    }

    public static PlanetMoonStruct[] createParentMoons(WorldHandle parentWorldHandle, int parentMoonIndex) {

        PlanetMoonStruct planetMoonStruct = parentWorldHandle.getMoons()[parentMoonIndex];

        return new PlanetMoonStruct[]{new PlanetMoonStruct(
                parentWorldHandle.getWorldName(),
                planetMoonStruct.getCycleDays(),
                (float) PeriodUtility.wrapFraction(planetMoonStruct.getPhaseOffset() + EngineSetting.HALF_DOUBLE),
                -planetMoonStruct.getInclinationRadians(),
                planetMoonStruct.getNodalCycleDays(),
                planetMoonStruct.getDistanceCycleDays(),
                planetMoonStruct.getSizeVariation(),
                planetMoonStruct.getDistance() / planetMoonStruct.getRadius(),
                1f / planetMoonStruct.getRadius(),
                planetMoonStruct.getColor())};
    }

    // Rings \\

    public static PlanetRingStruct[] parseRings(ArpgObjectStruct arpg, String planetName) {

        if (!arpg.has(UniverseSetting.PLANET_KEY_RINGS))
            return new PlanetRingStruct[0];

        ArpgArrayStruct ringsArpg = ArpgUtility.validateArray(arpg, UniverseSetting.PLANET_KEY_RINGS);

        requireAtMost(planetName, UniverseSetting.PLANET_KEY_RINGS, ringsArpg.size(), UniverseSetting.PLANET_MAX_RINGS);

        PlanetRingStruct[] planetRingStructs = new PlanetRingStruct[ringsArpg.size()];

        for (int i = 0; i < planetRingStructs.length; i++)
            planetRingStructs[i] = parseRing(ringsArpg.get(i).getAsObject(), planetName);

        return planetRingStructs;
    }

    private static PlanetRingStruct parseRing(ArpgObjectStruct ringArpg, String planetName) {

        float innerRadius = ArpgUtility.validateFloat(ringArpg, UniverseSetting.RING_KEY_INNER_RADIUS);
        float outerRadius = ArpgUtility.validateFloat(ringArpg, UniverseSetting.RING_KEY_OUTER_RADIUS);
        float opacity = ArpgUtility.validateFloat(ringArpg, UniverseSetting.RING_KEY_OPACITY);

        if (innerRadius <= 1f || outerRadius <= innerRadius)
            throwException("Planet \"" + planetName + "\" has a ring from " + innerRadius + " to " + outerRadius
                    + " — a ring starts above 1.0, the planet's own radius, and ends farther out than it starts");

        if (opacity <= 0f || opacity > 1f)
            throwException("Planet \"" + planetName + "\" ring opacity " + opacity
                    + " is out of range — must be above 0.0 and at most 1.0");

        return new PlanetRingStruct(
                innerRadius, outerRadius, parseColor(ringArpg, UniverseSetting.RING_KEY_COLOR), opacity);
    }

    // Meteor Showers \\

    public static MeteorShowerStruct[] parseMeteorShowers(ArpgObjectStruct arpg, String planetName) {

        if (!arpg.has(UniverseSetting.PLANET_KEY_METEOR_SHOWERS))
            return new MeteorShowerStruct[0];

        ArpgArrayStruct showersArpg = ArpgUtility.validateArray(arpg, UniverseSetting.PLANET_KEY_METEOR_SHOWERS);
        MeteorShowerStruct[] meteorShowerStructs = new MeteorShowerStruct[showersArpg.size()];

        for (int i = 0; i < meteorShowerStructs.length; i++)
            meteorShowerStructs[i] = parseMeteorShower(showersArpg.get(i).getAsObject(), planetName);

        return meteorShowerStructs;
    }

    private static MeteorShowerStruct parseMeteorShower(ArpgObjectStruct showerArpg, String planetName) {

        String showerName = ArpgUtility.validateString(showerArpg, UniverseSetting.SHOWER_KEY_NAME);
        String owner = planetName + EngineSetting.PATH_SEPARATOR + showerName;
        int startMonth = ArpgUtility.validateInt(showerArpg, UniverseSetting.SHOWER_KEY_START_MONTH);
        int startDayOfMonth = ArpgUtility.validateInt(showerArpg, UniverseSetting.SHOWER_KEY_START_DAY);
        int days = ArpgUtility.validateInt(showerArpg, UniverseSetting.SHOWER_KEY_DAYS);
        float hourlyCount = ArpgUtility.validateFloat(showerArpg, UniverseSetting.SHOWER_KEY_HOURLY_COUNT);
        float rightAscension = ArpgUtility.validateFloat(showerArpg, UniverseSetting.SHOWER_KEY_RIGHT_ASCENSION);
        float declination = ArpgUtility.validateFloat(showerArpg, UniverseSetting.SHOWER_KEY_DECLINATION);

        requirePositive(owner, UniverseSetting.SHOWER_KEY_HOURLY_COUNT, hourlyCount);

        if (startMonth < 0 || startDayOfMonth < 1 || days < 1)
            throwException("Planet \"" + owner
                    + "\" needs a start month of 0 or more, a start day of 1 or more and at least 1 day");

        if (Math.abs(declination) > UniverseSetting.SHOWER_MAX_DECLINATION_DEGREES)
            throwException("Planet \"" + owner + "\" declination " + declination + " is out of range — must be within "
                    + UniverseSetting.SHOWER_MAX_DECLINATION_DEGREES + " of the equator");

        double turn = Math.toRadians(rightAscension);
        double height = Math.toRadians(declination);

        return new MeteorShowerStruct(
                startMonth, startDayOfMonth, days, hourlyCount,
                new Vector3Double(
                        Math.cos(height) * Math.cos(turn), Math.cos(height) * Math.sin(turn), Math.sin(height)));
    }

    // Atmosphere \\

    public static PlanetAtmosphereStruct parseAtmosphere(
            ArpgObjectStruct arpg,
            String planetName,
            float gravityMultiplier,
            ParticleManager particleManager) {

        if (!arpg.has(UniverseSetting.PLANET_KEY_ATMOSPHERE))
            return createVacuum();

        ArpgObjectStruct atmosphereArpg = ArpgUtility.validateObject(arpg, UniverseSetting.PLANET_KEY_ATMOSPHERE);
        float pressure = ArpgUtility.validateFloat(atmosphereArpg, UniverseSetting.ATMOSPHERE_KEY_PRESSURE);
        float temperature = ArpgUtility.validateFloat(atmosphereArpg, UniverseSetting.ATMOSPHERE_KEY_TEMPERATURE);
        ArpgArrayStruct particlesArpg =
                ArpgUtility.validateArray(atmosphereArpg, UniverseSetting.ATMOSPHERE_KEY_PARTICLES);
        short[] particleIDs = new short[particlesArpg.size()];
        float[] shares = new float[particlesArpg.size()];
        Vector3 mixedScattering = new Vector3();
        float molarMass = 0f;
        float total = 0f;

        requirePositive(planetName, UniverseSetting.ATMOSPHERE_KEY_PRESSURE, pressure);
        requirePositive(planetName, UniverseSetting.ATMOSPHERE_KEY_TEMPERATURE, temperature);

        for (int i = 0; i < particleIDs.length; i++) {

            ArpgObjectStruct particleArpg = particlesArpg.get(i).getAsObject();

            particleIDs[i] = particleManager.getParticleIDFromParticleName(
                    ArpgUtility.validateString(particleArpg, UniverseSetting.ATMOSPHERE_KEY_PARTICLE));
            shares[i] = ArpgUtility.validateFloat(particleArpg, UniverseSetting.ATMOSPHERE_KEY_SHARE);

            requirePositive(planetName, UniverseSetting.ATMOSPHERE_KEY_SHARE, shares[i]);

            ParticleHandle particleHandle = particleManager.getParticleHandleFromParticleID(particleIDs[i]);
            Vector3 scattering = particleHandle.getScattering();

            mixedScattering.x += scattering.x * shares[i];
            mixedScattering.y += scattering.y * shares[i];
            mixedScattering.z += scattering.z * shares[i];
            molarMass += particleHandle.getMolarMass() * shares[i];
            total += shares[i];
        }

        if (Math.abs(total - 1f) > UniverseSetting.ATMOSPHERE_SHARE_TOLERANCE)
            throwException("Planet \"" + planetName + "\" mixes its atmosphere from shares adding up to " + total
                    + " — the shares of all its particles together must make 1.0");

        return new PlanetAtmosphereStruct(
                pressure,
                temperature,
                resolveScaleHeight(temperature, molarMass, gravityMultiplier),
                particleIDs,
                shares,
                mixedScattering);
    }

    private static float resolveScaleHeight(float temperature, float molarMass, float gravityMultiplier) {
        return (float) (UniverseSetting.ATMOSPHERE_HEIGHT_SHARE * UniverseSetting.GAS_CONSTANT * temperature
                * UniverseSetting.GRAMS_PER_KILOGRAM
                / (molarMass * UniverseSetting.STANDARD_GRAVITY * gravityMultiplier));
    }

    public static PlanetAtmosphereStruct createVacuum() {
        return new PlanetAtmosphereStruct(0f, 0f, 1f, new short[0], new float[0], new Vector3());
    }

    // Seasons \\

    public static ObjectArrayList<SeasonRangeStruct> parseSeasons(ArpgObjectStruct arpg, String planetName) {

        ArpgArrayStruct seasonsArpg = ArpgUtility.validateArray(arpg, UniverseSetting.PLANET_KEY_SEASONS);
        ObjectArrayList<SeasonRangeStruct> seasons = new ObjectArrayList<>(seasonsArpg.size());

        if (seasonsArpg.isEmpty())
            throwException("Planet \"" + planetName + "\" must have at least one season");

        for (int i = 0; i < seasonsArpg.size(); i++)
            seasons.add(parseSeason(seasonsArpg.get(i).getAsObject(), planetName));

        return seasons;
    }

    private static SeasonRangeStruct parseSeason(ArpgObjectStruct seasonArpg, String planetName) {

        String seasonName = ArpgUtility.validateString(seasonArpg, UniverseSetting.SEASON_KEY_NAME);
        int startMonth = ArpgUtility.validateInt(seasonArpg, UniverseSetting.SEASON_KEY_START_MONTH);
        int startDayOfMonth = ArpgUtility.validateInt(seasonArpg, UniverseSetting.SEASON_KEY_START_DAY);
        float dayLength = ArpgUtility.validateFloat(seasonArpg, UniverseSetting.SEASON_KEY_DAY_LENGTH);

        if (startMonth < 0 || startDayOfMonth < 1 || dayLength < 0f || dayLength > 1f)
            throwException("Planet \"" + planetName + "\" season \"" + seasonName
                    + "\" needs a start month of 0 or more, a start day of 1 or more and a day length from 0 to 1");

        return new SeasonRangeStruct(seasonName, startMonth, startDayOfMonth, dayLength);
    }

    // Utility \\

    public static Vector3 parseColor(ArpgObjectStruct arpg, String key) {

        ArpgArrayStruct colorArpg = ArpgUtility.validateArray(arpg, key, EngineSetting.AXIS_COUNT);

        return new Vector3(
                colorArpg.get(EngineSetting.AXIS_X).getAsFloat(),
                colorArpg.get(EngineSetting.AXIS_Y).getAsFloat(),
                colorArpg.get(EngineSetting.AXIS_Z).getAsFloat());
    }

    private static void requirePositive(String planetName, String key, float value) {
        if (value <= 0f)
            throwException("Planet \"" + planetName + "\" " + key + " " + value
                    + " is out of range — must be greater than 0.0");
    }

    private static void requireFraction(String planetName, String key, float value) {
        if (value < 0f || value >= 1f)
            throwException("Planet \"" + planetName + "\" " + key + " " + value
                    + " is out of range — must be at least 0.0 and below 1.0");
    }

    private static void requireAtMost(String planetName, String key, int count, int limit) {
        if (count > limit)
            throwException("Planet \"" + planetName + "\" lists " + count + " " + key + " — at most " + limit
                    + " are drawn");
    }
}
