package editor.bootstrap.sceneassetspipeline.sceneassetsmanager;

import application.bootstrap.physicspipeline.raycastmanager.RaycastManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.sceneassetspipeline.SceneAssetsSetting;
import engine.assets.camera.CameraInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;

public class DevSceneAssetsSystem extends SystemPackage {

    /*
     * Feeds the Scene Assets tab from this Dev window while the tab watches
     * it and this window holds the scene. A few times a second it casts the
     * ray through the middle of the view, the crosshair, and hands the block
     * it lands on to SceneAssetsManager; about once a second it casts a grid
     * of SCENE_ASSETS_SCAN_COLUMNS by SCENE_ASSETS_SCAN_ROWS rays evenly
     * across the view and hands every block they land on, so what is seen is
     * what the window shows. Every ray reuses one cast and two vectors, so
     * watching allocates nothing.
     */

    // Internal
    private SceneAssetsManager sceneAssetsManager;
    private RaycastManager raycastManager;
    private WorldSystem worldSystem;

    // Rays
    private BlockCastStruct blockCastStruct;
    private Vector3 rayOrigin;
    private Vector3 rayDirection;

    // Timing
    private float pickElapsed;
    private float scanElapsed;

    // Internal \\

    @Override
    protected void create() {

        // Rays
        this.blockCastStruct = new BlockCastStruct();
        this.rayOrigin = new Vector3();
        this.rayDirection = new Vector3();

        // Timing
        this.pickElapsed = SceneAssetsSetting.SCENE_ASSETS_PICK_SECONDS;
        this.scanElapsed = SceneAssetsSetting.SCENE_ASSETS_SCAN_SECONDS;
    }

    @Override
    protected void get() {

        this.sceneAssetsManager = get(SceneAssetsManager.class);
        this.raycastManager = get(RaycastManager.class);
        this.worldSystem = get(WorldSystem.class);
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();
        GridInstance gridInstance = worldSystem.getGridInstance();
        CameraInstance cameraInstance = windowInstance.getActiveCamera();

        if (gridInstance == null || cameraInstance == null || !sceneAssetsManager.claim(windowInstance.getWindowID()))
            return;

        float deltaTime = internal.getDeltaTime();

        this.pickElapsed += deltaTime;
        this.scanElapsed += deltaTime;

        if (pickElapsed >= SceneAssetsSetting.SCENE_ASSETS_PICK_SECONDS) {
            this.pickElapsed = 0f;
            castThrough(gridInstance, cameraInstance, 0f, 0f);
            sceneAssetsManager.showPointed(gridInstance.getWorldHandle(), blockCastStruct);
        }

        if (scanElapsed >= SceneAssetsSetting.SCENE_ASSETS_SCAN_SECONDS) {
            this.scanElapsed = 0f;
            scan(gridInstance, cameraInstance);
        }
    }

    private void scan(GridInstance gridInstance, CameraInstance cameraInstance) {

        sceneAssetsManager.beginScan(gridInstance.getWorldHandle());

        for (int row = 0; row < SceneAssetsSetting.SCENE_ASSETS_SCAN_ROWS; row++)
            for (int column = 0; column < SceneAssetsSetting.SCENE_ASSETS_SCAN_COLUMNS; column++) {

                castThrough(gridInstance, cameraInstance,
                        toDeviceCoordinate(column, SceneAssetsSetting.SCENE_ASSETS_SCAN_COLUMNS),
                        toDeviceCoordinate(row, SceneAssetsSetting.SCENE_ASSETS_SCAN_ROWS));
                sceneAssetsManager.addSeen(blockCastStruct);
            }

        sceneAssetsManager.endScan();
    }

    private float toDeviceCoordinate(int cell, int cells) {
        return (EngineSetting.SIGNED_UNIT_SPAN * cell + 1f) / cells - 1f;
    }

    private void castThrough(GridInstance gridInstance, CameraInstance cameraInstance, float deviceX, float deviceY) {

        cameraInstance.getPickRay(deviceX, deviceY, rayOrigin, rayDirection);
        raycastManager.castBlock(gridInstance.getActiveChunkCoordinate(), rayOrigin, rayDirection,
                SceneAssetsSetting.SCENE_ASSETS_SCAN_DISTANCE, blockCastStruct);
    }
}
