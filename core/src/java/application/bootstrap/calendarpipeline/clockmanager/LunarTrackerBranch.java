package application.bootstrap.calendarpipeline.clockmanager;

import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import application.bootstrap.universepipeline.planet.PlanetMoonStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.PeriodUtility;

class LunarTrackerBranch extends BranchPackage {

    /*
     * Places every moon of the planet in its orbit each frame from the
     * calendar date. The days counted from the calendar's first day, carried
     * to the current fraction of a day, drive three cycles of each moon at
     * once: its own cycle sets the phase, new at 0 and full at one half, and
     * how much of the face is lit; the nodal cycle swings it above and below
     * the sun's path by the orbit's inclination; and the distance cycle grows
     * and shrinks how large it looks. A full moon landing on a close pass
     * looks larger, and a new or full moon landing on the sun's path eclipses,
     * as a real moon does. A moon stands on the ecliptic its phase ahead of
     * the sun, lifted off it by that latitude, and is turned onto the
     * equatorial sphere by the planet's axial tilt, so it rides high and low
     * through its month and the sky lights its face from where the two stand.
     * A moon keeps one face to its planet, so it turns once in its own cycle
     * and the day on its ground is that long: midnight in the middle of that
     * face at new moon, noon at full.
     */

    // Lunar Tracker \\

    void advanceOrbits(double obliquity, ClockHandle clockHandle) {

        PlanetMoonStruct[] planetMoonStructs = clockHandle.getMoons();
        double days = clockHandle.getTotalDaysWithOffset() + clockHandle.getDayProgress();

        for (int i = 0; i < planetMoonStructs.length; i++)
            advanceOrbit(i, planetMoonStructs[i], days, obliquity, clockHandle);
    }

    private void advanceOrbit(
            int moon,
            PlanetMoonStruct planetMoonStruct,
            double days,
            double obliquity,
            ClockHandle clockHandle) {

        double phaseAngle = resolvePhase(planetMoonStruct, days) * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        double nodalAngle = days / planetMoonStruct.getNodalCycleDays() * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        double distanceAngle =
                days / planetMoonStruct.getDistanceCycleDays() * EngineSetting.FULL_TURN_RADIANS_DOUBLE;

        clockHandle.setLunarState(
                moon,
                (float) ((1.0 - Math.cos(phaseAngle)) * EngineSetting.HALF_DOUBLE),
                (float) (1.0 + planetMoonStruct.getSizeVariation() * Math.cos(distanceAngle)));

        CelestialUtility.resolveEquatorialPlace(
                clockHandle.getSolarLongitude() + phaseAngle,
                planetMoonStruct.getInclinationRadians() * Math.sin(nodalAngle),
                obliquity,
                clockHandle.getLunarPlace(moon));
    }

    double resolvePhase(PlanetMoonStruct planetMoonStruct, double days) {
        return PeriodUtility.wrapFraction(
                days / planetMoonStruct.getCycleDays() + planetMoonStruct.getPhaseOffset());
    }
}
