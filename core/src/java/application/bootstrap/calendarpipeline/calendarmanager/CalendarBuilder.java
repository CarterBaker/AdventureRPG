package application.bootstrap.calendarpipeline.calendarmanager;

import java.io.File;

import application.bootstrap.calendarpipeline.CalendarSetting;
import application.bootstrap.calendarpipeline.calendar.CalendarData;
import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.calendarpipeline.calendar.CalendarMoonStruct;
import application.bootstrap.calendarpipeline.calendar.CalendarStarStruct;
import application.bootstrap.calendarpipeline.calendar.CalendarStartStruct;
import application.bootstrap.calendarpipeline.calendar.CalendarTimeStruct;
import application.bootstrap.calendarpipeline.calendar.SeasonRangeStruct;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.Object2ByteOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CalendarBuilder extends BuilderPackage {

    /*
     * Parses calendar ARPG into a CalendarData/CalendarHandle: the day-of-
     * week and month layout, this calendar's own day/year shape, its
     * starting point, the star its world orbits, the orbit of its moon, and
     * its named seasons — each anchoring a name to a start date and a day
     * length. A season's climate and sky-color
     * values are resolved separately, by name, through SeasonManager.
     * Bootstrap-only.
     */

    // Build \\

    CalendarHandle build(File file, String calendarName) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        ObjectArrayList<String> daysOfWeek = parseDaysOfWeek(arpg);
        ObjectArrayList<String> monthNames = new ObjectArrayList<>();
        Object2ByteOpenHashMap<String> monthDays = parseMonths(arpg, monthNames);
        int totalDaysInYear = calculateTotalDaysInYear(monthDays);

        CalendarTimeStruct calendarTimeStruct = parseTime(arpg, calendarName);
        CalendarStartStruct calendarStartStruct = parseStart(arpg, calendarName, monthNames, monthDays,
                calendarTimeStruct);
        CalendarStarStruct calendarStarStruct = parseStar(arpg, calendarName);
        CalendarMoonStruct calendarMoonStruct = parseMoon(arpg, calendarName);
        ObjectArrayList<SeasonRangeStruct> seasons = parseSeasons(arpg, calendarName, monthNames, monthDays);

        CalendarData calendarData = new CalendarData(
                calendarName, daysOfWeek, monthNames, monthDays, totalDaysInYear,
                calendarStartStruct, calendarTimeStruct, calendarStarStruct, calendarMoonStruct, seasons);

        CalendarHandle calendarHandle = create(CalendarHandle.class);

        calendarHandle.constructor(calendarData);

        return calendarHandle;
    }

    // Parsing \\

    private ObjectArrayList<String> parseDaysOfWeek(ArpgObjectStruct arpg) {

        if (!arpg.has(CalendarSetting.CALENDAR_KEY_DAYS_OF_WEEK))
            throwException("Calendar ARPG missing 'daysOfWeek' field");

        ArpgArrayStruct daysArray = arpg.getAsArray(CalendarSetting.CALENDAR_KEY_DAYS_OF_WEEK);
        ObjectArrayList<String> daysOfWeek = new ObjectArrayList<>(daysArray.size());

        for (ArpgElementStruct element : daysArray)
            daysOfWeek.add(element.getAsString());

        return daysOfWeek;
    }

    private Object2ByteOpenHashMap<String> parseMonths(
            ArpgObjectStruct arpg,
            ObjectArrayList<String> monthNames) {

        if (!arpg.has(CalendarSetting.CALENDAR_KEY_MONTHS))
            throwException("Calendar ARPG missing 'months' field");

        ArpgArrayStruct monthsArray = arpg.getAsArray(CalendarSetting.CALENDAR_KEY_MONTHS);
        Object2ByteOpenHashMap<String> monthDays = new Object2ByteOpenHashMap<>(monthsArray.size());

        for (ArpgElementStruct element : monthsArray) {

            ArpgObjectStruct monthObject = element.getAsObject();
            String name = monthObject.get(CalendarSetting.CALENDAR_KEY_NAME).getAsString();
            byte days = (byte) monthObject.get(CalendarSetting.CALENDAR_KEY_DAYS).getAsInt();

            monthNames.add(name);
            monthDays.put(name, days);
        }

        return monthDays;
    }

    private CalendarTimeStruct parseTime(ArpgObjectStruct arpg, String calendarName) {

        int daysPerDay = ArpgUtility.validateInt(arpg, CalendarSetting.CALENDAR_KEY_DAYS_PER_DAY);
        int hoursPerDay = ArpgUtility.validateInt(arpg, CalendarSetting.CALENDAR_KEY_HOURS_PER_DAY);
        int minutesPerHour = ArpgUtility.validateInt(arpg, CalendarSetting.CALENDAR_KEY_MINUTES_PER_HOUR);
        int lunarCycleDays = ArpgUtility.validateInt(arpg, CalendarSetting.CALENDAR_KEY_LUNAR_CYCLE_DAYS);
        float middayOffset = ArpgUtility.validateFloat(arpg, CalendarSetting.CALENDAR_KEY_MIDDAY_OFFSET);
        int yearsPerAge = ArpgUtility.validateInt(arpg, CalendarSetting.CALENDAR_KEY_YEARS_PER_AGE);

        validateTime(calendarName, daysPerDay, hoursPerDay, minutesPerHour, lunarCycleDays, middayOffset,
                yearsPerAge);

        return new CalendarTimeStruct(daysPerDay, hoursPerDay, minutesPerHour, lunarCycleDays, middayOffset,
                yearsPerAge);
    }

    private CalendarStartStruct parseStart(
            ArpgObjectStruct arpg,
            String calendarName,
            ObjectArrayList<String> monthNames,
            Object2ByteOpenHashMap<String> monthDays,
            CalendarTimeStruct calendarTimeStruct) {

        if (!arpg.has(CalendarSetting.CALENDAR_KEY_START))
            throwException("Calendar \"" + calendarName + "\" ARPG missing 'start' block");

        ArpgObjectStruct startObject = arpg.getAsObject(CalendarSetting.CALENDAR_KEY_START);

        int year = ArpgUtility.validateInt(startObject, CalendarSetting.CALENDAR_KEY_YEAR);
        int age = ArpgUtility.validateInt(startObject, CalendarSetting.CALENDAR_KEY_AGE);
        int month = ArpgUtility.validateInt(startObject, CalendarSetting.CALENDAR_KEY_MONTH);
        int dayOfMonth = ArpgUtility.validateInt(startObject, CalendarSetting.CALENDAR_KEY_DAY_OF_MONTH);
        int hour = ArpgUtility.validateInt(startObject, CalendarSetting.CALENDAR_KEY_HOUR);
        int minute = ArpgUtility.validateInt(startObject, CalendarSetting.CALENDAR_KEY_MINUTE);

        validateStartDate(calendarName, month, dayOfMonth, monthNames, monthDays);
        validateStartTime(calendarName, hour, minute, calendarTimeStruct);

        return new CalendarStartStruct(year, age, month, dayOfMonth, hour, minute);
    }

    private CalendarStarStruct parseStar(ArpgObjectStruct arpg, String calendarName) {

        ArpgObjectStruct starObject = ArpgUtility.validateObject(arpg, CalendarSetting.CALENDAR_KEY_STAR);

        float distance = ArpgUtility.validateFloat(starObject, CalendarSetting.CALENDAR_KEY_DISTANCE);
        float luminosity = ArpgUtility.validateFloat(starObject, CalendarSetting.CALENDAR_KEY_LUMINOSITY);
        float eccentricity = ArpgUtility.getFloat(starObject, CalendarSetting.CALENDAR_KEY_ECCENTRICITY,
                CalendarSetting.DEFAULT_STAR_ECCENTRICITY);
        float perihelion = ArpgUtility.getFloat(starObject, CalendarSetting.CALENDAR_KEY_PERIHELION,
                CalendarSetting.DEFAULT_STAR_PERIHELION);
        float equinox = ArpgUtility.getFloat(starObject, CalendarSetting.CALENDAR_KEY_EQUINOX,
                CalendarSetting.DEFAULT_STAR_EQUINOX);

        if (distance <= 0f)
            throwException("Calendar \"" + calendarName + "\" star.distance " + distance +
                    " is out of range — must be greater than 0.0");

        if (luminosity <= 0f)
            throwException("Calendar \"" + calendarName + "\" star.luminosity " + luminosity +
                    " is out of range — must be greater than 0.0");

        if (eccentricity < 0f || eccentricity >= 1f)
            throwException("Calendar \"" + calendarName + "\" star.eccentricity " + eccentricity +
                    " is out of range — must be at least 0.0 and below 1.0");

        if (perihelion < 0f || perihelion >= 1f)
            throwException("Calendar \"" + calendarName + "\" star.perihelion " + perihelion +
                    " is out of range — must be at least 0.0 and below 1.0");

        if (equinox < 0f || equinox >= 1f)
            throwException("Calendar \"" + calendarName + "\" star.equinox " + equinox +
                    " is out of range — must be at least 0.0 and below 1.0");

        return new CalendarStarStruct(distance, luminosity, eccentricity, perihelion, equinox);
    }

    private CalendarMoonStruct parseMoon(ArpgObjectStruct arpg, String calendarName) {

        ArpgObjectStruct moonObject = ArpgUtility.validateObject(arpg, CalendarSetting.CALENDAR_KEY_MOON);

        float phaseOffset = ArpgUtility.validateFloat(moonObject, CalendarSetting.CALENDAR_KEY_PHASE_OFFSET);
        float inclination = ArpgUtility.validateFloat(moonObject, CalendarSetting.CALENDAR_KEY_INCLINATION);
        float nodalCycleDays = ArpgUtility.validateFloat(moonObject, CalendarSetting.CALENDAR_KEY_NODAL_CYCLE_DAYS);
        float distanceCycleDays = ArpgUtility.validateFloat(moonObject,
                CalendarSetting.CALENDAR_KEY_DISTANCE_CYCLE_DAYS);
        float sizeVariation = ArpgUtility.validateFloat(moonObject, CalendarSetting.CALENDAR_KEY_SIZE_VARIATION);
        float distance = ArpgUtility.getFloat(moonObject, CalendarSetting.CALENDAR_KEY_DISTANCE,
                CalendarSetting.DEFAULT_MOON_DISTANCE);
        float radius = ArpgUtility.getFloat(moonObject, CalendarSetting.CALENDAR_KEY_RADIUS,
                CalendarSetting.DEFAULT_MOON_RADIUS);

        if (phaseOffset < 0f || phaseOffset >= 1f)
            throwException("Calendar \"" + calendarName + "\" moon.phaseOffset " + phaseOffset +
                    " is out of range — must be at least 0.0 and below 1.0");

        if (inclination < 0f || inclination > CalendarSetting.MOON_MAX_INCLINATION_DEGREES)
            throwException("Calendar \"" + calendarName + "\" moon.inclination " + inclination +
                    " is out of range — must be between 0.0 and " + CalendarSetting.MOON_MAX_INCLINATION_DEGREES);

        if (nodalCycleDays <= 0f)
            throwException("Calendar \"" + calendarName + "\" moon.nodalCycleDays " + nodalCycleDays +
                    " is out of range — must be greater than 0.0");

        if (distanceCycleDays <= 0f)
            throwException("Calendar \"" + calendarName + "\" moon.distanceCycleDays " + distanceCycleDays +
                    " is out of range — must be greater than 0.0");

        if (sizeVariation < 0f || sizeVariation >= 1f)
            throwException("Calendar \"" + calendarName + "\" moon.sizeVariation " + sizeVariation +
                    " is out of range — must be at least 0.0 and below 1.0");

        if (radius <= 0f)
            throwException("Calendar \"" + calendarName + "\" moon.radius " + radius +
                    " is out of range — must be greater than 0.0");

        if (distance <= 1f + radius)
            throwException("Calendar \"" + calendarName + "\" moon.distance " + distance +
                    " is out of range — the moon must clear the world, above 1.0 plus its radius");

        return new CalendarMoonStruct(
                phaseOffset, inclination, nodalCycleDays, distanceCycleDays, sizeVariation, distance, radius);
    }

    private ObjectArrayList<SeasonRangeStruct> parseSeasons(
            ArpgObjectStruct arpg,
            String calendarName,
            ObjectArrayList<String> monthNames,
            Object2ByteOpenHashMap<String> monthDays) {

        ArpgArrayStruct seasonsArray = ArpgUtility.validateArray(arpg, CalendarSetting.CALENDAR_KEY_SEASONS);

        if (seasonsArray.isEmpty())
            throwException("Calendar \"" + calendarName + "\" 'seasons' array must define at least one season");

        ObjectArrayList<SeasonRangeStruct> seasons = new ObjectArrayList<>(seasonsArray.size());
        int lastStartMonth = -1;
        int lastStartDay = -1;

        for (ArpgElementStruct element : seasonsArray) {

            ArpgObjectStruct seasonObject = element.getAsObject();
            String name = ArpgUtility.validateString(seasonObject, CalendarSetting.CALENDAR_KEY_NAME);
            int startMonth = ArpgUtility.validateInt(seasonObject, CalendarSetting.CALENDAR_KEY_START_MONTH);
            int startDayOfMonth = ArpgUtility.getInt(seasonObject, CalendarSetting.CALENDAR_KEY_START_DAY_OF_MONTH, 1);
            float dayLength = ArpgUtility.validateFloat(seasonObject, CalendarSetting.CALENDAR_KEY_DAY_LENGTH);

            if (startMonth < 0 || startMonth >= monthNames.size())
                throwException("Calendar \"" + calendarName + "\" season \"" + name + "\" startMonth " + startMonth +
                        " is out of range — must be between 0 and " + (monthNames.size() - 1));

            byte daysInStartMonth = monthDays.getByte(monthNames.get(startMonth));

            if (startDayOfMonth < 1 || startDayOfMonth > daysInStartMonth)
                throwException("Calendar \"" + calendarName + "\" season \"" + name + "\" startDayOfMonth " +
                        startDayOfMonth + " is out of range for month \"" + monthNames.get(startMonth) +
                        "\" (" + daysInStartMonth + " days)");

            if (dayLength < 0f || dayLength > 1f)
                throwException("Calendar \"" + calendarName + "\" season \"" + name + "\" dayLength " +
                        dayLength + " is out of range — must be between 0.0 and 1.0");

            boolean isAfterPrevious = startMonth > lastStartMonth
                    || (startMonth == lastStartMonth && startDayOfMonth > lastStartDay);

            if (!isAfterPrevious)
                throwException("Calendar \"" + calendarName + "\" season \"" + name +
                        "\" must start later in the year than the previous season — seasons must be listed in order");

            lastStartMonth = startMonth;
            lastStartDay = startDayOfMonth;

            seasons.add(new SeasonRangeStruct(name, startMonth, startDayOfMonth, dayLength));
        }

        return seasons;
    }

    // Validation \\

    private void validateTime(
            String calendarName,
            int daysPerDay,
            int hoursPerDay,
            int minutesPerHour,
            int lunarCycleDays,
            float middayOffset,
            int yearsPerAge) {

        validatePositive(calendarName, CalendarSetting.CALENDAR_KEY_DAYS_PER_DAY, daysPerDay);
        validatePositive(calendarName, CalendarSetting.CALENDAR_KEY_HOURS_PER_DAY, hoursPerDay);
        validatePositive(calendarName, CalendarSetting.CALENDAR_KEY_MINUTES_PER_HOUR, minutesPerHour);
        validatePositive(calendarName, CalendarSetting.CALENDAR_KEY_YEARS_PER_AGE, yearsPerAge);

        if (lunarCycleDays < 0)
            throwException("Calendar \"" + calendarName + "\" lunarCycleDays " + lunarCycleDays +
                    " is out of range — must be 0 or greater");

        if (middayOffset < 0f || middayOffset >= 1f)
            throwException("Calendar \"" + calendarName + "\" middayOffset " + middayOffset +
                    " is out of range — must be at least 0.0 and below 1.0");
    }

    private void validatePositive(String calendarName, String field, int value) {
        if (value < 1)
            throwException("Calendar \"" + calendarName + "\" " + field + " " + value +
                    " is out of range — must be 1 or greater");
    }

    private void validateStartDate(
            String calendarName,
            int month,
            int dayOfMonth,
            ObjectArrayList<String> monthNames,
            Object2ByteOpenHashMap<String> monthDays) {

        int monthCount = monthNames.size();

        if (month < 0 || month >= monthCount)
            throwException("Calendar \"" + calendarName + "\" start.month " + month +
                    " is out of range — must be between 0 and " + (monthCount - 1));

        byte daysInStartMonth = monthDays.getByte(monthNames.get(month));

        if (dayOfMonth < 1 || dayOfMonth > daysInStartMonth)
            throwException("Calendar \"" + calendarName + "\" start.dayOfMonth " + dayOfMonth +
                    " is out of range for month \"" + monthNames.get(month) +
                    "\" (" + daysInStartMonth + " days)");
    }

    private void validateStartTime(String calendarName, int hour, int minute, CalendarTimeStruct calendarTimeStruct) {

        if (hour < 0 || hour >= calendarTimeStruct.getHoursPerDay())
            throwException("Calendar \"" + calendarName + "\" start.hour " + hour +
                    " is out of range — must be between 0 and " + (calendarTimeStruct.getHoursPerDay() - 1));

        if (minute < 0 || minute >= calendarTimeStruct.getMinutesPerHour())
            throwException("Calendar \"" + calendarName + "\" start.minute " + minute +
                    " is out of range — must be between 0 and " + (calendarTimeStruct.getMinutesPerHour() - 1));
    }

    // Calculations \\

    private int calculateTotalDaysInYear(Object2ByteOpenHashMap<String> monthDays) {

        int total = 0;

        for (byte days : monthDays.values())
            total += days;

        return total;
    }
}