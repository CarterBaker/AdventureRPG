package application.bootstrap.coursepipeline.coursemanager;

import java.io.File;

import application.bootstrap.coursepipeline.CourseSetting;
import application.bootstrap.coursepipeline.course.CourseData;
import application.bootstrap.coursepipeline.course.CourseHandle;
import application.bootstrap.progressionpipeline.skillmanager.SkillManager;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CourseBuilder extends BuilderPackage {

    /*
     * Parses course ARPG files and builds CourseHandle instances. Each file lists its courses under a "courses" array,
     * each named by its "name": what it is "called", the "skills" and the "trades" it teaches, the "limit" it can take
     * each of them to, the practice an hour of class is worth ("per_hour") and the silver a day of its term costs
     * ("tuition"). Bootstrap-only.
     */

    // Internal
    private CourseManager courseManager;
    private SkillManager skillManager;
    private TradeManager tradeManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.courseManager = get(CourseManager.class);
        this.skillManager = get(SkillManager.class);
        this.tradeManager = get(TradeManager.class);
    }

    // Build \\

    ObjectArrayList<CourseHandle> build(File arpgFile) {

        ArpgArrayStruct courseArray = ArpgUtility.validateArray(
                ArpgUtility.loadObject(arpgFile), CourseSetting.COURSE_KEY_COURSES);
        ObjectArrayList<CourseHandle> courses = new ObjectArrayList<>();

        for (int i = 0; i < courseArray.size(); i++)
            courses.add(parseCourse(courseArray.get(i).getAsObject()));

        return courses;
    }

    // Parse \\

    private CourseHandle parseCourse(ArpgObjectStruct courseArpg) {

        String courseName = ArpgUtility.validateString(courseArpg, CourseSetting.COURSE_KEY_NAME);
        short[] skillIDs = ProgressionArpgUtility.parseNames(
                courseArpg, CourseSetting.COURSE_KEY_SKILLS, skillManager::getSkillIDFromSkillName);
        short[] tradeIDs = ProgressionArpgUtility.parseNames(
                courseArpg, CourseSetting.COURSE_KEY_TRADES, tradeManager::getTradeIDFromTradeName);

        if (skillIDs.length + tradeIDs.length == 0)
            throwException("Course '" + courseName + "' teaches neither a skill nor a trade.");

        CourseHandle courseHandle = create(CourseHandle.class);

        courseHandle.constructor(new CourseData(
                courseName,
                courseManager.registerCourseName(courseName),
                RegistryUtility.toNameSeed(courseName),
                ArpgUtility.validateString(courseArpg, CourseSetting.COURSE_KEY_CALLED),
                skillIDs,
                tradeIDs,
                ArpgUtility.validateFloat(courseArpg, CourseSetting.COURSE_KEY_LIMIT),
                ArpgUtility.validateFloat(courseArpg, CourseSetting.COURSE_KEY_PER_HOUR),
                ArpgUtility.validateInt(courseArpg, CourseSetting.COURSE_KEY_TUITION)));

        return courseHandle;
    }
}
