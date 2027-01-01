package application.bootstrap.coursepipeline.course;

import engine.root.HandlePackage;

public class CourseHandle extends HandlePackage {

    /*
     * Runtime reference to a loaded course, delegating to its CourseData.
     */

    // Internal
    private CourseData courseData;

    // Constructor \\

    public void constructor(CourseData courseData) {
        this.courseData = courseData;
    }

    // Accessible \\

    public String getCourseName() {
        return courseData.getCourseName();
    }

    public short getCourseID() {
        return courseData.getCourseID();
    }

    public int getSeed() {
        return courseData.getSeed();
    }

    public String getCalled() {
        return courseData.getCalled();
    }

    public short[] getSkillIDs() {
        return courseData.getSkillIDs();
    }

    public short[] getTradeIDs() {
        return courseData.getTradeIDs();
    }

    public float getLimit() {
        return courseData.getLimit();
    }

    public float getPracticePerHour() {
        return courseData.getPracticePerHour();
    }

    public int getTuitionPerDay() {
        return courseData.getTuitionPerDay();
    }
}
