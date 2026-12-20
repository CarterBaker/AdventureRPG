package application.bootstrap.combatpipeline.projectilemanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.combatpipeline.projectile.ProjectileInstance;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ProjectileManager extends ManagerPackage {

    /*
     * Owns every thrown item in flight. launch() is the one path an item takes
     * to fly, whether a hand throws it or a cannon fires it; drop() launches
     * an item let fall loose, which lands no blow on its way down. Every fixed
     * step ProjectileFlightBranch moves each projectile under gravity, drag
     * and spin, landing its blow on the entities, trees and blocks it meets
     * through CombatManager and bouncing off them until it comes to rest, and
     * ProjectileLandingBranch snaps a resting one back into the world — a
     * block piece as a sub-block, anything else as a world item on the nearest
     * sub-voxel position and orientation. One that cannot settle yet waits
     * where it rests and tries again. ProjectileRenderSystem draws them for
     * every window. While held — a recording plays back in their stead —
     * nothing flies, settles or is drawn. While the game is paused every
     * projectile hangs where it is, still drawn.
     */

    // Internal
    private ClockManager clockManager;

    // Branches
    private ProjectileFlightBranch projectileFlightBranch;
    private ProjectileLandingBranch projectileLandingBranch;

    // Projectiles
    private ObjectArrayList<ProjectileInstance> projectiles;
    private boolean held;

    // Settings
    private float timeStep;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.projectileFlightBranch = create(ProjectileFlightBranch.class);
        this.projectileLandingBranch = create(ProjectileLandingBranch.class);
        create(ProjectileRenderSystem.class);

        // Projectiles
        this.projectiles = new ObjectArrayList<>();

        // Settings
        this.timeStep = EngineSetting.FIXED_TIME_STEP;
    }

    @Override
    protected void get() {
        this.clockManager = get(ClockManager.class);
    }

    // Management \\

    public ProjectileInstance launch(
            EntityInstance entityInstance,
            ItemInstance itemInstance,
            long chunkCoordinate,
            Vector3 position,
            Vector3 velocity,
            Vector3 spinAxis,
            float spinRate,
            Quaternion orientation) {

        ProjectileInstance projectileInstance = create(ProjectileInstance.class);

        projectileInstance.constructor(
                entityInstance,
                itemInstance,
                entityInstance.getWorldHandle(),
                chunkCoordinate,
                position,
                velocity,
                spinAxis,
                spinRate,
                orientation);

        projectiles.add(projectileInstance);

        return projectileInstance;
    }

    public void drop(
            EntityInstance entityInstance,
            ItemInstance itemInstance,
            long chunkCoordinate,
            Vector3 position,
            Vector3 velocity,
            Vector3 spinAxis,
            float spinRate,
            Quaternion orientation) {
        launch(entityInstance, itemInstance, chunkCoordinate, position, velocity, spinAxis, spinRate, orientation)
                .markLoose();
    }

    // Update \\

    @Override
    protected void fixedUpdate() {

        if (held || clockManager.isPaused())
            return;

        for (int i = projectiles.size() - 1; i >= 0; i--) {

            ProjectileInstance projectileInstance = projectiles.get(i);

            if (!projectileInstance.isResting())
                projectileFlightBranch.step(projectileInstance, timeStep);

            if (projectileInstance.isResting() && projectileLandingBranch.settle(projectileInstance))
                projectiles.remove(i);
        }
    }

    // Hold \\

    public void setHeld(boolean held) {
        this.held = held;
    }

    public boolean isHeld() {
        return held;
    }

    // Accessible \\

    public ObjectArrayList<ProjectileInstance> getProjectiles() {
        return projectiles;
    }
}
