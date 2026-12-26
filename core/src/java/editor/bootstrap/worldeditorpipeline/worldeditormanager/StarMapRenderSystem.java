package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.modelmanager.ModelManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.planet.PlanetRingStruct;
import application.bootstrap.universepipeline.space.SpaceBodyStruct;
import application.bootstrap.universepipeline.spacemanager.SpaceManager;
import application.bootstrap.universepipeline.starmanager.StarManager;
import application.bootstrap.universepipeline.util.PlanetUniformUtility;
import application.bootstrap.worldpipeline.world.GlobeViewStruct;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector3Double;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class StarMapRenderSystem extends SystemPackage {

    /*
     * Draws the star system StarMapSystem placed, one quad over the window:
     * the fixed stars, the star with its glow, the path every planet keeps
     * with the middle one's brighter, and each planet with its own ground from
     * the sky's pictures of it, turned to the hour, lit by its star, its rings
     * drawn as one band that hides what they do on average. Everything stands
     * in view units, the system's north up.
     */

    // Internal
    private MeshManager meshManager;
    private ModelManager modelManager;
    private MaterialManager materialManager;
    private RenderManager renderManager;
    private SpaceManager spaceManager;
    private StarManager starManager;
    private StarMapSystem starMapSystem;

    // Model
    private ModelInstance modelInstance;

    // Scratch
    private Vector4 windowRect;
    private Vector4[] turns;
    private Vector4[] paths;
    private Vector4[] ringSpans;
    private Vector4[] ringColors;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.windowRect = new Vector4(-1f, -1f, 1f, 1f);
        this.turns = PlanetUniformUtility.createVectors(UniverseSetting.SPACE_TURN_ROWS);
        this.paths = PlanetUniformUtility.createVectors(UniverseSetting.SPACE_MAX_BODIES);
        this.ringSpans = PlanetUniformUtility.createVectors(UniverseSetting.SPACE_MAX_BODIES);
        this.ringColors = PlanetUniformUtility.createVectors(UniverseSetting.SPACE_MAX_BODIES);
    }

    @Override
    protected void get() {

        this.meshManager = get(MeshManager.class);
        this.modelManager = get(ModelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.renderManager = get(RenderManager.class);
        this.spaceManager = get(SpaceManager.class);
        this.starManager = get(StarManager.class);
        this.starMapSystem = get(StarMapSystem.class);
    }

    @Override
    protected void awake() {

        this.modelInstance = modelManager.createModel(
                meshManager.getMeshHandleFromMeshName(WorldEditorSetting.GLOBE_SPACE_MESH),
                materialManager.cloneMaterial(WorldEditorSetting.STAR_MAP_MATERIAL));
        modelInstance.getMaterial().setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_VIEW_RECT, windowRect);
    }

    // Render \\

    public void render(
            WindowInstance windowInstance,
            FBOInstance fboInstance,
            int depth,
            GlobeViewStruct globeViewStruct,
            boolean stars,
            boolean sun) {

        ObjectArrayList<SpaceBodyStruct> spaceBodyStructs = spaceManager.getBodies();
        MaterialInstance materialInstance = modelInstance.getMaterial();

        for (int i = 0; i < spaceBodyStructs.size(); i++)
            packBody(i, spaceBodyStructs.get(i));

        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_CAMERA, globeViewStruct.getPosition());
        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_FORWARD, globeViewStruct.getForward());
        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_RIGHT, globeViewStruct.getRight());
        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_UP, globeViewStruct.getUp());
        materialInstance.setUniform(
                WorldEditorSetting.GLOBE_SPACE_UNIFORM_PIXEL_ANGLE,
                (float) globeViewStruct.resolveSpanPerPixel(1.0, windowInstance.getHeight()));
        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_SHOW_STARS, stars ? 1f : 0f);
        materialInstance.setUniform(
                UniverseSetting.UNIFORM_STAR_SKY,
                starManager.resolveSkyTexture(spaceManager.getStarSystem().getPlace()));
        materialInstance.setUniform(WorldEditorSetting.GLOBE_SPACE_UNIFORM_SHOW_SUN, sun ? 1f : 0f);
        materialInstance.setUniform(
                WorldEditorSetting.GLOBE_SPACE_UNIFORM_STAR_COLOR, spaceManager.getStarSystem().getLightColor());
        materialInstance.setUniform(WorldEditorSetting.STAR_MAP_UNIFORM_STAR_BODY, starMapSystem.getStar());
        materialInstance.setUniform(WorldEditorSetting.STAR_MAP_UNIFORM_BODY_COUNT, spaceBodyStructs.size());
        materialInstance.setUniform(
                WorldEditorSetting.STAR_MAP_UNIFORM_MIDDLE_BODY,
                resolveCircling(starMapSystem.getMiddleBody()).getBodyIndex());
        materialInstance.setUniform(WorldEditorSetting.STAR_MAP_UNIFORM_BODIES, starMapSystem.getBodies());
        materialInstance.setUniform(WorldEditorSetting.STAR_MAP_UNIFORM_TURNS, turns);
        materialInstance.setUniform(WorldEditorSetting.STAR_MAP_UNIFORM_PATHS, paths);
        materialInstance.setUniform(WorldEditorSetting.STAR_MAP_UNIFORM_RING_SPANS, ringSpans);
        materialInstance.setUniform(WorldEditorSetting.STAR_MAP_UNIFORM_RING_COLORS, ringColors);
        materialInstance.setUniform(WorldEditorSetting.STAR_MAP_UNIFORM_GLOBES, spaceManager.getGlobeTexture());

        renderManager.pushRenderCall(modelInstance, fboInstance, depth, windowInstance);
    }

    private SpaceBodyStruct resolveCircling(SpaceBodyStruct spaceBodyStruct) {
        return spaceBodyStruct.getParent() == null ? spaceBodyStruct : spaceBodyStruct.getParent();
    }

    private void packBody(int body, SpaceBodyStruct spaceBodyStruct) {

        Vector3Double path = spaceBodyStruct.getPath();
        Matrix3Double globe = spaceBodyStruct.getGlobe();
        int row = body * EngineSetting.AXIS_COUNT;

        paths[body].set(
                (float) path.x, (float) -path.y, (float) (path.z / starMapSystem.getMetersPerUnit()), 0f);

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            int column = axis * EngineSetting.AXIS_COUNT;

            turns[row + axis].set(
                    (float) globe.val[column],
                    (float) globe.val[column + EngineSetting.AXIS_Z],
                    (float) -globe.val[column + EngineSetting.AXIS_Y],
                    0f);
        }

        packRing(body, spaceBodyStruct.getWorldHandle().getRings());
    }

    private void packRing(int body, PlanetRingStruct[] planetRingStructs) {

        float inner = Float.MAX_VALUE;
        float outer = 0f;
        float densest = 0f;
        float cover = 0f;

        for (PlanetRingStruct planetRingStruct : planetRingStructs) {

            inner = Math.min(inner, planetRingStruct.getInnerRadius());
            outer = Math.max(outer, planetRingStruct.getOuterRadius());
            cover += (planetRingStruct.getOuterRadius() - planetRingStruct.getInnerRadius())
                    * planetRingStruct.getOpacity();

            if (planetRingStruct.getOpacity() <= densest)
                continue;

            densest = planetRingStruct.getOpacity();
            PlanetUniformUtility.packVector(planetRingStruct.getColor(), 1f, ringColors[body]);
        }

        ringSpans[body].set(inner, outer, planetRingStructs.length > 0 ? cover / (outer - inner) : 0f, 0f);
    }
}
