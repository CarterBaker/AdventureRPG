package application.bootstrap.calendarpipeline.clockmanager;

import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.PeriodUtility;

class LunarTrackerBranch extends BranchPackage {

    /*
     * Places the moon in its orbit every frame from the calendar date. The
     * days counted from the calendar's first day, carried to the current
     * fraction of a day, drive three cycles at once: the lunar cycle sets the
     * phase, new at 0 and full at one half, and how much of the face is lit;
     * the nodal cycle swings the moon above and below the sun's path by the
     * orbit's inclination; and the distance cycle grows and shrinks how large
     * it looks. A full moon landing on a close pass looks larger, and a new or
     * full moon landing on the sun's path eclipses, as a real moon does. The
     * moon stands on the ecliptic its phase ahead of the sun, lifted off it
     * by that latitude, and is turned onto the equatorial sphere by the
     * world's axial tilt, so it rides high and low through the month as a
     * real moon does and the sky lights its face from where the two stand. A
     * calendar with no lunar cycle has no moon.
     */

    // Internal
    private CalendarHandle calendarHandle;
    private ClockHandle clockHandle;
    private double obliquity;

    // Assignment \\

    void assignData(CalendarHandle calendarHandle, ClockHandle clockHandle, double obliquity) {

        // Internal
        this.calendarHandle = calendarHandle;
        this.clockHandle = clockHandle;
        this.obliquity = obliquity;
    }

    // Lunar Tracker \\

    void advanceOrbit() {

        if (!calendarHandle.hasMoon()) {
            clearOrbit();
            return;
        }

        double days = clockHandle.getTotalDaysWithOffset() + clockHandle.getDayProgress();
        double phase = PeriodUtility.wrapFraction(
                days / calendarHandle.getLunarCycleDays() + calendarHandle.getMoonPhaseOffset());
        double nodalAngle = days / calendarHandle.getMoonNodalCycleDays() * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        double distanceAngle = days / calendarHandle.getMoonDistanceCycleDays()
                * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        double latitude = calendarHandle.getMoonInclinationRadians() * Math.sin(nodalAngle);

        clockHandle.setLunarPhase(phase);
        clockHandle.setLunarIllumination((float) ((1.0 - Math.cos(phase * EngineSetting.FULL_TURN_RADIANS_DOUBLE))
                * EngineSetting.HALF_DOUBLE));
        clockHandle.setLunarLatitude((float) latitude);
        clockHandle.setLunarSizeScale((float) (1.0 + calendarHandle.getMoonSizeVariation() * Math.cos(distanceAngle)));
        CelestialUtility.resolveEquatorialPlace(
                clockHandle.getSolarLongitude() + phase * EngineSetting.FULL_TURN_RADIANS_DOUBLE,
                latitude,
                obliquity,
                clockHandle.getLunarPlace());
    }

    private void clearOrbit() {

        clockHandle.setLunarPhase(0.0);
        clockHandle.setLunarIllumination(0f);
        clockHandle.setLunarLatitude(0f);
        clockHandle.setLunarSizeScale(0f);
        clockHandle.getLunarPlace().set(clockHandle.getSolarPlace());
    }
}
