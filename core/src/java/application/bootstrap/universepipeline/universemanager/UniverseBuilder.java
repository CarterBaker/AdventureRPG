package application.bootstrap.universepipeline.universemanager;

import java.io.File;

import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.universe.CometStruct;
import application.bootstrap.universepipeline.universe.StarSystemStruct;
import application.bootstrap.universepipeline.universe.UniverseData;
import application.bootstrap.universepipeline.universe.UniverseHandle;
import application.bootstrap.universepipeline.util.PlanetArpgUtility;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.vectors.Vector3Double;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class UniverseBuilder extends BuilderPackage {

    /*
     * Parses a universe ARPG file into a UniverseHandle: the name it goes by,
     * the calendar all its planets keep time by, the scale all of its
     * distances are shrunk to, the seed of its stars and ground, the seed of
     * its people's natures and doings, and its star systems, each a named star
     * with its place, size and temperature, the planets that circle it and its
     * comets. A planet circles exactly one star, so one listed twice is
     * rejected, and so are a star system with no planet, two in the same place
     * and a comet whose path is no ellipse.
     */

    // Build \\

    UniverseHandle build(File file, String universeName) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        String displayName = ArpgUtility.validateString(arpg, UniverseSetting.UNIVERSE_KEY_NAME);
        String calendarName = ArpgUtility.validateString(arpg, UniverseSetting.UNIVERSE_KEY_CALENDAR);
        float scale = ArpgUtility.validateFloat(arpg, UniverseSetting.UNIVERSE_KEY_SCALE);

        if (scale <= 0f)
            throwException("Universe \"" + universeName + "\" scale " + scale
                    + " is out of range — must be greater than 0.0");

        ArpgArrayStruct systemsArpg = ArpgUtility.validateArray(arpg, UniverseSetting.UNIVERSE_KEY_SYSTEMS);
        ObjectArrayList<StarSystemStruct> starSystemStructs = new ObjectArrayList<>();
        ObjectArrayList<String> planetNames = new ObjectArrayList<>();
        Object2ObjectOpenHashMap<String, StarSystemStruct> planetName2StarSystem = new Object2ObjectOpenHashMap<>();

        for (ArpgElementStruct systemArpg : systemsArpg)
            parseSystem(systemArpg.getAsObject(), universeName, starSystemStructs, planetNames, planetName2StarSystem);

        UniverseHandle universeHandle = create(UniverseHandle.class);

        universeHandle.constructor(new UniverseData(
                universeName,
                displayName,
                calendarName,
                scale,
                ArpgUtility.validateLong(arpg, UniverseSetting.UNIVERSE_KEY_WORLD_SEED),
                ArpgUtility.validateLong(arpg, UniverseSetting.UNIVERSE_KEY_PERSONALITY_SEED),
                starSystemStructs,
                planetNames,
                planetName2StarSystem));

        return universeHandle;
    }

    // Parse \\

    private void parseSystem(
            ArpgObjectStruct systemArpg,
            String universeName,
            ObjectArrayList<StarSystemStruct> starSystemStructs,
            ObjectArrayList<String> planetNames,
            Object2ObjectOpenHashMap<String, StarSystemStruct> planetName2StarSystem) {

        String systemName = ArpgUtility.validateString(systemArpg, UniverseSetting.UNIVERSE_KEY_NAME);
        float radius = ArpgUtility.validateFloat(systemArpg, UniverseSetting.STAR_KEY_RADIUS);
        float temperature = ArpgUtility.validateFloat(systemArpg, UniverseSetting.STAR_KEY_TEMPERATURE);

        if (radius <= 0f || temperature <= 0f)
            throwException("Universe \"" + universeName + "\" star \"" + systemName + "\" needs a radius and a"
                    + " temperature above 0.0");

        ArpgArrayStruct planetsArpg = ArpgUtility.validateArray(systemArpg, UniverseSetting.UNIVERSE_KEY_PLANETS);

        if (planetsArpg.size() == 0)
            throwException("Universe \"" + universeName + "\" star \"" + systemName + "\" has no planet — a star"
                    + " system needs one to arrive at");

        StarSystemStruct starSystemStruct = new StarSystemStruct(
                systemName,
                planetsArpg.get(0).getAsString(),
                parsePlace(systemArpg, universeName, systemName, starSystemStructs),
                radius,
                temperature,
                parseComets(systemArpg, universeName));

        starSystemStructs.add(starSystemStruct);

        for (ArpgElementStruct planetArpg : planetsArpg) {

            StarSystemStruct otherStarSystemStruct =
                    planetName2StarSystem.put(planetArpg.getAsString(), starSystemStruct);

            if (otherStarSystemStruct != null)
                throwException("Universe \"" + universeName + "\" lists planet \"" + planetArpg.getAsString()
                        + "\" round both \"" + otherStarSystemStruct.getSystemName() + "\" and \"" + systemName
                        + "\" — a planet circles one star");

            planetNames.add(planetArpg.getAsString());
        }
    }

    private Vector3Double parsePlace(
            ArpgObjectStruct systemArpg,
            String universeName,
            String systemName,
            ObjectArrayList<StarSystemStruct> starSystemStructs) {

        ArpgArrayStruct placeArpg = ArpgUtility.validateArray(
                systemArpg, UniverseSetting.STAR_KEY_PLACE, EngineSetting.AXIS_COUNT);
        Vector3Double place = new Vector3Double(
                placeArpg.get(EngineSetting.AXIS_X).getAsDouble(),
                placeArpg.get(EngineSetting.AXIS_Y).getAsDouble(),
                placeArpg.get(EngineSetting.AXIS_Z).getAsDouble());

        for (int i = 0; i < starSystemStructs.size(); i++)
            if (place.distance(starSystemStructs.get(i).getPlace())
                    < UniverseSetting.STAR_SYSTEM_LEAST_APART_LIGHT_YEARS)
                throwException("Universe \"" + universeName + "\" star \"" + systemName + "\" stands on top of \""
                        + starSystemStructs.get(i).getSystemName() + "\" — star systems keep at least "
                        + UniverseSetting.STAR_SYSTEM_LEAST_APART_LIGHT_YEARS + " light-years apart");

        return place;
    }

    private CometStruct[] parseComets(ArpgObjectStruct systemArpg, String universeName) {

        if (!systemArpg.has(UniverseSetting.UNIVERSE_KEY_COMETS))
            return new CometStruct[0];

        ArpgArrayStruct cometsArpg = ArpgUtility.validateArray(systemArpg, UniverseSetting.UNIVERSE_KEY_COMETS);

        if (cometsArpg.size() > UniverseSetting.SYSTEM_MAX_COMETS)
            throwException("Universe \"" + universeName + "\" lists " + cometsArpg.size()
                    + " comets round one star — at most " + UniverseSetting.SYSTEM_MAX_COMETS + " are drawn");

        CometStruct[] cometStructs = new CometStruct[cometsArpg.size()];

        for (int i = 0; i < cometStructs.length; i++)
            cometStructs[i] = parseComet(cometsArpg.get(i).getAsObject(), universeName);

        return cometStructs;
    }

    private CometStruct parseComet(ArpgObjectStruct cometArpg, String universeName) {

        String cometName = ArpgUtility.validateString(cometArpg, UniverseSetting.UNIVERSE_KEY_NAME);
        float periodYears = ArpgUtility.validateFloat(cometArpg, UniverseSetting.COMET_KEY_PERIOD_YEARS);
        float perihelion = ArpgUtility.validateFloat(cometArpg, UniverseSetting.COMET_KEY_PERIHELION);
        float brightness = ArpgUtility.validateFloat(cometArpg, UniverseSetting.COMET_KEY_BRIGHTNESS);
        float tailLength = ArpgUtility.validateFloat(cometArpg, UniverseSetting.COMET_KEY_TAIL_LENGTH);

        if (periodYears <= 0f || perihelion <= 0f || brightness <= 0f || tailLength <= 0f)
            throwException("Universe \"" + universeName + "\" comet \"" + cometName + "\" needs a period, a"
                    + " perihelion, a brightness and a tail length above 0.0");

        CometStruct cometStruct = new CometStruct(
                periodYears,
                perihelion,
                ArpgUtility.validateFloat(cometArpg, UniverseSetting.COMET_KEY_FIRST_RETURN),
                Math.toRadians(ArpgUtility.validateFloat(cometArpg, UniverseSetting.COMET_KEY_INCLINATION)),
                Math.toRadians(ArpgUtility.validateFloat(cometArpg, UniverseSetting.COMET_KEY_NODE)),
                Math.toRadians(ArpgUtility.validateFloat(cometArpg, UniverseSetting.COMET_KEY_PERIAPSIS)),
                brightness,
                tailLength,
                PlanetArpgUtility.parseColor(cometArpg, UniverseSetting.COMET_KEY_COLOR));

        if (cometStruct.getEccentricity() < 0.0)
            throwException("Universe \"" + universeName + "\" comet \"" + cometName + "\" cannot come round every "
                    + periodYears + " years and never nearer its star than " + perihelion
                    + " — a longer period or a nearer perihelion makes an ellipse");

        return cometStruct;
    }
}
