package editor.bootstrap.commandpipeline.commandmanager;

import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.commandpipeline.CommandSetting;
import editor.bootstrap.commandpipeline.command.DevTimeUnit;
import editor.bootstrap.commandpipeline.util.DevTimeUtility;
import engine.root.SystemPackage;

public class DevTimeSystem extends SystemPackage {

    /*
     * Moves the world's clock for testing. Driven by the command console's
     * time command, which advances one unit — the hour, minute, weekday, day,
     * month, season, year, age or moon — by a whole amount, forward or back,
     * keeping every smaller unit and carrying into every larger one, and by
     * its dawn, noon, dusk and midnight commands, which skip ahead to the next
     * time the sun stands there. The clock is shared by every window, so these
     * commands run in one Dev window only, which reports where it now stands.
     */

    // Internal
    private ClockManager clockManager;

    // Internal \\

    @Override
    protected void get() {
        this.clockManager = get(ClockManager.class);
    }

    // Management \\

    public void advanceTime(String unitName, String amountText) {

        WindowInstance windowInstance = context.getWindow();
        ClockHandle clockHandle = clockManager.getClockHandle();
        CalendarHandle calendarHandle = clockManager.getCalendarHandle();
        DevTimeUnit unit = DevTimeUnit.fromUnitName(unitName);

        if (unit == null) {
            errorLog(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_TIME_UNKNOWN_UNIT + unitName
                    + CommandSetting.COMMAND_MESSAGE_TIME_UNIT_HINT + DevTimeUtility.listUnitNames());
            return;
        }

        if (!DevTimeUtility.isAvailable(unit, clockManager.getClockHandle())) {
            errorLog(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_TIME_UNAVAILABLE + unit.getUnitName());
            return;
        }

        int amount;

        try {
            amount = Integer.parseInt(amountText);
        } catch (NumberFormatException e) {
            errorLog(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_TIME_INVALID + amountText);
            return;
        }

        if (amount == 0)
            return;

        moveClock(
                DevTimeUtility.resolveTargetDay(unit, amount, clockHandle, calendarHandle),
                DevTimeUtility.resolveTargetMinuteOfDay(unit, amount, clockHandle, calendarHandle));
    }

    public void skipToTimeOfDay(double rawTimeOfDay) {

        ClockHandle clockHandle = clockManager.getClockHandle();
        CalendarHandle calendarHandle = clockManager.getCalendarHandle();
        int minuteOfDay = DevTimeUtility.resolveMinuteOfDayAtRawTime(rawTimeOfDay, calendarHandle);
        int currentMinuteOfDay = DevTimeUtility.getMinuteOfDay(clockHandle, calendarHandle);

        if (minuteOfDay == currentMinuteOfDay)
            return;

        moveClock(
                clockHandle.getTotalDaysWithOffset() + (minuteOfDay < currentMinuteOfDay ? 1 : 0),
                minuteOfDay);
    }

    private void moveClock(long totalDaysWithOffset, int minuteOfDay) {

        WindowInstance windowInstance = context.getWindow();
        CalendarHandle calendarHandle = clockManager.getCalendarHandle();

        if (totalDaysWithOffset < 0) {
            errorLog(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_TIME_BEFORE_CALENDAR);
            return;
        }

        if (totalDaysWithOffset > DevTimeUtility.getLastDay(calendarHandle)) {
            errorLog(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_TIME_AFTER_CALENDAR
                    + DevTimeUtility.getMaximum(DevTimeUnit.AGE, clockManager.getClockHandle(), calendarHandle));
            return;
        }

        clockManager.moveClock(totalDaysWithOffset, minuteOfDay);
        log(windowInstance.getTitle() + CommandSetting.COMMAND_MESSAGE_TIME_MOVED
                + DevTimeUtility.describeClock(clockManager.getClockHandle(), calendarHandle));
    }
}
