package application.bootstrap.coursepipeline.course;

import engine.root.DataPackage;

public class CourseData extends DataPackage {

    /*
     * Immutable course loaded from ARPG: what it is called, the skills and the trades it teaches, how far it can take
     * each of them, how much practice an hour of it is worth, and what a day of its term costs in silver.
     */

    // Identity
    private final String courseName;
    private final short courseID;
    private final int seed;
    private final String called;

    // Teaching
    private final short[] skillIDs;
    private final short[] tradeIDs;
    private final float limit;
    private final float practicePerHour;
    private final int tuitionPerDay;

    // Constructor \\

    public CourseData(
            String courseName,
            short courseID,
            int seed,
            String called,
            short[] skillIDs,
            short[] tradeIDs,
            float limit,
            float practicePerHour,
            int tuitionPerDay) {

        // Identity
        this.courseName = courseName;
        this.courseID = courseID;
        this.seed = seed;
        this.called = called;

        // Teaching
        this.skillIDs = skillIDs;
        this.tradeIDs = tradeIDs;
        this.limit = limit;
        this.practicePerHour = practicePerHour;
        this.tuitionPerDay = tuitionPerDay;
    }

    // Accessible \\

    public String getCourseName() {
        return courseName;
    }

    public short getCourseID() {
        return courseID;
    }

    public int getSeed() {
        return seed;
    }

    public String getCalled() {
        return called;
    }

    public short[] getSkillIDs() {
        return skillIDs;
    }

    public short[] getTradeIDs() {
        return tradeIDs;
    }

    public float getLimit() {
        return limit;
    }

    public float getPracticePerHour() {
        return practicePerHour;
    }

    public int getTuitionPerDay() {
        return tuitionPerDay;
    }
}
