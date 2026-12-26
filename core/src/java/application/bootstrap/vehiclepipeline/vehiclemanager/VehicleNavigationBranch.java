package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.universepipeline.space.SpaceBodyStruct;
import application.bootstrap.universepipeline.space.SpaceFrameStruct;
import application.bootstrap.universepipeline.spacemanager.SpaceManager;
import application.bootstrap.universepipeline.util.SpaceFrameUtility;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class VehicleNavigationBranch extends BranchPackage {

    /*
     * The navigation table: the heavens in light over it, and the way through them. It shows one of two things. The
     * chart is the whole star system laid flat with the star in the middle, every planet on its own path, every moon
     * with a ground of its own drawn clear of the planet it circles, and the vehicle where it stands, pointing the way
     * it heads; the compass is the sky around the vehicle, every one of them in the very direction it lies from the
     * bow, nearer ones closer in. Distances are drawn on a log scale, so near and far are both seen. A planet or a moon
     * looked at over the table is named with what waits there, and working the table on it lays a course for it, or
     * gives the course up; working it on nothing turns from one view to the other. With a course laid and nobody
     * steering, a vehicle out among the planets climbs clear of the one it is near, goes round whatever stands in its
     * way, points its bow at the one it seeks, runs for it and halts over its sky.
     */

    // Internal
    private SpaceManager spaceManager;

    // Frame
    private SpaceFrameStruct groundSpaceFrameStruct;

    // Scratch
    private Vector3 placeScratch;
    private Vector3 markScratch;
    private Vector3 rayScratch;
    private Vector3Double offsetScratch;
    private Vector3Double aimScratch;
    private Vector3Double closestScratch;

    // Internal \\

    @Override
    protected void create() {

        // Frame
        this.groundSpaceFrameStruct = new SpaceFrameStruct();

        // Scratch
        this.placeScratch = new Vector3();
        this.markScratch = new Vector3();
        this.rayScratch = new Vector3();
        this.offsetScratch = new Vector3Double();
        this.aimScratch = new Vector3Double();
        this.closestScratch = new Vector3Double();
    }

    @Override
    protected void get() {
        this.spaceManager = get(SpaceManager.class);
    }

    // Place \\

    private SpaceFrameStruct resolveFrame(VehicleInstance vehicleInstance) {

        if (vehicleInstance.getVoyage().isUnderway())
            return vehicleInstance.getVoyage().getSpaceFrame();

        if (spaceManager.getBody(vehicleInstance.getWorldHandle()) == null)
            return null;

        spaceManager.resolveFrame(
                vehicleInstance.getWorldHandle(),
                vehicleInstance.getWorldPositionStruct().getChunkCoordinate(),
                vehicleInstance.getWorldPositionStruct().getPosition(),
                groundSpaceFrameStruct);

        return groundSpaceFrameStruct;
    }

    private Vector3 resolveBodyPlace(
            VehicleInstance vehicleInstance,
            SpaceFrameStruct spaceFrameStruct,
            Vector3 table,
            SpaceBodyStruct spaceBodyStruct,
            Vector3 out) {

        SpaceBodyStruct parentSpaceBodyStruct = spaceBodyStruct.getParent();

        if (parentSpaceBodyStruct == null || !vehicleInstance.getFlight().isWideChart())
            return resolvePlace(vehicleInstance, spaceFrameStruct, table, spaceBodyStruct.getPlace(), out);

        offsetScratch.set(spaceBodyStruct.getPlace()).subtract(parentSpaceBodyStruct.getPlace()).normalize()
                .multiply(resolveMoonReach(spaceBodyStruct));

        return resolvePlace(vehicleInstance, spaceFrameStruct, table, parentSpaceBodyStruct.getPlace(), out)
                .add((float) offsetScratch.x, (float) offsetScratch.z, (float) offsetScratch.y);
    }

    private static float resolveMoonReach(SpaceBodyStruct spaceBodyStruct) {
        return VehicleSetting.NAVIGATION_MOON_REACH
                * (1f + VehicleSetting.NAVIGATION_MOON_SPREAD * spaceBodyStruct.getWorldHandle().getParentMoonIndex());
    }

    private Vector3 resolvePlace(
            VehicleInstance vehicleInstance,
            SpaceFrameStruct spaceFrameStruct,
            Vector3 table,
            Vector3Double place,
            Vector3 out) {

        if (vehicleInstance.getFlight().isWideChart()) {
            chart(place.x, place.y, place.z, out);
            return out.add(table.x, table.y + VehicleSetting.NAVIGATION_CHART_HEIGHT, table.z);
        }

        offsetScratch.set(place).subtract(spaceFrameStruct.getPlace());

        double distance = Math.max(1.0, offsetScratch.length());
        float reach = VehicleSetting.NAVIGATION_RADIUS * (float) Math.clamp(
                Math.log(distance / VehicleSetting.NAVIGATION_COMPASS_NEAR)
                        / Math.log(spaceManager.getAstronomicalUnit() * VehicleSetting.NAVIGATION_COMPASS_FAR_UNITS
                                / VehicleSetting.NAVIGATION_COMPASS_NEAR),
                VehicleSetting.NAVIGATION_COMPASS_LEAST_SHARE, 1.0);

        SpaceFrameUtility.turnIn(spaceFrameStruct.getBasis(), offsetScratch.x / distance, offsetScratch.y / distance,
                offsetScratch.z / distance, closestScratch);
        VehicleSpaceUtility.toModelDirection(vehicleInstance, (float) closestScratch.x, (float) closestScratch.y,
                (float) closestScratch.z, out);

        return out.multiply(reach).add(table.x, table.y + VehicleSetting.NAVIGATION_COMPASS_HEIGHT, table.z);
    }

    private void chart(double x, double y, double z, Vector3 out) {

        double distance = Math.sqrt(x * x + y * y);
        double nearest = spaceManager.getAstronomicalUnit() * VehicleSetting.NAVIGATION_CHART_NEAR_UNITS;
        double scale = distance <= 0.0 ? 0.0
                : VehicleSetting.NAVIGATION_RADIUS * Math.log1p(distance / nearest)
                        / (Math.log1p(resolveFarthest() / nearest) * distance);

        out.set((float) (x * scale), (float) (z * scale), (float) (y * scale));
    }

    private double resolveFarthest() {

        ObjectArrayList<SpaceBodyStruct> spaceBodyStructs = spaceManager.getBodies();
        double farthest = spaceManager.getAstronomicalUnit();

        for (int i = 0; i < spaceBodyStructs.size(); i++)
            farthest = Math.max(farthest, spaceBodyStructs.get(i).getStarDistance());

        return farthest;
    }

    private static float resolveSize(SpaceBodyStruct spaceBodyStruct) {
        return Math.clamp((float) Math.cbrt(spaceBodyStruct.getRadius()) * VehicleSetting.NAVIGATION_BODY_SCALE,
                VehicleSetting.NAVIGATION_BODY_LEAST, VehicleSetting.NAVIGATION_BODY_MOST);
    }

    // Draw \\

    void draw(VehicleInstance vehicleInstance) {

        ObjectArrayList<Vector3> navigationTables =
                vehicleInstance.getVehicleHandle().getFlight().getNavigationTables();

        if (navigationTables.isEmpty())
            return;

        SpaceFrameStruct spaceFrameStruct = resolveFrame(vehicleInstance);

        if (spaceFrameStruct == null)
            return;

        for (int i = 0; i < navigationTables.size(); i++)
            drawTable(vehicleInstance, spaceFrameStruct, navigationTables.get(i));
    }

    private void drawTable(VehicleInstance vehicleInstance, SpaceFrameStruct spaceFrameStruct, Vector3 table) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();
        ObjectArrayList<SpaceBodyStruct> spaceBodyStructs = spaceManager.getBodies();

        aimScratch.set(0.0, 0.0, 0.0);
        vehicleFlightInstance.addGlow(resolvePlace(vehicleInstance, spaceFrameStruct, table, aimScratch, placeScratch),
                VehicleSetting.NAVIGATION_STAR_SIZE, VehicleSetting.GLOW_WARM);

        for (int i = 0; i < spaceBodyStructs.size(); i++) {

            SpaceBodyStruct spaceBodyStruct = spaceBodyStructs.get(i);
            boolean sought = spaceBodyStruct == vehicleFlightInstance.getCourse();
            boolean sighted = spaceBodyStruct == vehicleFlightInstance.getSightedBody();

            if (vehicleFlightInstance.isWideChart())
                drawPath(vehicleFlightInstance, spaceBodyStruct, table);

            resolveBodyPlace(vehicleInstance, spaceFrameStruct, table, spaceBodyStruct, placeScratch);
            vehicleFlightInstance.addGlow(placeScratch,
                    resolveSize(spaceBodyStruct) * (sighted ? VehicleSetting.NAVIGATION_SIGHTED_SCALE : 1f),
                    sought ? VehicleSetting.GLOW_HOT : VehicleSetting.GLOW_COLD);
        }

        drawVehicle(vehicleInstance, spaceFrameStruct, table);
    }

    private void drawPath(VehicleFlightInstance vehicleFlightInstance, SpaceBodyStruct spaceBodyStruct, Vector3 table) {

        SpaceBodyStruct parentSpaceBodyStruct = spaceBodyStruct.getParent();
        Vector3Double path = spaceBodyStruct.getPath();
        int segments = VehicleSetting.NAVIGATION_PATH_SEGMENTS;

        for (int segment = 0; segment <= segments; segment++) {

            double turn = EngineSetting.FULL_TURN_RADIANS_DOUBLE * segment / segments;
            double cosine = Math.cos(turn);
            double sine = Math.sin(turn);

            if (parentSpaceBodyStruct == null) {

                double distance = path.z / (1.0 + path.x * cosine + path.y * sine);

                chart(cosine * distance, sine * distance, 0.0, placeScratch);
            } else {

                float reach = resolveMoonReach(spaceBodyStruct);

                chart(parentSpaceBodyStruct.getPlace().x, parentSpaceBodyStruct.getPlace().y,
                        parentSpaceBodyStruct.getPlace().z, placeScratch);
                placeScratch.add((float) cosine * reach, 0f, (float) sine * reach);
            }

            placeScratch.add(table.x, table.y + VehicleSetting.NAVIGATION_CHART_HEIGHT, table.z);

            if (segment > 0)
                vehicleFlightInstance.addGlow(markScratch.x, markScratch.y, markScratch.z, placeScratch.x,
                        placeScratch.y, placeScratch.z, VehicleSetting.NAVIGATION_PATH_WIDTH,
                        VehicleSetting.GLOW_COLD);

            markScratch.set(placeScratch);
        }
    }

    private void drawVehicle(VehicleInstance vehicleInstance, SpaceFrameStruct spaceFrameStruct, Vector3 table) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();

        if (vehicleFlightInstance.isWideChart()) {

            Matrix4 rotation = vehicleInstance.getRotation();

            resolvePlace(vehicleInstance, spaceFrameStruct, table, spaceFrameStruct.getPlace(), placeScratch);
            SpaceFrameUtility.turnOut(spaceFrameStruct.getBasis(), rotation.getM00(), rotation.getM10(),
                    rotation.getM20(), closestScratch);
            markScratch.set((float) closestScratch.x, (float) closestScratch.z, (float) closestScratch.y);
        } else {
            placeScratch.set(table.x, table.y + VehicleSetting.NAVIGATION_COMPASS_HEIGHT, table.z);
            markScratch.set(1f, 0f, 0f);
        }

        markScratch.multiply(VehicleSetting.NAVIGATION_BOW_LENGTH).add(placeScratch);
        vehicleFlightInstance.addGlow(placeScratch.x, placeScratch.y, placeScratch.z, markScratch.x, markScratch.y,
                markScratch.z, VehicleSetting.NAVIGATION_BOW_WIDTH, VehicleSetting.GLOW_WARM);

        if (vehicleFlightInstance.getCourse() == null)
            return;

        resolveBodyPlace(vehicleInstance, spaceFrameStruct, table, vehicleFlightInstance.getCourse(), markScratch);
        vehicleFlightInstance.addGlow(placeScratch.x, placeScratch.y, placeScratch.z, markScratch.x, markScratch.y,
                markScratch.z, VehicleSetting.NAVIGATION_COURSE_WIDTH, VehicleSetting.GLOW_HOT);
    }

    // Sight \\

    boolean sight(VehicleInstance vehicleInstance, EntityInstance entityInstance, Vector3 origin, Vector3 direction) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();
        SpaceBodyStruct sightedSpaceBodyStruct = findSighted(vehicleInstance, entityInstance, origin, direction);

        if (sightedSpaceBodyStruct != null && sightedSpaceBodyStruct != vehicleFlightInstance.getSightedBody())
            vehicleFlightInstance.tell(describe(vehicleInstance, entityInstance, sightedSpaceBodyStruct));

        vehicleFlightInstance.setSightedBody(sightedSpaceBodyStruct);

        return sightedSpaceBodyStruct != null;
    }

    private SpaceBodyStruct findSighted(
            VehicleInstance vehicleInstance,
            EntityInstance entityInstance,
            Vector3 origin,
            Vector3 direction) {

        ObjectArrayList<Vector3> navigationTables =
                vehicleInstance.getVehicleHandle().getFlight().getNavigationTables();
        SpaceFrameStruct spaceFrameStruct = navigationTables.isEmpty() ? null : resolveFrame(vehicleInstance);

        if (spaceFrameStruct == null)
            return null;

        ObjectArrayList<SpaceBodyStruct> spaceBodyStructs = spaceManager.getBodies();
        SpaceBodyStruct nearestSpaceBodyStruct = null;
        float nearest = VehicleSetting.NAVIGATION_SIGHT_WIDTH;

        VehicleSpaceUtility.toModel(vehicleInstance, entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                origin.x, origin.y, origin.z, markScratch);
        VehicleSpaceUtility.toModelDirection(vehicleInstance, direction.x, direction.y, direction.z, rayScratch);

        for (int table = 0; table < navigationTables.size(); table++)
            for (int i = 0; i < spaceBodyStructs.size(); i++) {

                resolveBodyPlace(vehicleInstance, spaceFrameStruct, navigationTables.get(table),
                        spaceBodyStructs.get(i), placeScratch).subtract(markScratch);

                float along = placeScratch.dot(rayScratch);

                if (along <= 0f || along > VehicleSetting.NAVIGATION_SIGHT_REACH)
                    continue;

                float aside = placeScratch.subtract(rayScratch.x * along, rayScratch.y * along, rayScratch.z * along)
                        .length();

                if (aside >= nearest)
                    continue;

                nearest = aside;
                nearestSpaceBodyStruct = spaceBodyStructs.get(i);
            }

        return nearestSpaceBodyStruct;
    }

    private String describe(
            VehicleInstance vehicleInstance,
            EntityInstance entityInstance,
            SpaceBodyStruct spaceBodyStruct) {

        double distance = Math.max(0.0, spaceManager.resolveHeight(spaceBodyStruct, resolveFrame(vehicleInstance)));

        return String.format(VehicleSetting.NOTICE_FORMAT_BODY,
                resolveName(spaceBodyStruct),
                distance / EngineSetting.METERS_PER_KILOMETER,
                spaceBodyStruct.getWorldHandle().getGravityMultiplier() * EngineSetting.PERCENT_MAX,
                VehicleAirBranch.isBreathable(entityInstance, spaceBodyStruct.getWorldHandle(), 0f)
                        ? VehicleSetting.NOTICE_AIR_GOOD
                        : spaceBodyStruct.getWorldHandle().getAtmosphere().getPressure() > 0f
                                ? VehicleSetting.NOTICE_AIR_BAD : VehicleSetting.NOTICE_AIR_NONE,
                spaceBodyStruct == vehicleInstance.getFlight().getCourse()
                        ? VehicleSetting.NOTICE_COURSE_DROP : VehicleSetting.NOTICE_COURSE_LAY);
    }

    private static String resolveName(SpaceBodyStruct spaceBodyStruct) {

        String worldName = spaceBodyStruct.getWorldHandle().getWorldName();

        return worldName.substring(worldName.lastIndexOf(EngineSetting.PATH_SEPARATOR) + 1);
    }

    // Work \\

    void work(VehicleInstance vehicleInstance) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();
        SpaceBodyStruct sightedSpaceBodyStruct = vehicleFlightInstance.getSightedBody();

        if (sightedSpaceBodyStruct == null) {
            vehicleFlightInstance.setWideChart(!vehicleFlightInstance.isWideChart());
            vehicleFlightInstance.tell(vehicleFlightInstance.isWideChart()
                    ? VehicleSetting.NOTICE_CHART : VehicleSetting.NOTICE_COMPASS);
            return;
        }

        if (sightedSpaceBodyStruct == vehicleFlightInstance.getCourse()) {
            vehicleFlightInstance.setCourse(null);
            vehicleFlightInstance.tell(VehicleSetting.NOTICE_COURSE_DROPPED);
            return;
        }

        vehicleFlightInstance.setCourse(sightedSpaceBodyStruct);
        vehicleFlightInstance.tell(String.format(vehicleInstance.getVoyage().isUnderway()
                ? VehicleSetting.NOTICE_FORMAT_COURSE : VehicleSetting.NOTICE_FORMAT_COURSE_GROUND,
                resolveName(sightedSpaceBodyStruct)));
    }

    // Guide \\

    void guide(VehicleInstance vehicleInstance, SpaceBodyStruct nearSpaceBodyStruct, double height, double nearness) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();
        SpaceBodyStruct courseSpaceBodyStruct = vehicleFlightInstance.getCourse();

        if (courseSpaceBodyStruct == null)
            return;

        if (vehicleInstance.getWheelInput() != 0f || vehicleInstance.getLiftInput() != 0f
                || vehicleInstance.getThrottleInput() != 0f) {
            vehicleFlightInstance.guide(0f, 0f);
            return;
        }

        boolean near = nearness > VehicleSetting.NAVIGATION_NEARNESS;

        if (nearSpaceBodyStruct == courseSpaceBodyStruct && height < nearSpaceBodyStruct.getCeiling()
                * VehicleSetting.NAVIGATION_ARRIVAL_CEILINGS) {
            vehicleFlightInstance.setCourse(null);
            vehicleInstance.setThrottle(0f);
            vehicleFlightInstance.tell(
                    String.format(VehicleSetting.NOTICE_FORMAT_ARRIVED, resolveName(courseSpaceBodyStruct)));
            return;
        }

        if (near) {
            vehicleInstance.setThrottle(0f);
            vehicleFlightInstance.guide(0f, nearSpaceBodyStruct == courseSpaceBodyStruct ? -1f : 1f);
            return;
        }

        aim(vehicleInstance, nearSpaceBodyStruct, courseSpaceBodyStruct);
        point(vehicleInstance, vehicleFlightInstance);
    }

    private void aim(
            VehicleInstance vehicleInstance,
            SpaceBodyStruct nearSpaceBodyStruct,
            SpaceBodyStruct courseSpaceBodyStruct) {

        Vector3Double place = vehicleInstance.getVoyage().getSpaceFrame().getPlace();

        aimScratch.set(courseSpaceBodyStruct.getPlace());
        offsetScratch.set(0.0, 0.0, 0.0);
        goRound(place, offsetScratch, spaceManager.getStarRadius() * VehicleSetting.NAVIGATION_CLEARANCE_RADII);

        if (nearSpaceBodyStruct != courseSpaceBodyStruct)
            goRound(place, nearSpaceBodyStruct.getPlace(),
                    nearSpaceBodyStruct.getRadius() * VehicleSetting.NAVIGATION_CLEARANCE_RADII);

        aimScratch.subtract(place);
    }

    private void goRound(Vector3Double place, Vector3Double center, double clearance) {

        double wayX = aimScratch.x - place.x;
        double wayY = aimScratch.y - place.y;
        double wayZ = aimScratch.z - place.z;
        double way = Math.sqrt(wayX * wayX + wayY * wayY + wayZ * wayZ);
        double along = ((center.x - place.x) * wayX + (center.y - place.y) * wayY + (center.z - place.z) * wayZ)
                / Math.max(1.0, way);

        if (along <= 0.0 || along >= way)
            return;

        closestScratch.set(
                place.x + wayX / way * along - center.x,
                place.y + wayY / way * along - center.y,
                place.z + wayZ / way * along - center.z);

        double miss = closestScratch.length();

        if (miss >= clearance)
            return;

        if (miss < clearance * VehicleSetting.NAVIGATION_HEAD_ON_SHARE)
            closestScratch.set(0.0, 0.0, 1.0);

        aimScratch.set(closestScratch.normalize().multiply(clearance * VehicleSetting.NAVIGATION_ROUND_SHARE))
                .add(center);
    }

    private void point(VehicleInstance vehicleInstance, VehicleFlightInstance vehicleFlightInstance) {

        Matrix4 rotation = vehicleInstance.getRotation();
        double distance = Math.max(1.0, aimScratch.length());

        SpaceFrameUtility.turnIn(vehicleInstance.getVoyage().getSpaceFrame().getBasis(), aimScratch.x / distance,
                aimScratch.y / distance, aimScratch.z / distance, closestScratch);

        float level = (float) Math.sqrt(closestScratch.x * closestScratch.x + closestScratch.z * closestScratch.z);
        float ahead = (float) (rotation.getM00() * closestScratch.x + rotation.getM20() * closestScratch.z);
        float aside = (float) (rotation.getM20() * closestScratch.x - rotation.getM00() * closestScratch.z);
        float heading = (float) Math.atan2(aside, ahead);
        float climb = (float) Math.atan2(closestScratch.y, level);

        vehicleFlightInstance.guide(
                Math.clamp(-heading * VehicleSetting.NAVIGATION_STEER_GAIN, -1f, 1f),
                Math.clamp(climb * VehicleSetting.NAVIGATION_STEER_GAIN, -1f, 1f));
        vehicleInstance.setThrottle(Math.abs(heading) + Math.abs(climb) < VehicleSetting.NAVIGATION_RUN_ANGLE
                ? 1f : 0f);
    }
}
