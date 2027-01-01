package application.bootstrap.calendarpipeline.calendarmanager;

import java.io.File;

import application.bootstrap.calendarpipeline.CalendarSetting;
import application.bootstrap.calendarpipeline.calendar.CalendarAgeStruct;
import application.bootstrap.calendarpipeline.calendar.CalendarData;
import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.calendarpipeline.calendar.CalendarStartStruct;
import application.bootstrap.calendarpipeline.calendar.CalendarTimeStruct;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.Object2ByteOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CalendarBuilder extends BuilderPackage {

    /*
     * Parses calendar ARPG into a CalendarData/CalendarHandle: the day-of-week and month layout, this calendar's own
     * day/year shape, its ages in the order they began, its starting point, and its named seasons — each anchoring a
     * name to a start date and a day length. A season's climate and sky-color values are resolved separately, by name,
     * through SeasonManager. Bootstrap-only.
     */

    // Build \\

    CalendarHandle build(File file, String calendarName) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        ObjectArrayList<String> daysOfWeek = parseDaysOfWeek(arpg);
        ObjectArrayList<String> monthNames = new ObjectArrayList<>();
        Object2ByteOpenHashMap<String> monthDays = parseMonths(arpg, monthNames);
        int totalDaysInYear = calculateTotalDaysInYear(monthDays);

        CalendarTimeStruct calendarTimeStruct = parseTime(arpg, calendarName);
        ObjectArrayList<CalendarAgeStruct> calendarAgeStructs = parseAges(arpg, calendarName);
        CalendarStartStruct calendarStartStruct = parseStart(arpg, calendarName, monthNames, monthDays,
                calendarAgeStructs, calendarTimeStruct);

        CalendarData calendarData = new CalendarData(
                calendarName, daysOfWeek, monthNames, monthDays, totalDaysInYear,
                calendarAgeStructs, calendarStartStruct, calendarTimeStruct);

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
        float middayOffset = ArpgUtility.validateFloat(arpg, CalendarSetting.CALENDAR_KEY_MIDDAY_OFFSET);

        validateTime(calendarName, daysPerDay, hoursPerDay, minutesPerHour, middayOffset);

        return new CalendarTimeStruct(daysPerDay, hoursPerDay, minutesPerHour, middayOffset);
    }

    private ObjectArrayList<CalendarAgeStruct> parseAges(ArpgObjectStruct arpg, String calendarName) {

        ArpgArrayStruct ageArray = ArpgUtility.validateArray(arpg, CalendarSetting.CALENDAR_KEY_AGES);
        ObjectArrayList<CalendarAgeStruct> calendarAgeStructs = new ObjectArrayList<>(ageArray.size());
        int lastYear = -1;

        for (int i = 0; i < ageArray.size(); i++) {

            ArpgObjectStruct ageArpg = ageArray.get(i).getAsObject();
            int firstYear = ArpgUtility.validateInt(ageArpg, CalendarSetting.CALENDAR_KEY_BEGINS);

            if (firstYear <= lastYear)
                throwException("Calendar \"" + calendarName + "\" age " + (i + 1) + " begins in the year " + firstYear
                        + " — must be 0 or later, and after the age before it");

            lastYear = firstYear;
            calendarAgeStructs.add(new CalendarAgeStruct(
                    ArpgUtility.validateString(ageArpg, CalendarSetting.CALENDAR_KEY_NAME), firstYear));
        }

        return calendarAgeStructs;
    }

    private CalendarStartStruct parseStart(
            ArpgObjectStruct arpg,
            String calendarName,
            ObjectArrayList<String> monthNames,
            Object2ByteOpenHashMap<String> monthDays,
            ObjectArrayList<CalendarAgeStruct> calendarAgeStructs,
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

        validateStartAge(calendarName, year, age, calendarAgeStructs.size());
        validateStartDate(calendarName, month, dayOfMonth, monthNames, monthDays);
        validateStartTime(calendarName, hour, minute, calendarTimeStruct);

        return new CalendarStartStruct(year, age, month, dayOfMonth, hour, minute);
    }

    // Validation \\

    private void validateTime(
            String calendarName,
            int daysPerDay,
            int hoursPerDay,
            int minutesPerHour,
            float middayOffset) {

        validatePositive(calendarName, CalendarSetting.CALENDAR_KEY_DAYS_PER_DAY, daysPerDay);
        validatePositive(calendarName, CalendarSetting.CALENDAR_KEY_HOURS_PER_DAY, hoursPerDay);
        validatePositive(calendarName, CalendarSetting.CALENDAR_KEY_MINUTES_PER_HOUR, minutesPerHour);

        if (middayOffset < 0f || middayOffset >= 1f)
            throwException("Calendar \"" + calendarName + "\" middayOffset " + middayOffset +
                    " is out of range — must be at least 0.0 and below 1.0");
    }

    private void validatePositive(String calendarName, String field, int value) {
        if (value < 1)
            throwException("Calendar \"" + calendarName + "\" " + field + " " + value +
                    " is out of range — must be 1 or greater");
    }

    private void validateStartAge(String calendarName, int year, int age, int ageCount) {

        if (age < CalendarSetting.CALENDAR_AGE_NONE || age > ageCount)
            throwException("Calendar \"" + calendarName + "\" start.age " + age +
                    " is out of range — must be between 0 and " + ageCount);

        if (year < 0)
            throwException("Calendar \"" + calendarName + "\" start.year " + year +
                    " is out of range — must be 0 or greater");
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
