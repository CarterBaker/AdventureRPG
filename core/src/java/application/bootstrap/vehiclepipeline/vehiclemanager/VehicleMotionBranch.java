package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;

class VehicleMotionBranch extends BranchPackage {

    /*
     * Moves a vehicle as one rigid body. Gravity pulls through its centre of
     * mass along the world's own gravity, and every force gathered over the
     * sub-step then moves it by semi-implicit Euler: its velocity first, then
     * its spin through its inertia turned into world axes, gyroscopic term
     * included, then its position and its orientation along what they have
     * become. Speed and spin are capped so no stiff contact can ever fling it,
     * a star drive's speed higher than any other's.
     */

    // Internal
    private VehicleStarDriveBranch vehicleStarDriveBranch;

    // Scratch
    private Vector3 bodyScratch;
    private Quaternion spinScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.bodyScratch = new Vector3();
        this.spinScratch = new Quaternion();
    }

    @Override
    protected void get() {
        this.vehicleStarDriveBranch = get(VehicleStarDriveBranch.class);
    }

    // Gravity \\

    void applyGravity(VehicleInstance vehicleInstance) {

        WorldHandle worldHandle = vehicleInstance.getWorldHandle();
        Vector3 direction = worldHandle.getGravityDirection();
        float length = direction.length();

        if (length <= 0f)
            return;

        float weight = PhysicsSetting.GRAVITY_FORCE * worldHandle.getGravityMultiplier()
                * vehicleInstance.getVehicleHandle().getHull().getMass() / length;

        vehicleInstance.applyForce(direction.x * weight, direction.y * weight, direction.z * weight, 0f, 0f, 0f);
    }

    // Integrate \\

    void integrate(VehicleInstance vehicleInstance, float subStep) {

        integrateVelocity(vehicleInstance, subStep);
        integrateSpin(vehicleInstance, subStep);
        integratePose(vehicleInstance, subStep);
    }

    private void integrateVelocity(VehicleInstance vehicleInstance, float subStep) {

        Vector3 velocity = vehicleInstance.getVelocity();
        Vector3 force = vehicleInstance.getForce();
        float inverseMass = 1f / vehicleInstance.getVehicleHandle().getHull().getMass();

        velocity.add(force.x * inverseMass * subStep, force.y * inverseMass * subStep, force.z * inverseMass * subStep);
        clampLength(velocity, vehicleStarDriveBranch.resolveSpeedLimit(vehicleInstance));
    }

    private void integrateSpin(VehicleInstance vehicleInstance, float subStep) {

        Vector3 inertia = vehicleInstance.getVehicleHandle().getHull().getInertia();
        Vector3 spin = vehicleInstance.getAngularVelocity();
        Vector3 torque = vehicleInstance.getTorque();
        Matrix4 matrix4 = vehicleInstance.getRotation();

        float spinX = matrix4.getM00() * spin.x + matrix4.getM10() * spin.y + matrix4.getM20() * spin.z;
        float spinY = matrix4.getM01() * spin.x + matrix4.getM11() * spin.y + matrix4.getM21() * spin.z;
        float spinZ = matrix4.getM02() * spin.x + matrix4.getM12() * spin.y + matrix4.getM22() * spin.z;

        float momentumX = inertia.x * spinX;
        float momentumY = inertia.y * spinY;
        float momentumZ = inertia.z * spinZ;

        float torqueX = matrix4.getM00() * torque.x + matrix4.getM10() * torque.y + matrix4.getM20() * torque.z;
        float torqueY = matrix4.getM01() * torque.x + matrix4.getM11() * torque.y + matrix4.getM21() * torque.z;
        float torqueZ = matrix4.getM02() * torque.x + matrix4.getM12() * torque.y + matrix4.getM22() * torque.z;

        bodyScratch.set(
                (torqueX - (spinY * momentumZ - spinZ * momentumY)) / inertia.x,
                (torqueY - (spinZ * momentumX - spinX * momentumZ)) / inertia.y,
                (torqueZ - (spinX * momentumY - spinY * momentumX)) / inertia.z);

        spin.add(
                (matrix4.getM00() * bodyScratch.x + matrix4.getM01() * bodyScratch.y
                + matrix4.getM02() * bodyScratch.z) * subStep,
                (matrix4.getM10() * bodyScratch.x + matrix4.getM11() * bodyScratch.y
                + matrix4.getM12() * bodyScratch.z) * subStep,
                (matrix4.getM20() * bodyScratch.x + matrix4.getM21() * bodyScratch.y
                + matrix4.getM22() * bodyScratch.z) * subStep);

        clampLength(spin, VehicleSetting.VEHICLE_MAX_SPIN);
    }

    private void integratePose(VehicleInstance vehicleInstance, float subStep) {

        Vector3 velocity = vehicleInstance.getVelocity();
        Vector3 spin = vehicleInstance.getAngularVelocity();
        Quaternion orientation = vehicleInstance.getOrientation();
        float half = subStep * EngineSetting.HALF;

        vehicleInstance.getWorldPositionStruct().getPosition().add(
                velocity.x * subStep,
                velocity.y * subStep,
                velocity.z * subStep);

        spinScratch.set(0f, spin.x, spin.y, spin.z).multiply(orientation);
        orientation.add(
                spinScratch.getW() * half,
                spinScratch.getX() * half,
                spinScratch.getY() * half,
                spinScratch.getZ() * half).normalize();

        vehicleInstance.refreshRotation();
    }

    // Utility \\

    private void clampLength(Vector3 vector, float limit) {

        float length = vector.length();

        if (length > limit)
            vector.multiply(limit / length);
    }
}
