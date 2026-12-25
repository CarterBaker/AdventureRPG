package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

class WorldCubeBranch extends BranchPackage {

    /*
     * A globe's block cube as the World Editor's Cube layer works it. The
     * cube's turn lives in the world's entry as cube_rotation, so the Rotate
     * tool and the Properties tab edit one value: whenever the entry changes,
     * the world's cube is turned to match and the world restreamed. Rotate
     * turns the cube as a trackball turns, about the globe's middle, carrying
     * the point first pressed to the point under the pointer; the cube is
     * shown turning while the drag lasts and written to the entry once let
     * go, as one edit, which Undo and Redo step back and forth through on the
     * layer. Select picks the world's entry, so its fields are the Properties
     * tab's.
     */

    // Internal
    private InfoManager infoManager;
    private WorldManager worldManager;
    private WorldEditorManager worldEditorManager;

    // Turn
    private Matrix3Double shownFromCube;
    private Matrix3Double pressFromCube;
    private Vector3Double pressDirection;
    private boolean turning;

    // History
    private FloatArrayList undoTurns;
    private FloatArrayList redoTurns;

    // Internal \\

    @Override
    protected void create() {

        // Turn
        this.shownFromCube = new Matrix3Double();
        this.pressFromCube = new Matrix3Double();
        this.pressDirection = new Vector3Double();

        // History
        this.undoTurns = new FloatArrayList();
        this.redoTurns = new FloatArrayList();
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.worldManager = get(WorldManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
    }

    @Override
    protected void awake() {
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_PLANETS, this::adoptEntry);
    }

    // Entry \\

    private void adoptEntry(InfoEntryStruct infoEntryStruct) {

        WorldHandle worldHandle = worldEditorManager.getWorldHandle();

        if (worldHandle == null || !worldHandle.isGlobe()
                || !infoEntryStruct.getEntryName().equals(worldHandle.getWorldName()))
            return;

        ArpgObjectStruct worldArpg = infoEntryStruct.getArpg();

        if (!ArpgUtility.hasArray(worldArpg, WorldEditorSetting.WORLD_EDITOR_KEY_CUBE_ROTATION))
            return;

        ArpgArrayStruct degrees = worldArpg.getAsArray(WorldEditorSetting.WORLD_EDITOR_KEY_CUBE_ROTATION);

        if (degrees.size() != EngineSetting.AXIS_COUNT)
            return;

        float degreesX = degrees.get(EngineSetting.AXIS_X).getAsFloat();
        float degreesY = degrees.get(EngineSetting.AXIS_Y).getAsFloat();
        float degreesZ = degrees.get(EngineSetting.AXIS_Z).getAsFloat();
        Vector3 current = worldHandle.getCubeRotation();

        if (current.x == degreesX && current.y == degreesY && current.z == degreesZ)
            return;

        if (!isTurnAllowed(degreesX) || !isTurnAllowed(degreesY) || !isTurnAllowed(degreesZ))
            return;

        worldManager.setCubeRotation(worldHandle, degreesX, degreesY, degreesZ);
        worldEditorManager.restreamWorld(worldHandle);
    }

    private boolean isTurnAllowed(float degrees) {
        return Math.abs(degrees) <= WorldSetting.GLOBE_CUBE_ROTATION_MAX_DEGREES;
    }

    // Select \\

    void select(WorldHandle worldHandle) {
        infoManager.selectEntry(
                InfoSetting.INFO_SCHEMA_PLANETS, worldHandle.getWorldName(), worldHandle.getWorldName());
    }

    // Turn \\

    void beginTurn(WorldHandle worldHandle, Vector3Double direction) {

        pressFromCube.set(worldHandle.getGlobeFromCube());
        shownFromCube.set(pressFromCube);
        pressDirection.set(direction);
        this.turning = true;
    }

    void dragTurn(Vector3Double direction) {

        if (!turning)
            return;

        double axisX = pressDirection.y * direction.z - pressDirection.z * direction.y;
        double axisY = pressDirection.z * direction.x - pressDirection.x * direction.z;
        double axisZ = pressDirection.x * direction.y - pressDirection.y * direction.x;
        double sine = Math.sqrt(axisX * axisX + axisY * axisY + axisZ * axisZ);
        double cosine = pressDirection.x * direction.x + pressDirection.y * direction.y
                + pressDirection.z * direction.z;

        if (sine < EngineSetting.DIVISION_EPSILON) {
            shownFromCube.set(pressFromCube);
            return;
        }

        axisX /= sine;
        axisY /= sine;
        axisZ /= sine;

        double angle = Math.atan2(sine, cosine);
        double c = Math.cos(angle);
        double s = Math.sin(angle);
        double t = 1.0 - c;

        shownFromCube.set(
                t * axisX * axisX + c, t * axisX * axisY - s * axisZ, t * axisX * axisZ + s * axisY,
                t * axisX * axisY + s * axisZ, t * axisY * axisY + c, t * axisY * axisZ - s * axisX,
                t * axisX * axisZ - s * axisY, t * axisY * axisZ + s * axisX, t * axisZ * axisZ + c)
                .multiply(pressFromCube);
    }

    void endTurn(WorldHandle worldHandle) {

        if (!turning)
            return;

        this.turning = false;

        double pitch = Math.asin(Math.max(-1.0, Math.min(1.0, -shownFromCube.getM12())));
        double yaw = Math.atan2(shownFromCube.getM02(), shownFromCube.getM22());
        double roll = Math.atan2(shownFromCube.getM10(), shownFromCube.getM11());

        pushTurn(undoTurns, worldHandle.getCubeRotation());
        redoTurns.clear();
        writeTurn(worldHandle, toStep(pitch), toStep(yaw), toStep(roll));
    }

    // History \\

    boolean undo(WorldHandle worldHandle) {
        return stepTurn(worldHandle, undoTurns, redoTurns);
    }

    boolean redo(WorldHandle worldHandle) {
        return stepTurn(worldHandle, redoTurns, undoTurns);
    }

    private boolean stepTurn(WorldHandle worldHandle, FloatArrayList from, FloatArrayList to) {

        if (from.isEmpty())
            return false;

        int last = from.size() - EngineSetting.AXIS_COUNT;

        pushTurn(to, worldHandle.getCubeRotation());
        writeTurn(worldHandle, from.getFloat(last + EngineSetting.AXIS_X), from.getFloat(last + EngineSetting.AXIS_Y),
                from.getFloat(last + EngineSetting.AXIS_Z));
        from.size(last);

        return true;
    }

    private void pushTurn(FloatArrayList turns, Vector3 degrees) {

        turns.add(degrees.x);
        turns.add(degrees.y);
        turns.add(degrees.z);
    }

    private void writeTurn(WorldHandle worldHandle, float degreesX, float degreesY, float degreesZ) {

        ArpgArrayStruct degrees = new ArpgArrayStruct();

        degrees.add(degreesX);
        degrees.add(degreesY);
        degrees.add(degreesZ);

        infoManager.editEntry(
                InfoSetting.INFO_SCHEMA_PLANETS,
                worldHandle.getWorldName(),
                worldHandle.getWorldName(),
                worldArpg -> {
                    worldArpg.remove(WorldEditorSetting.WORLD_EDITOR_KEY_CUBE_ROTATION);
                    worldArpg.add(WorldEditorSetting.WORLD_EDITOR_KEY_CUBE_ROTATION, degrees);
                });
    }

    private float toStep(double radians) {

        double step = WorldEditorSetting.WORLD_EDITOR_CUBE_DEGREE_STEP;

        return (float) (Math.round(Math.toDegrees(radians) / step) * step);
    }

    // Accessible \\

    Matrix3Double getShownFromCube(WorldHandle worldHandle) {
        return turning ? shownFromCube : worldHandle.getGlobeFromCube();
    }
}
