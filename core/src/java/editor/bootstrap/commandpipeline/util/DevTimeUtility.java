package editor.bootstrap.commandpipeline.util;

import application.bootstrap.calendarpipeline.CalendarSetting;
import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.calendarpipeline.calendar.SeasonRangeStruct;
import application.bootstrap.calendarpipeline.clock.ClockHandle;
import editor.bootstrap.commandpipeline.CommandSetting;
import editor.bootstrap.commandpipeline.command.DevTimeUnit;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.PeriodUtility;

public class DevTimeUtility extends EngineUtility {

    /*
     * Stateless reads and moves of the shared clock for each unit the time
     * command advances, shared by the Dev window that runs it and the command
     * console's dials that send it. Each unit reads as a whole number in a
     * range that may depend on the date — the day runs to the current month's
     * length. Advancing a unit by an amount moves the clock as a real one
     * runs: every smaller unit stays as it is and every larger one carries,
     * so sixty minutes past the hour is the next hour and a month past the
     * last is the next year. A month keeps the day of the month, held to the
     * new month's length; a season lands on the first day of the season it
     * reaches; the weekday and the moon move the date a day at a time. The
     * clock reaches from the first day of the calendar's starting age to the
     * last day of the final age the editor allows.
     */

    // Availability \\

    public static boolean isAvailable(DevTimeUnit unit, CalendarHandle calendarHandle) {
        return switch (unit) {
            case SEASON -> !calendarHandle.getSeasons().isEmpty();
            case MOON -> calendarHandle.hasMoon();
            default -> true;
        };
    }

    // Range \\

    public static int getMinimum(DevTimeUnit unit, CalendarHandle calendarHandle) {
        return switch (unit) {
            case HOUR, MINUTE, YEAR -> 0;
            case WEEKDAY, DAY, MONTH, SEASON, MOON -> 1;
            case AGE -> calendarHandle.getStartAge();
        };
    }

    public static int getMaximum(DevTimeUnit unit, ClockHandle clockHandle, CalendarHandle calendarHandle) {
        return switch (unit) {
            case HOUR -> calendarHandle.getHoursPerDay() - 1;
            case MINUTE -> calendarHandle.getMinutesPerHour() - 1;
            case WEEKDAY -> calendarHandle.getDaysPerWeek();
            case DAY -> calendarHandle.getMonthDays(clockHandle.getCurrentMonth());
            case MONTH -> calendarHandle.getMonthCount();
            case SEASON -> calendarHandle.getSeasons().size();
            case YEAR -> calendarHandle.getYearsPerAge() - 1;
            case AGE -> calendarHandle.getStartAge() + CommandSetting.DEV_TIME_AGE_SPAN;
            case MOON -> calendarHandle.getLunarCycleDays();
        };
    }

    // Value \\

    public static int getValue(DevTimeUnit unit, ClockHandle clockHandle, CalendarHandle calendarHandle) {
        return switch (unit) {
            case HOUR -> clockHandle.getCurrentHour();
            case MINUTE -> clockHandle.getCurrentMinute();
            case WEEKDAY -> clockHandle.getCurrentDayOfWeek();
            case DAY -> clockHandle.getCurrentDayOfMonth();
            case MONTH -> clockHandle.getCurrentMonth() + 1;
            case SEASON -> resolveSeasonValue(clockHandle, calendarHandle);
            case YEAR -> clockHandle.getCurrentYear();
            case AGE -> clockHandle.getCurrentAge();
            case MOON -> resolveMoonValue(clockHandle, calendarHandle);
        };
    }

    public static int getMinuteOfDay(ClockHandle clockHandle, CalendarHandle calendarHandle) {
        return clockHandle.getCurrentHour() * calendarHandle.getMinutesPerHour() + clockHandle.getCurrentMinute();
    }

    private static int resolveSeasonValue(ClockHandle clockHandle, CalendarHandle calendarHandle) {

        String seasonName = clockHandle.getCurrentSeason();

        for (int i = 0; i < calendarHandle.getSeasons().size(); i++)
            if (calendarHandle.getSeasons().get(i).getName().equals(seasonName))
                return i + 1;

        return getMinimum(DevTimeUnit.SEASON, calendarHandle);
    }

    private static int resolveMoonValue(ClockHandle clockHandle, CalendarHandle calendarHandle) {

        int lunarCycleDays = calendarHandle.getLunarCycleDays();
        int offsetDays = (int) Math.floor(calendarHandle.getMoonPhaseOffset() * lunarCycleDays);

        return (int) Math.floorMod(clockHandle.getTotalDaysWithOffset() + offsetDays, (long) lunarCycleDays) + 1;
    }

    // Format \\

    public static String formatValue(DevTimeUnit unit, int value, CalendarHandle calendarHandle) {
        return switch (unit) {
            case MINUTE -> String.format(CommandSetting.DEV_TIME_MINUTE_FORMAT, value);
            case WEEKDAY -> calendarHandle.getDay(value - 1);
            case MONTH -> calendarHandle.getMonthName(value - 1);
            case SEASON -> calendarHandle.getSeasons().get(value - 1).getName();
            case MOON -> resolveMoonPhaseName(value, calendarHandle);
            default -> String.valueOf(value);
        };
    }

    private static String resolveMoonPhaseName(int value, CalendarHandle calendarHandle) {

        int phaseCount = CommandSetting.DEV_TIME_MOON_PHASES.length;
        int phase = Math.round((value - 1) * phaseCount / (float) calendarHandle.getLunarCycleDays()) % phaseCount;

        return CommandSetting.DEV_TIME_MOON_PHASES[phase];
    }

    public static String describeDate(int dayOfMonth, int month, int year, int age, CalendarHandle calendarHandle) {
        return new StringBuilder()
                .append(dayOfMonth)
                .append(CommandSetting.DEV_TIME_WORD_SEPARATOR)
                .append(formatValue(DevTimeUnit.MONTH, month + 1, calendarHandle))
                .append(CommandSetting.DEV_TIME_DATE_SEPARATOR)
                .append(CommandSetting.DEV_TIME_YEAR_PREFIX)
                .append(year)
                .append(CommandSetting.DEV_TIME_AGE_PREFIX)
                .append(age)
                .toString();
    }

    public static String describeClock(ClockHandle clockHandle, CalendarHandle calendarHandle) {

        StringBuilder stringBuilder = new StringBuilder()
                .append(formatValue(DevTimeUnit.HOUR, clockHandle.getCurrentHour(), calendarHandle))
                .append(CommandSetting.DEV_TIME_CLOCK_SEPARATOR)
                .append(formatValue(DevTimeUnit.MINUTE, clockHandle.getCurrentMinute(), calendarHandle))
                .append(CommandSetting.DEV_TIME_DATE_SEPARATOR)
                .append(formatValue(DevTimeUnit.WEEKDAY, clockHandle.getCurrentDayOfWeek(), calendarHandle))
                .append(CommandSetting.DEV_TIME_WORD_SEPARATOR)
                .append(clockHandle.getCurrentDayOfMonth())
                .append(CommandSetting.DEV_TIME_WORD_SEPARATOR)
                .append(formatValue(DevTimeUnit.MONTH, clockHandle.getCurrentMonth() + 1, calendarHandle));

        if (isAvailable(DevTimeUnit.SEASON, calendarHandle))
            stringBuilder.append(CommandSetting.DEV_TIME_DATE_SEPARATOR).append(clockHandle.getCurrentSeason());

        stringBuilder.append(CommandSetting.DEV_TIME_DATE_SEPARATOR)
                .append(CommandSetting.DEV_TIME_YEAR_PREFIX)
                .append(clockHandle.getCurrentYear())
                .append(CommandSetting.DEV_TIME_AGE_PREFIX)
                .append(clockHandle.getCurrentAge());

        if (isAvailable(DevTimeUnit.MOON, calendarHandle))
            stringBuilder.append(CommandSetting.DEV_TIME_DATE_SEPARATOR)
                    .append(
                    formatValue(DevTimeUnit.MOON, resolveMoonValue(clockHandle, calendarHandle), calendarHandle))
                    .append(CommandSetting.DEV_TIME_MOON_SUFFIX);

        return stringBuilder.toString();
    }

    // Target \\

    public static long resolveTargetDay(
            DevTimeUnit unit,
            long amount,
            ClockHandle clockHandle,
            CalendarHandle calendarHandle) {

        long day = clockHandle.getTotalDaysWithOffset();

        return switch (unit) {
            case HOUR, MINUTE -> Math.floorDiv(resolveTargetMinutes(unit, amount, clockHandle, calendarHandle),
                    resolveMinutesPerDay(calendarHandle));
            case WEEKDAY, DAY, MOON -> day + amount;
            case MONTH -> resolveMonthTarget(amount, clockHandle, calendarHandle);
            case SEASON -> resolveSeasonTarget(amount, clockHandle, calendarHandle);
            case YEAR -> day + amount * calendarHandle.getTotalDaysInYear();
            case AGE -> day + amount * resolveDaysPerAge(calendarHandle);
        };
    }

    public static int resolveTargetMinuteOfDay(
            DevTimeUnit unit,
            long amount,
            ClockHandle clockHandle,
            CalendarHandle calendarHandle) {
        return switch (unit) {
            case HOUR, MINUTE -> (int) Math.floorMod(resolveTargetMinutes(unit, amount, clockHandle, calendarHandle),
                    (long) resolveMinutesPerDay(calendarHandle));
            default -> getMinuteOfDay(clockHandle, calendarHandle);
        };
    }

    public static long getLastDay(CalendarHandle calendarHandle) {
        return (CommandSetting.DEV_TIME_AGE_SPAN + 1L) * resolveDaysPerAge(calendarHandle) - 1;
    }

    public static int resolveMinuteOfDayAtRawTime(double rawTimeOfDay, CalendarHandle calendarHandle) {

        int minutesPerDay = resolveMinutesPerDay(calendarHandle);
        double dayProgress = PeriodUtility.wrapFraction(
                rawTimeOfDay - CalendarSetting.CLOCK_NOON + calendarHandle.getMiddayOffset());

        return (int) (Math.round(dayProgress * minutesPerDay) % minutesPerDay);
    }

    private static long resolveTargetMinutes(
            DevTimeUnit unit,
            long amount,
            ClockHandle clockHandle,
            CalendarHandle calendarHandle) {

        long minutesPerUnit = unit == DevTimeUnit.HOUR ? calendarHandle.getMinutesPerHour() : 1;

        return clockHandle.getTotalDaysWithOffset() * resolveMinutesPerDay(calendarHandle)
                + getMinuteOfDay(clockHandle, calendarHandle)
                + amount * minutesPerUnit;
    }

    private static long resolveMonthTarget(long amount, ClockHandle clockHandle, CalendarHandle calendarHandle) {

        int monthCount = calendarHandle.getMonthCount();
        long totalMonths =
                resolveYearCount(clockHandle, calendarHandle) * monthCount + clockHandle.getCurrentMonth() + amount;
        int month = (int) Math.floorMod(totalMonths, (long) monthCount);
        int dayOfMonth = Math.min(clockHandle.getCurrentDayOfMonth(), calendarHandle.getMonthDays(month));

        return Math.floorDiv(totalMonths, monthCount) * calendarHandle.getTotalDaysInYear()
                + calendarHandle.getDayOfYearZeroIndexed(month, dayOfMonth);
    }

    private static long resolveSeasonTarget(long amount, ClockHandle clockHandle, CalendarHandle calendarHandle) {

        int seasonCount = calendarHandle.getSeasons().size();
        int season = resolveSeasonValue(clockHandle, calendarHandle) - 1;
        int dayOfYear =
                calendarHandle.getDayOfYearZeroIndexed(
                clockHandle.getCurrentMonth(), clockHandle.getCurrentDayOfMonth());
        long seasonYear = resolveYearCount(clockHandle, calendarHandle)
                - (resolveSeasonStart(calendarHandle.getSeasons().get(season), calendarHandle) > dayOfYear ? 1 : 0);
        long totalSeasons = season + amount;
        SeasonRangeStruct seasonRangeStruct =
                calendarHandle.getSeasons().get((int) Math.floorMod(totalSeasons, (long) seasonCount));

        return (seasonYear + Math.floorDiv(totalSeasons, seasonCount)) * calendarHandle.getTotalDaysInYear()
                + resolveSeasonStart(seasonRangeStruct, calendarHandle);
    }

    private static long resolveYearCount(ClockHandle clockHandle, CalendarHandle calendarHandle) {
        return Math.floorDiv(clockHandle.getTotalDaysWithOffset(), calendarHandle.getTotalDaysInYear());
    }

    private static long resolveDaysPerAge(CalendarHandle calendarHandle) {
        return (long) calendarHandle.getYearsPerAge() * calendarHandle.getTotalDaysInYear();
    }

    private static int resolveMinutesPerDay(CalendarHandle calendarHandle) {
        return calendarHandle.getHoursPerDay() * calendarHandle.getMinutesPerHour();
    }

    private static int resolveSeasonStart(SeasonRangeStruct seasonRangeStruct, CalendarHandle calendarHandle) {
        return calendarHandle.getDayOfYearZeroIndexed(
                seasonRangeStruct.getStartMonth(), seasonRangeStruct.getStartDayOfMonth());
    }

    // Units \\

    public static String listUnitNames() {

        StringBuilder stringBuilder = new StringBuilder();

        for (int i = 0; i < DevTimeUnit.VALUES.length; i++) {

            if (i > 0)
                stringBuilder.append(CommandSetting.COMMAND_MESSAGE_LIST_SEPARATOR);

            stringBuilder.append(DevTimeUnit.VALUES[i].getUnitName());
        }

        return stringBuilder.toString();
    }
}
