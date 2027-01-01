package application.bootstrap.craftingpipeline.build;

import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public interface BuildKeeper {

    /*
     * Whoever keeps one kind of thing being built, the shipyards or the houses, for BuildManager, which does the work
     * common to all: which of them stand, which a being looks at or stands beside, where work on one is done, and what
     * happens in the world as a course goes up or down, the last one is fitted, or the ground is cleared.
     */

    ObjectArrayList<? extends BuildInstance> getBuilds();

    BuildInstance findTarget(EntityInstance entityInstance, Vector3 origin, Vector3 direction);

    boolean isBeside(EntityInstance entityInstance, BuildInstance buildInstance);

    void placeSpot(EntityInstance entityInstance, BuildInstance buildInstance, StationStruct stationStruct);

    void placeCourse(EntityInstance entityInstance, BuildInstance buildInstance, int course, Vector3 out);

    void showCourse(BuildInstance buildInstance, int course);

    boolean isFinishedAtOnce();

    boolean finish(EntityInstance entityInstance, BuildInstance buildInstance);

    void clear(EntityInstance entityInstance, BuildInstance buildInstance);
}
