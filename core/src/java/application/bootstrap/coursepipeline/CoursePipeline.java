package application.bootstrap.coursepipeline;

import application.bootstrap.coursepipeline.coursemanager.CourseManager;
import engine.root.PipelinePackage;

public class CoursePipeline extends PipelinePackage {

    /*
     * Registers the course pipeline: what can be learned from a teacher. CourseManager owns every course, says which
     * of them a school teaches and takes a being through one. The pipeline is created after the shop pipeline, whose
     * money pays for a term, and ahead of the entity pipeline, whose people teach.
     */

    // Internal \\

    @Override
    protected void create() {
        create(CourseManager.class);
    }
}
