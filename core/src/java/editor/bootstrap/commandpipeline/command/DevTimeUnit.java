package editor.bootstrap.commandpipeline.command;

import editor.bootstrap.commandpipeline.CommandSetting;

public enum DevTimeUnit {

    /*
     * Every part of the clock the time command can advance, in the order the
     * command console lays out its dials. Each knows the word typed for it,
     * the title its dial shows, the group its dial sits in, and whether it
     * runs in a circle — a cyclic unit's needle goes once around its dial,
     * while the year's and the age's needles turn a fixed number of steps per
     * turn.
     */

    HOUR(
            CommandSetting.DEV_TIME_UNIT_HOUR,
            CommandSetting.DEV_TIME_TITLE_HOUR,
            CommandSetting.DEV_TIME_GROUP_TIME_OF_DAY,
            true),
    MINUTE(
            CommandSetting.DEV_TIME_UNIT_MINUTE,
            CommandSetting.DEV_TIME_TITLE_MINUTE,
            CommandSetting.DEV_TIME_GROUP_TIME_OF_DAY,
            true),
    WEEKDAY(
            CommandSetting.DEV_TIME_UNIT_WEEKDAY,
            CommandSetting.DEV_TIME_TITLE_WEEKDAY,
            CommandSetting.DEV_TIME_GROUP_CALENDAR,
            true),
    DAY(
            CommandSetting.DEV_TIME_UNIT_DAY,
            CommandSetting.DEV_TIME_TITLE_DAY,
            CommandSetting.DEV_TIME_GROUP_CALENDAR,
            true),
    MONTH(
            CommandSetting.DEV_TIME_UNIT_MONTH,
            CommandSetting.DEV_TIME_TITLE_MONTH,
            CommandSetting.DEV_TIME_GROUP_CALENDAR,
            true),
    SEASON(
            CommandSetting.DEV_TIME_UNIT_SEASON,
            CommandSetting.DEV_TIME_TITLE_SEASON,
            CommandSetting.DEV_TIME_GROUP_CALENDAR,
            true),
    YEAR(
            CommandSetting.DEV_TIME_UNIT_YEAR,
            CommandSetting.DEV_TIME_TITLE_YEAR,
            CommandSetting.DEV_TIME_GROUP_YEARS,
            false),
    AGE(
            CommandSetting.DEV_TIME_UNIT_AGE,
            CommandSetting.DEV_TIME_TITLE_AGE,
            CommandSetting.DEV_TIME_GROUP_YEARS,
            false),
    MOON(
            CommandSetting.DEV_TIME_UNIT_MOON,
            CommandSetting.DEV_TIME_TITLE_MOON,
            CommandSetting.DEV_TIME_GROUP_MOON,
            true);

    // Values
    public static final DevTimeUnit[] VALUES = values();

    // Internal
    private final String unitName;
    private final String title;
    private final String groupTitle;
    private final boolean cyclic;

    // Constructor \\

    DevTimeUnit(String unitName, String title, String groupTitle, boolean cyclic) {

        this.unitName = unitName;
        this.title = title;
        this.groupTitle = groupTitle;
        this.cyclic = cyclic;
    }

    // Lookup \\

    public static DevTimeUnit fromUnitName(String unitName) {

        for (int i = 0; i < VALUES.length; i++)
            if (VALUES[i].unitName.equalsIgnoreCase(unitName))
                return VALUES[i];

        return null;
    }

    // Accessible \\

    public String getUnitName() {
        return unitName;
    }

    public String getTitle() {
        return title;
    }

    public String getGroupTitle() {
        return groupTitle;
    }

    public boolean isCyclic() {
        return cyclic;
    }
}
