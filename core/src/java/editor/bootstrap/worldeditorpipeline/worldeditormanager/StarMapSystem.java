package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.space.SpaceBodyStruct;
import application.bootstrap.universepipeline.space.SpaceFrameStruct;
import application.bootstrap.universepipeline.spacemanager.SpaceManager;
import application.bootstrap.universepipeline.util.PlanetUniformUtility;
import application.bootstrap.worldpipeline.world.GlobeViewStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.inputpipeline.input.RawInputHandle;
import editor.bootstrap.toolpipeline.ToolSetting;
import editor.bootstrap.toolpipeline.tool.ViewCameraStateStruct;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class StarMapSystem extends SystemPackage {

    /*
     * The far end of the World Map: the star system round the planet shown, as
     * it stands this moment. It opens when the wheel zooms out past the
     * farthest view of the globe and gives way to the globe again when it
     * zooms back in, and it stays open while the map follows a player who has
     * flown off into space, with the player in the middle instead of the
     * planet. Distances are true, in shares of the farthest planet's orbit
     * (view units), its ecliptic plane laid flat with north up, while a planet
     * or the star too far to make out is held at a size that still shows,
     * larger for a larger one, and a moon with a ground of its own far enough
     * across the view from its planet to be told apart, on the side it stands.
     * The shared view camera orbits and zooms it, and the way the globe was
     * looked at comes back with the globe.
     */

    // Internal
    private SpaceManager spaceManager;
    private EditorInputSystem editorInputSystem;
    private ViewCameraSystem viewCameraSystem;

    // State
    private boolean opened;
    private boolean shown;
    private boolean following;
    private SpaceBodyStruct middleSpaceBodyStruct;
    private SpaceFrameStruct playerSpaceFrameStruct;

    // Globe View
    private Vector3 globeFacing;
    private float globeDistance;

    // Bodies
    private Vector3Double middle;
    private double metersPerUnit;
    private Vector4[] bodies;
    private Vector4 star;
    private Vector4 player;
    private Vector4 playerAhead;

    // Scratch
    private Vector3 aimScratch;

    // Internal \\

    @Override
    protected void create() {

        // Globe View
        this.globeFacing = new Vector3();

        // Bodies
        this.middle = new Vector3Double();
        this.bodies = PlanetUniformUtility.createVectors(UniverseSetting.SPACE_MAX_BODIES);
        this.star = new Vector4();
        this.player = new Vector4();
        this.playerAhead = new Vector4();

        // Scratch
        this.aimScratch = new Vector3();
    }

    @Override
    protected void get() {

        this.spaceManager = get(SpaceManager.class);
        this.editorInputSystem = get(EditorInputSystem.class);
        this.viewCameraSystem = get(ViewCameraSystem.class);
    }

    // Open \\

    public void follow(WorldHandle worldHandle, SpaceFrameStruct voyageSpaceFrameStruct, boolean followed) {

        this.middleSpaceBodyStruct = spaceManager.getBody(worldHandle);
        this.playerSpaceFrameStruct = voyageSpaceFrameStruct;
        this.following = voyageSpaceFrameStruct != null && followed;

        if (following)
            this.opened = false;
        else
            readWheel();

        boolean wanted = middleSpaceBodyStruct != null && (following || opened);

        if (wanted == shown)
            return;

        this.shown = wanted;

        if (shown)
            leaveGlobe();
        else
            returnToGlobe();
    }

    public void close() {

        this.opened = false;
        this.globeDistance = ToolSetting.VIEW_CAMERA_DISTANCE_DEFAULT;
    }

    private void readWheel() {

        float scroll = editorInputSystem.isPointerOver() ? editorInputSystem.getRawInputHandle().getScrollY() : 0f;
        float distance = viewCameraSystem.getViewCameraState().getDistance();
        boolean opening = !shown && scroll < 0f && distance >= ToolSetting.VIEW_CAMERA_DISTANCE_MAX;
        boolean closing = opened && scroll > 0f && distance <= WorldEditorSetting.STAR_MAP_NEAR_DISTANCE;

        if (!opening && !closing)
            return;

        this.opened = opening;
        editorInputSystem.claimWheel();
    }

    private void leaveGlobe() {

        ViewCameraStateStruct viewCameraStateStruct = viewCameraSystem.getViewCameraState();
        Vector3 facing = viewCameraStateStruct.getDirection();
        float level = (float) Math.sqrt(facing.x * facing.x + facing.z * facing.z);

        this.globeDistance = viewCameraStateStruct.getDistance();
        globeFacing.set(facing);
        aimScratch.set(facing.x, -level * WorldEditorSetting.STAR_MAP_TILT_SLOPE, facing.z);
        viewCameraStateStruct.aim(aimScratch);
        viewCameraStateStruct.setDistance(
                following ? WorldEditorSetting.STAR_MAP_VOYAGE_DISTANCE : WorldEditorSetting.STAR_MAP_NEAR_DISTANCE);
        viewCameraSystem.centre();
    }

    private void returnToGlobe() {

        ViewCameraStateStruct viewCameraStateStruct = viewCameraSystem.getViewCameraState();

        viewCameraStateStruct.aim(globeFacing);
        viewCameraStateStruct.setDistance(globeDistance);
        viewCameraSystem.centre();
    }

    // Place \\

    public void place(GlobeViewStruct globeViewStruct) {

        ObjectArrayList<SpaceBodyStruct> spaceBodyStructs = spaceManager.getBodies();
        double farthest = 0.0;
        double largest = 0.0;
        double smallest = Double.MAX_VALUE;

        for (int i = 0; i < spaceBodyStructs.size(); i++) {
            farthest = Math.max(farthest, spaceBodyStructs.get(i).getPath().z);
            largest = Math.max(largest, spaceBodyStructs.get(i).getRadius());
            smallest = Math.min(smallest, spaceBodyStructs.get(i).getRadius());
        }

        this.metersPerUnit = farthest / WorldEditorSetting.STAR_MAP_REACH_UNITS;
        middle.set(following ? playerSpaceFrameStruct.getPlace() : middleSpaceBodyStruct.getPlace());

        double span = Math.max(EngineSetting.DIVISION_EPSILON, Math.log(largest / smallest));

        for (int i = 0; i < spaceBodyStructs.size(); i++) {

            SpaceBodyStruct spaceBodyStruct = spaceBodyStructs.get(i);
            double share = Math.log(spaceBodyStruct.getRadius() / smallest) / span;
            double pixels = WorldEditorSetting.STAR_MAP_LEAST_BODY_PIXELS
                    + share * WorldEditorSetting.STAR_MAP_BODY_PIXELS_SPAN;

            placeBody(spaceBodyStruct.getPlace(), spaceBodyStruct.getRadius(), pixels, globeViewStruct, bodies[i]);

            if (spaceBodyStruct.getParent() != null)
                partMoon(getBody(spaceBodyStruct.getParent()), globeViewStruct, bodies[i]);
        }

        placePoint(-middle.x, -middle.y, -middle.z, star);
        star.w = resolveRadius(
                star, spaceManager.getStarRadius(), WorldEditorSetting.STAR_MAP_LEAST_STAR_PIXELS, globeViewStruct);
        placePlayer(globeViewStruct);
    }

    private void placeBody(
            Vector3Double place,
            double radius,
            double pixels,
            GlobeViewStruct globeViewStruct,
            Vector4 out) {

        placePoint(place.x - middle.x, place.y - middle.y, place.z - middle.z, out);
        out.w = resolveRadius(out, radius, pixels, globeViewStruct);
    }

    private void partMoon(Vector4 parent, GlobeViewStruct globeViewStruct, Vector4 out) {

        Vector3 eye = globeViewStruct.getPosition();
        double distance = globeViewStruct.distanceTo(parent.x, parent.y, parent.z);
        double rayX = (parent.x - eye.x) / distance;
        double rayY = (parent.y - eye.y) / distance;
        double rayZ = (parent.z - eye.z) / distance;
        double depth = (out.x - parent.x) * rayX + (out.y - parent.y) * rayY + (out.z - parent.z) * rayZ;
        double acrossX = out.x - parent.x - rayX * depth;
        double acrossY = out.y - parent.y - rayY * depth;
        double acrossZ = out.z - parent.z - rayZ * depth;
        double apart = Math.max(
                WorldEditorSetting.STAR_MAP_LEAST_MOON_APART,
                Math.sqrt(acrossX * acrossX + acrossY * acrossY + acrossZ * acrossZ));
        double least = parent.w + out.w + WorldEditorSetting.STAR_MAP_MOON_GAP_PIXELS
                * globeViewStruct.resolveSpanPerPixel(distance, context.getWindow().getHeight());
        double stretch = Math.max(0.0, least / apart - 1.0);

        out.set(
                (float) (out.x + acrossX * stretch),
                (float) (out.y + acrossY * stretch),
                (float) (out.z + acrossZ * stretch),
                out.w);
    }

    private void placePoint(double x, double y, double z, Vector4 out) {
        out.set((float) (x / metersPerUnit), (float) (z / metersPerUnit), (float) (-y / metersPerUnit), 0f);
    }

    private float resolveRadius(Vector4 place, double radius, double pixels, GlobeViewStruct globeViewStruct) {
        return (float) Math.max(
                radius / metersPerUnit,
                pixels * globeViewStruct.resolveSpanPerPixel(
                globeViewStruct.distanceTo(place.x, place.y, place.z), context.getWindow().getHeight()));
    }

    private void placePlayer(GlobeViewStruct globeViewStruct) {

        if (playerSpaceFrameStruct == null) {
            player.set(getBody(middleSpaceBodyStruct));
            return;
        }

        Vector3Double place = playerSpaceFrameStruct.getPlace();

        placePoint(place.x - middle.x, place.y - middle.y, place.z - middle.z, player);

        double reach = globeViewStruct.distanceTo(player.x, player.y, player.z)
                * WorldEditorSetting.STAR_MAP_HEADING_SHARE;

        playerAhead.set(
                (float) (player.x + playerSpaceFrameStruct.getBasis().getM02() * reach),
                (float) (player.y + playerSpaceFrameStruct.getBasis().getM22() * reach),
                (float) (player.z - playerSpaceFrameStruct.getBasis().getM12() * reach),
                0f);
    }

    // Pointer \\

    public SpaceBodyStruct findPointed(GlobeViewStruct globeViewStruct) {

        if (!editorInputSystem.isPointerActive())
            return null;

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();
        ObjectArrayList<SpaceBodyStruct> spaceBodyStructs = spaceManager.getBodies();
        SpaceBodyStruct pointedSpaceBodyStruct = null;
        double nearest = Double.MAX_VALUE;

        for (int i = 0; i < spaceBodyStructs.size(); i++) {

            if (!project(bodies[i], globeViewStruct))
                continue;

            double apart = Math.hypot(
                    globeViewStruct.getProjectedX() - rawInputHandle.getMouseX(),
                    globeViewStruct.getProjectedY() - rawInputHandle.getMouseY());

            if (apart >= nearest || apart > resolvePixels(bodies[i], globeViewStruct)
                    + WorldEditorSetting.STAR_MAP_GRAB_PIXELS)
                continue;

            pointedSpaceBodyStruct = spaceBodyStructs.get(i);
            nearest = apart;
        }

        return pointedSpaceBodyStruct;
    }

    public boolean project(Vector4 place, GlobeViewStruct globeViewStruct) {
        return globeViewStruct.project(
                place.x, place.y, place.z, context.getWindow().getWidth(), context.getWindow().getHeight());
    }

    public float resolvePixels(Vector4 body, GlobeViewStruct globeViewStruct) {
        return (float) (body.w / globeViewStruct.resolveSpanPerPixel(
                globeViewStruct.distanceTo(body.x, body.y, body.z), context.getWindow().getHeight()));
    }

    // Accessible \\

    public boolean isShown() {
        return shown;
    }

    public boolean isPlayerInSpace() {
        return playerSpaceFrameStruct != null;
    }

    public SpaceFrameStruct getPlayerFrame() {
        return playerSpaceFrameStruct;
    }

    public SpaceBodyStruct getMiddleBody() {
        return middleSpaceBodyStruct;
    }

    public double getMetersPerUnit() {
        return metersPerUnit;
    }

    public Vector4[] getBodies() {
        return bodies;
    }

    public Vector4 getBody(SpaceBodyStruct spaceBodyStruct) {
        return bodies[spaceBodyStruct.getBodyIndex()];
    }

    public Vector4 getStar() {
        return star;
    }

    public Vector4 getPlayer() {
        return player;
    }

    public Vector4 getPlayerAhead() {
        return playerAhead;
    }
}
