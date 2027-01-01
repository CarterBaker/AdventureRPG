package application.bootstrap.coursepipeline.coursemanager;

import java.io.File;

import application.bootstrap.coursepipeline.course.CourseHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CourseLoader extends LoaderPackage {

    /*
     * Scans the course ARPG directory and loads every course into CourseManager at bootstrap.
     */

    // Internal
    private File root;
    private CourseManager courseManager;
    private CourseBuilder courseBuilder;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.COURSE_PATH);

        FileUtility.verifyDirectory(root, "Course directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    @Override
    protected void create() {
        this.courseBuilder = create(CourseBuilder.class);
    }

    @Override
    protected void get() {
        this.courseManager = get(CourseManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<CourseHandle> courses = courseBuilder.build(file);

        for (int i = 0; i < courses.size(); i++)
            courseManager.addCourseHandle(courses.get(i));
    }
}
