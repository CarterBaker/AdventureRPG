package application.bootstrap.progressionpipeline.progressionmanager;

import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.pass.PassInstance;
import application.bootstrap.shaderpipeline.passmanager.PassManager;
import application.bootstrap.shaderpipeline.spritemanager.SpriteManager;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector4;

public class ThermalSystem extends SystemPackage {

    /*
     * Shows this window's player how cold or hot it is getting before either hurts it. Its own fullscreen pass, drawn
     * above the scene and below the vitality pass and every menu, grows frost and snowflakes in from the edges as
     * cold gets into the body, and in heat runs sweat down from the top and then raises flames from the bottom, each
     * whole just past the point where harm begins. The strength follows the body's thermal stress smoothly, and
     * nothing is drawn while there is none.
     */

    // Internal
    private PlayerManager playerManager;
    private PassManager passManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;
    private SpriteManager spriteManager;

    // Render Target
    private PassInstance thermalPassInstance;
    private FBOInstance thermalFBOInstance;

    // State
    private float stress;
    private float time;

    // Scratch
    private Vector4 thermal;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.thermal = new Vector4();
    }

    @Override
    protected void get() {

        // Internal
        this.playerManager = get(PlayerManager.class);
        this.passManager = get(PassManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
        this.spriteManager = get(SpriteManager.class);
    }

    @Override
    protected void awake() {

        // Render Target
        this.thermalPassInstance = passManager.clonePass(RenderSetting.PASS_THERMAL);
        this.thermalFBOInstance = fboManager.cloneFbo(RenderSetting.FBO_THERMAL, context.getWindow());

        showPicture(ProgressionSetting.UNIFORM_FROST_TEXTURE, ProgressionSetting.SPRITE_FROST);
        showPicture(ProgressionSetting.UNIFORM_FLAME_TEXTURE, ProgressionSetting.SPRITE_FLAME_NOISE);
        showPicture(ProgressionSetting.UNIFORM_THERMAL_FLAKE_TEXTURE, ProgressionSetting.SPRITE_SNOWFLAKE);
        showPicture(ProgressionSetting.UNIFORM_SWEAT_TEXTURE, ProgressionSetting.SPRITE_SWEAT_DROP);
    }

    @Override
    protected void update() {

        float deltaTime = internal.getDeltaTime();
        int windowID = context.getWindow().getWindowID();
        float targetStress = playerManager.hasPlayerForWindow(windowID)
                ? playerManager.getPlayerForWindow(windowID).getStatisticsHandle().getThermalStress()
                : 0f;

        time = (time + deltaTime) % ProgressionSetting.THERMAL_TIME_PERIOD;
        stress += (targetStress - stress)
                * (1f - (float) Math.exp(-ProgressionSetting.THERMAL_EASE_RATE * deltaTime));
    }

    @Override
    protected void lateUpdate() {

        thermal.set(
                resolveStrength(-stress, ProgressionSetting.THERMAL_COLD_START, ProgressionSetting.THERMAL_COLD_FULL),
                resolveStrength(stress, ProgressionSetting.THERMAL_HEAT_START, ProgressionSetting.THERMAL_HEAT_FULL),
                resolveStrength(stress, ProgressionSetting.THERMAL_SWEAT_START, ProgressionSetting.THERMAL_SWEAT_FULL),
                time);

        if (thermal.x < ProgressionSetting.THERMAL_VISIBLE_THRESHOLD
                && thermal.z < ProgressionSetting.THERMAL_VISIBLE_THRESHOLD)
            return;

        thermalPassInstance.getModelInstance().getMaterial().setUniform(ProgressionSetting.UNIFORM_THERMAL, thermal);
        renderManager.pushRenderCall(
                thermalPassInstance.getModelInstance(),
                thermalFBOInstance,
                RenderSetting.PASS_DRAW_DEPTH,
                context.getWindow());
        fboRenderSystem.pushFbo(thermalFBOInstance, RenderSetting.LAYER_THERMAL, context.getWindow());
    }

    // Utility \\

    private void showPicture(String uniformName, String spriteName) {

        MaterialInstance materialInstance = thermalPassInstance.getModelInstance().getMaterial();

        materialInstance.setUniform(
                uniformName, spriteManager.getSpriteHandleFromSpriteName(spriteName).getGpuHandle());
    }

    private float resolveStrength(float stress, float start, float full) {
        return Math.max(0f, Math.min(1f, (stress - start) / (full - start)));
    }
}
