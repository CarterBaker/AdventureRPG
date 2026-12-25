package application.bootstrap.calendarpipeline.calendar;

import java.util.Arrays;

import application.bootstrap.weatherpipeline.WeatherSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.extras.PeriodUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SeasonCycleStruct extends StructPackage {

    /*
     * One planet's seasons laid over the calendar every planet shares: which
     * season holds each date, the keyframes a year blends through, and the
     * length of day each season's keyframe carries. A planet of one season
     * keeps it all year. A season starting on a date the calendar does not
     * have, or listed out of order, is refused.
     */

    // Seasons
    private final CalendarHandle calendarHandle;
    private final ObjectArrayList<SeasonRangeStruct> seasons;
    private final SeasonKeyframeStruct seasonKeyframeStruct;

    // Day Length Blend
    private final float[] seasonDayLengths;
    private final int[] dayLengthIndexScratch;
    private double lastDayLengthYearProgress;
    private float lastDayLength;

    // Constructor \\

    public SeasonCycleStruct(
            String planetName,
            ObjectArrayList<SeasonRangeStruct> seasons,
            CalendarHandle calendarHandle) {

        // Seasons
        this.calendarHandle = calendarHandle;
        this.seasons = seasons;
        validateSeasons(planetName);
        this.seasonKeyframeStruct = createSeasonKeyframes();

        // Day Length Blend
        this.seasonDayLengths = createSeasonDayLengths();
        this.dayLengthIndexScratch = new int[EngineSetting.RANGE_ENDS];
        this.lastDayLengthYearProgress = -1.0;
    }

    private void validateSeasons(String planetName) {

        int previousDayOfYear = EngineSetting.INDEX_NOT_FOUND;

        for (int i = 0; i < seasons.size(); i++) {

            SeasonRangeStruct seasonRangeStruct = seasons.get(i);
            int startMonth = seasonRangeStruct.getStartMonth();

            if (startMonth >= calendarHandle.getMonthCount()
                    || seasonRangeStruct.getStartDayOfMonth() > calendarHandle.getMonthDays(startMonth))
                throwException("Planet \"" + planetName + "\" season \"" + seasonRangeStruct.getName()
                        + "\" starts on a date calendar \"" + calendarHandle.getCalendarName() + "\" does not have");

            int dayOfYear = getStartDayOfYear(seasonRangeStruct);

            if (dayOfYear <= previousDayOfYear)
                throwException("Planet \"" + planetName + "\" season \"" + seasonRangeStruct.getName()
                        + "\" must start later in the year than the season listed before it");

            previousDayOfYear = dayOfYear;
        }
    }

    private SeasonKeyframeStruct createSeasonKeyframes() {

        int count = seasons.size();
        double[] startFractions = new double[count];

        for (int i = 0; i < count; i++)
            startFractions[i] = getStartDayOfYear(seasons.get(i)) / (double) calendarHandle.getTotalDaysInYear();

        double[] rawCenters = new double[count];

        for (int i = 0; i < count; i++) {
            double start = startFractions[i];
            double end = (i + 1 < count) ? startFractions[i + 1] : startFractions[0] + 1.0;

            rawCenters[i] = PeriodUtility.wrapFraction((start + end) * EngineSetting.HALF_DOUBLE);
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

        return new SeasonKeyframeStruct(sortedCenters, sortedOrder, count);
    }

    private float[] createSeasonDayLengths() {

        int[] order = seasonKeyframeStruct.getOrder();
        float[] dayLengths = new float[order.length];

        for (int i = 0; i < order.length; i++)
            dayLengths[i] = seasons.get(order[i]).getDayLength();

        return dayLengths;
    }

    // Season \\

    public String getSeasonNameForDate(int monthIndex, int dayOfMonth) {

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

    // Day Length \\

    public float getDayLengthForYearProgress(double yearProgress) {

        double wrapped = PeriodUtility.wrapFraction(yearProgress);

        if (lastDayLengthYearProgress >= 0.0
                && Math.abs(
                        wrappedDiff(wrapped,
                        lastDayLengthYearProgress)) < WeatherSetting.SEASON_BLEND_RECOMPUTE_EPSILON)
            return lastDayLength;

        double easedT = seasonKeyframeStruct.resolveEasedT(yearProgress, dayLengthIndexScratch);

        float prevLength = seasonDayLengths[dayLengthIndexScratch[0]];
        float nextLength = seasonDayLengths[dayLengthIndexScratch[1]];

        lastDayLength = prevLength + (nextLength - prevLength) * (float) easedT;
        lastDayLengthYearProgress = wrapped;

        return lastDayLength;
    }

    private double wrappedDiff(double a, double b) {

        double d = a - b;

        d = ((d + EngineSetting.HALF_DOUBLE) % 1.0 + 1.0) % 1.0 - EngineSetting.HALF_DOUBLE;

        return d;
    }

    // Accessible \\

    public ObjectArrayList<SeasonRangeStruct> getSeasons() {
        return seasons;
    }

    public SeasonKeyframeStruct getSeasonKeyframes() {
        return seasonKeyframeStruct;
    }

    public int getStartDayOfYear(SeasonRangeStruct seasonRangeStruct) {
        return calendarHandle.getDayOfYearZeroIndexed(
                seasonRangeStruct.getStartMonth(), seasonRangeStruct.getStartDayOfMonth());
    }
}
