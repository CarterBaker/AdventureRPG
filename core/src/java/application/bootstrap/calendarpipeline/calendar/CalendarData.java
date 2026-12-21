package application.bootstrap.calendarpipeline.calendar;

import java.util.Arrays;

import application.bootstrap.calendarpipeline.CalendarSetting;
import application.bootstrap.weatherpipeline.WeatherSetting;
import engine.root.DataPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.Object2ByteOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CalendarData extends DataPackage {

    /*
     * Immutable calendar definition loaded from ARPG. Holds the day and
     * month layout for one named calendar, the exact starting point in the
     * calendar's own units of time, the shape of its day and year, the star
     * its world orbits, the orbit of its moon, and the named seasons that
     * divide its year. Owned by CalendarHandle for the engine lifetime.
     * Also resolves the calendar's own day-length curve — derived directly
     * from its seasons' keyframes — so anything needing day length reads it
     * straight from here.
     */

    // Internal
    private final String calendarName;
    private final ObjectArrayList<String> daysOfWeek;
    private final ObjectArrayList<String> monthNames;
    private final Object2ByteOpenHashMap<String> monthDays;

    // Calculated
    private final int totalDaysInYear;

    // Starting Point
    private final CalendarStartStruct calendarStartStruct;

    // Time Structure
    private final CalendarTimeStruct calendarTimeStruct;

    // Star
    private final CalendarStarStruct calendarStarStruct;

    // Moon
    private final CalendarMoonStruct calendarMoonStruct;

    // Seasons
    private final ObjectArrayList<SeasonRangeStruct> seasons;
    private SeasonKeyframeStruct keyframesSeasonKeyframeStruct;

    // Day Length Blend
    private float[] seasonDayLengths;
    private final int[] dayLengthIndexScratch;
    private double lastDayLengthYearProgress;
    private float lastDayLength;

    // Constructor \\

    public CalendarData(
            String calendarName,
            ObjectArrayList<String> daysOfWeek,
            ObjectArrayList<String> monthNames,
            Object2ByteOpenHashMap<String> monthDays,
            int totalDaysInYear,
            CalendarStartStruct calendarStartStruct,
            CalendarTimeStruct calendarTimeStruct,
            CalendarStarStruct calendarStarStruct,
            CalendarMoonStruct calendarMoonStruct,
            ObjectArrayList<SeasonRangeStruct> seasons) {

        // Day Length Blend
        this.dayLengthIndexScratch = new int[EngineSetting.RANGE_ENDS];
        this.lastDayLengthYearProgress = -1.0;

        // Internal
        this.calendarName = calendarName;
        this.daysOfWeek = daysOfWeek;
        this.monthNames = monthNames;
        this.monthDays = monthDays;

        // Calculated
        this.totalDaysInYear = totalDaysInYear;

        // Starting Point
        this.calendarStartStruct = calendarStartStruct;

        // Time Structure
        this.calendarTimeStruct = calendarTimeStruct;

        // Star
        this.calendarStarStruct = calendarStarStruct;

        // Moon
        this.calendarMoonStruct = calendarMoonStruct;

        // Seasons
        this.seasons = seasons;
    }

    // Season Resolution \\

    public String getSeasonNameForDate(int monthIndex, int dayOfMonth) {

        if (seasons.isEmpty())
            return null;

        String result = seasons.get(seasons.size() - 1).getName();

        for (int i = 0; i < seasons.size(); i++) {

            SeasonRangeStruct seasonRangeStruct = seasons.get(i);

            if (isAtOrAfterStart(monthIndex, dayOfMonth, seasonRangeStruct))
                result = seasonRangeStruct.getName();
            else
                break;
        }

        return result;
    }

    private boolean isAtOrAfterStart(int monthIndex, int dayOfMonth, SeasonRangeStruct seasonRangeStruct) {

        if (monthIndex != seasonRangeStruct.getStartMonth())
            return monthIndex > seasonRangeStruct.getStartMonth();

        return dayOfMonth >= seasonRangeStruct.getStartDayOfMonth();
    }

    // Season Keyframes \\

    public SeasonKeyframeStruct getSeasonKeyframes() {

        if (keyframesSeasonKeyframeStruct != null)
            return keyframesSeasonKeyframeStruct;

        int count = seasons.size();
        double[] startFractions = new double[count];

        for (int i = 0; i < count; i++) {
            SeasonRangeStruct seasonRangeStruct = seasons.get(i);
            int dayOfYear = getDayOfYearZeroIndexed(seasonRangeStruct.getStartMonth(),
                    seasonRangeStruct.getStartDayOfMonth());

            startFractions[i] = dayOfYear / (double) totalDaysInYear;
        }

        double[] rawCenters = new double[count];

        for (int i = 0; i < count; i++) {
            double calendarStartStruct = startFractions[i];
            double end = (i + 1 < count) ? startFractions[i + 1] : startFractions[0] + 1.0;

            rawCenters[i] = wrapFraction((calendarStartStruct + end) * EngineSetting.HALF_DOUBLE);
        }

        Integer[] order = new Integer[count];

        for (int i = 0; i < count; i++)
            order[i] = i;

        Arrays.sort(order, (a, b) -> Double.compare(rawCenters[a], rawCenters[b]));

        double[] sortedCenters = new double[count];
        int[] sortedOrder = new int[count];

        for (int i = 0; i < count; i++) {
            sortedOrder[i] = order[i];
            sortedCenters[i] = rawCenters[order[i]];
        }

        this.keyframesSeasonKeyframeStruct = new SeasonKeyframeStruct(sortedCenters, sortedOrder, count);

        return keyframesSeasonKeyframeStruct;
    }

    public int getDayOfYearZeroIndexed(int month, int dayOfMonth) {

        int dayOfYear = 0;

        for (int i = 0; i < month; i++)
            dayOfYear += monthDays.getByte(monthNames.get(i));

        dayOfYear += dayOfMonth - 1;

        return dayOfYear;
    }

    // Day Length \\

    public float getDayLengthForYearProgress(double yearProgress) {

        float[] dayLengths = getSeasonDayLengths();

        if (dayLengths.length == 0)
            return CalendarSetting.CALENDAR_DEFAULT_DAY_LENGTH;

        if (dayLengths.length == 1)
            return dayLengths[0];

        double wrapped = wrapFraction(yearProgress);

        if (lastDayLengthYearProgress >= 0.0
                && Math.abs(
                        wrappedDiff(wrapped,
                        lastDayLengthYearProgress)) < WeatherSetting.SEASON_BLEND_RECOMPUTE_EPSILON)
            return lastDayLength;

        double easedT = getSeasonKeyframes().resolveEasedT(yearProgress, dayLengthIndexScratch);

        float prevLength = dayLengths[dayLengthIndexScratch[0]];
        float nextLength = dayLengths[dayLengthIndexScratch[1]];

        lastDayLength = prevLength + (nextLength - prevLength) * (float) easedT;
        lastDayLengthYearProgress = wrapped;

        return lastDayLength;
    }

    private float[] getSeasonDayLengths() {

        if (seasonDayLengths != null)
            return seasonDayLengths;

        SeasonKeyframeStruct seasonKeyframeStruct = getSeasonKeyframes();
        int[] order = seasonKeyframeStruct.getOrder();
        int count = seasonKeyframeStruct.getCount();

        seasonDayLengths = new float[count];

        for (int i = 0; i < count; i++)
            seasonDayLengths[i] = seasons.get(order[i]).getDayLength();

        return seasonDayLengths;
    }

    private double wrapFraction(double value) {

        double wrapped = value % 1.0;

        if (wrapped < 0)
            wrapped += 1.0;

        return wrapped;
    }

    private double wrappedDiff(double a, double b) {

        double d = a - b;

        d = ((d + EngineSetting.HALF_DOUBLE) % 1.0 + 1.0) % 1.0 - EngineSetting.HALF_DOUBLE;

        return d;
    }

    // Accessible \\

    public String getCalendarName() {
        return calendarName;
    }

    public ObjectArrayList<String> getDaysOfWeek() {
        return daysOfWeek;
    }

    public ObjectArrayList<String> getMonthNames() {
        return monthNames;
    }

    public Object2ByteOpenHashMap<String> getMonthDays() {
        return monthDays;
    }

    public int getTotalDaysInYear() {
        return totalDaysInYear;
    }

    public CalendarStartStruct getStart() {
        return calendarStartStruct;
    }

    public CalendarTimeStruct getTime() {
        return calendarTimeStruct;
    }

    public CalendarStarStruct getStar() {
        return calendarStarStruct;
    }

    public CalendarMoonStruct getMoon() {
        return calendarMoonStruct;
    }

    public ObjectArrayList<SeasonRangeStruct> getSeasons() {
        return seasons;
    }
}