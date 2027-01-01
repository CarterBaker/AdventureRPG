package application.bootstrap.coursepipeline.coursemanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.coursepipeline.CourseSetting;
import application.bootstrap.coursepipeline.course.CourseHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.ProficiencyHandle;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CourseManager extends ManagerPackage {

    /*
     * Owns the course palette for the engine lifetime: everything a teacher can teach. Drives CourseLoader at
     * bootstrap. Which course each chair of a school teaches is worked out from the school's identity and the names of
     * the courses alone (resolveCourse()), no two chairs the same while there are courses enough. A being enrols for
     * what is left of a term, paid by the day, and keeps that as an honor of the course, the school and the term, so
     * nothing else is saved. attend() is time spent in class: practice of all the course teaches, up to its limit.
     */

    // Internal
    private ClockManager clockManager;
    private ProgressionManager progressionManager;
    private ShopManager shopManager;

    // Palette
    private Object2IntOpenHashMap<String> courseName2CourseID;
    private ObjectArrayList<CourseHandle> courseID2CourseHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.courseName2CourseID = RegistryUtility.createNameIndex();
        this.courseID2CourseHandle = RegistryUtility.createPalette();
        create(CourseLoader.class);
    }

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.shopManager = get(ShopManager.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerCourseName(String courseName) {
        return (short) RegistryUtility.registerID(
                courseName2CourseID, courseID2CourseHandle, courseName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addCourseHandle(CourseHandle courseHandle) {

        short courseID = courseHandle.getCourseID();

        if (courseID2CourseHandle.get(courseID) != null)
            throwException("Duplicate course name: '" + courseHandle.getCourseName()
                    + "' is declared more than once — every course name must be unique");

        courseID2CourseHandle.set(courseID, courseHandle);
    }

    // Chair \\

    public CourseHandle resolveCourse(long schoolIdentity, int chair) {

        int rank = Math.floorMod(chair, courseID2CourseHandle.size() - 1);

        for (int i = 1; i < courseID2CourseHandle.size(); i++)
            if (countBefore(schoolIdentity, courseID2CourseHandle.get(i)) == rank)
                return courseID2CourseHandle.get(i);

        return throwException("School " + schoolIdentity + " has no course for chair " + chair + ".");
    }

    private int countBefore(long schoolIdentity, CourseHandle courseHandle) {

        long standing = resolveStanding(schoolIdentity, courseHandle);
        int before = 0;

        for (int i = 1; i < courseID2CourseHandle.size(); i++)
            if (resolveStanding(schoolIdentity, courseID2CourseHandle.get(i)) < standing)
                before++;

        return before;
    }

    private static long resolveStanding(long schoolIdentity, CourseHandle courseHandle) {
        return IdentityUtility.fromMember(schoolIdentity, courseHandle.getSeed(), 0);
    }

    // Term \\

    public boolean isEnrolled(EntityInstance entityInstance, CourseHandle courseHandle, long schoolIdentity) {
        return entityInstance.getCareerHandle().hasHonor(resolveHonor(courseHandle, schoolIdentity));
    }

    public boolean enrol(EntityInstance entityInstance, CourseHandle courseHandle, long schoolIdentity) {

        int tuition = resolveTuition(courseHandle);

        if (isEnrolled(entityInstance, courseHandle, schoolIdentity)
                || shopManager.countMoney(entityInstance) < tuition)
            return false;

        shopManager.payMoney(entityInstance, tuition);
        entityInstance.getCareerHandle().addHonor(resolveHonor(courseHandle, schoolIdentity));

        return true;
    }

    public int resolveTuition(CourseHandle courseHandle) {
        return courseHandle.getTuitionPerDay() * resolveDaysLeft();
    }

    public int resolveDaysLeft() {
        return CourseSetting.COURSE_TERM_DAYS
                - (int) Math.floorMod(resolveToday(), (long) CourseSetting.COURSE_TERM_DAYS);
    }

    private long resolveHonor(CourseHandle courseHandle, long schoolIdentity) {
        return IdentityUtility.fromMember(
                schoolIdentity, courseHandle.getSeed(),
                1 + (int) Math.floorDiv(resolveToday(), (long) CourseSetting.COURSE_TERM_DAYS));
    }

    private long resolveToday() {
        return (long) Math.floor(clockManager.getCalendarDay());
    }

    // Class \\

    public boolean isMastered(EntityInstance entityInstance, CourseHandle courseHandle) {

        ProficiencyHandle proficiencyHandle = entityInstance.getProficiencyHandle();

        for (short skillID : courseHandle.getSkillIDs())
            if (proficiencyHandle.getSkill(skillID).getValue() < courseHandle.getLimit())
                return false;

        for (short tradeID : courseHandle.getTradeIDs())
            if (proficiencyHandle.getTrade(tradeID).getValue() < courseHandle.getLimit())
                return false;

        return true;
    }

    public void attend(EntityInstance entityInstance, CourseHandle courseHandle, float hours) {

        ProficiencyHandle proficiencyHandle = entityInstance.getProficiencyHandle();
        float practice = courseHandle.getPracticePerHour() * hours;

        for (short skillID : courseHandle.getSkillIDs())
            if (proficiencyHandle.getSkill(skillID).getValue() < courseHandle.getLimit())
                progressionManager.practiceSkill(entityInstance, skillID, practice);

        for (short tradeID : courseHandle.getTradeIDs())
            if (proficiencyHandle.getTrade(tradeID).getValue() < courseHandle.getLimit())
                progressionManager.practiceTrade(entityInstance, tradeID, practice);
    }
}
