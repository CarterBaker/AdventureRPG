package application.bootstrap.calendarpipeline.clockmanager;

import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.calendarpipeline.clock.ClockHandle;
import engine.root.BranchPackage;

class YearTrackerBranch extends BranchPackage {

    /*
     * Detects year and age rollovers from total days with offset.
     * totalDaysWithOffset already measures elapsed days from the calendar's
     * first year, so dividing by totalDaysInYear yields the calendar year
     * directly — no additional startYear term is added on top. The year kept
     * is the one people count, from the year the current age began in.
     */

    // Internal
    private CalendarHandle calendarHandle;
    private ClockHandle clockHandle;

    // Tracking
    private int lastYear;

    // Internal \\

    @Override
    protected void create() {
        this.lastYear = -1;
    }

    // Assignment \\

    void assignData(CalendarHandle calendarHandle, ClockHandle clockHandle) {

        // Internal
        this.calendarHandle = calendarHandle;
        this.clockHandle = clockHandle;

        resetTracking();
    }

    void resetTracking() {
        this.lastYear = -1;
    }

    // Year Tracker \\

    void advanceTime() {

        int calendarYear =
                (int) Math.floorDiv(clockHandle.getTotalDaysWithOffset(), (long) calendarHandle.getTotalDaysInYear());

        if (lastYear == calendarYear)
            return;

        int age = calendarHandle.getAgeOfYear(calendarYear);

        this.lastYear = calendarYear;
        clockHandle.setCurrentYear(calendarYear - calendarHandle.getFirstYearOfAge(age));
        clockHandle.setCurrentAge(age);
    }
}
