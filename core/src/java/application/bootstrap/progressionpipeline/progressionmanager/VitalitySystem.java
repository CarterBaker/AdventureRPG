package application.bootstrap.progressionpipeline.progressionmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.entitypipeline.statistics.StatisticsHandle;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.pass.PassInstance;
import application.bootstrap.shaderpipeline.passmanager.PassManager;
import application.bootstrap.soundpipeline.soundcue.SoundLoopInstance;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.soundpipeline.soundmanager.SoundListenerSystem;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector4;

public class VitalitySystem extends SystemPackage {

    /*
     * Shows this window's player how close to death it stands, since its
     * health is never shown outright. Its own fullscreen pass, drawn on its
     * own layer above the scene and below every menu, closes a darkness in
     * from the edges of sight once health falls below a share — easing in,
     * half shut deep into a fight, all but black on the brink and wholly black
     * at death, and part of the way as a held breath runs out, so a drowning
     * dims before it hurts — and draws bloodshot veins creeping in from the
     * edges while fresh bleeding lasts, so a cut reads at a glance and every
     * other hurt only darkens. A level gained flashes a glow in from the edges, white for the
     * virtuous, grey between and black for the wicked, fading over a few
     * seconds. Each effect follows its target smoothly, and nothing is drawn
     * while all of them are clear. The darkness is heard as a heartbeat,
     * louder the nearer death, while this window is the one heard and not
     * pinned quiet.
     */

    // Internal
    private PlayerManager playerManager;
    private ProgressionManager progressionManager;
    private PassManager passManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;
    private SoundCueManager soundCueManager;
    private SoundListenerSystem soundListenerSystem;

    // Render Target
    private PassInstance vitalityPassInstance;
    private FBOInstance vitalityFBOInstance;

    // Effects
    private float darkness;
    private float bleed;
    private float glow;
    private float time;

    // Level Up
    private EntityInstance watchedPlayerEntityInstance;
    private int seenLevelUps;

    // Heartbeat
    private SoundLoopInstance heartbeatSoundLoopInstance;

    // Uniforms
    private Vector4 vitality;
    private Vector3 glowColor;

    // Internal \\

    @Override
    protected void create() {

        // Uniforms
        this.vitality = new Vector4();
        this.glowColor = new Vector3();
    }

    @Override
    protected void get() {

        this.playerManager = get(PlayerManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.passManager = get(PassManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
        this.soundCueManager = get(SoundCueManager.class);
        this.soundListenerSystem = get(SoundListenerSystem.class);
    }

    @Override
    protected void awake() {

        this.vitalityPassInstance = passManager.clonePass(RenderSetting.PASS_VITALITY);
        this.vitalityFBOInstance = fboManager.cloneFbo(RenderSetting.FBO_VITALITY, context.getWindow());
        this.heartbeatSoundLoopInstance = create(SoundLoopInstance.class);
        heartbeatSoundLoopInstance.constructor(
                soundCueManager.getCueIDFromCueName(ProgressionSetting.SOUND_CUE_HEARTBEAT));
    }

    @Override
    protected void dispose() {
        heartbeatSoundLoopInstance.stop();
    }

    @Override
    protected void update() {

        float deltaTime = internal.getDeltaTime();
        int windowID = context.getWindow().getWindowID();
        EntityInstance playerEntityInstance = playerManager.hasPlayerForWindow(windowID)
                ? playerManager.getPlayerForWindow(windowID)
                : null;

        time = (time + deltaTime) % ProgressionSetting.VITALITY_TIME_PERIOD;

        if (playerEntityInstance == null) {
            approach(0f, 0f, deltaTime);
            glow = Math.max(0f, glow - deltaTime / ProgressionSetting.VITALITY_GLOW_SECONDS);
            heartbeatSoundLoopInstance.hold(0f);
            return;
        }

        StatisticsHandle statisticsHandle = playerEntityInstance.getStatisticsHandle();

        approach(
                Math.max(
                        resolveDarkness(statisticsHandle),
                        resolveBreathDarkness(playerEntityInstance.getEntityStateHandle())),
                statisticsHandle.getBleed(), deltaTime);
        updateGlow(playerEntityInstance, deltaTime);
        heartbeatSoundLoopInstance.hold(soundListenerSystem.isAmbientHere() ? darkness : 0f);
    }

    @Override
    protected void lateUpdate() {

        if (darkness < ProgressionSetting.VITALITY_VISIBLE_THRESHOLD
                && bleed < ProgressionSetting.VITALITY_VISIBLE_THRESHOLD
                && glow < ProgressionSetting.VITALITY_VISIBLE_THRESHOLD)
            return;

        MaterialInstance materialInstance = vitalityPassInstance.getModelInstance().getMaterial();

        materialInstance.setUniform(ProgressionSetting.UNIFORM_VITALITY, vitality.set(darkness, bleed, glow, time));
        materialInstance.setUniform(ProgressionSetting.UNIFORM_VITALITY_GLOW_COLOR, glowColor);

        renderManager.pushRenderCall(
                vitalityPassInstance.getModelInstance(),
                vitalityFBOInstance,
                RenderSetting.PASS_DRAW_DEPTH,
                context.getWindow());
        fboRenderSystem.pushFbo(vitalityFBOInstance, RenderSetting.LAYER_VITALITY, context.getWindow());
    }

    // Darkness \\

    private float resolveDarkness(StatisticsHandle statisticsHandle) {

        if (statisticsHandle.isDefeated())
            return 1f;

        float closing = (ProgressionSetting.VITALITY_DARKNESS_START - statisticsHandle.getHealth())
                / ProgressionSetting.VITALITY_DARKNESS_START;

        return (float) Math.pow(Math.max(0f, Math.min(1f, closing)), ProgressionSetting.VITALITY_DARKNESS_EASE);
    }

    private float resolveBreathDarkness(EntityStateHandle entityStateHandle) {

        float closing = (ProgressionSetting.VITALITY_BREATH_DARKNESS_START - entityStateHandle.getBreath())
                / ProgressionSetting.VITALITY_BREATH_DARKNESS_START;

        return Math.max(0f, Math.min(1f, closing)) * ProgressionSetting.VITALITY_BREATH_DARKNESS_MAX;
    }

    private void approach(float targetDarkness, float targetBleed, float deltaTime) {

        darkness += (targetDarkness - darkness)
                * (1f - (float) Math.exp(-ProgressionSetting.VITALITY_DARKNESS_RATE * deltaTime));
        bleed += (targetBleed - bleed) * (1f - (float) Math.exp(-ProgressionSetting.VITALITY_BLEED_RATE * deltaTime));
    }

    // Glow \\

    private void updateGlow(EntityInstance playerEntityInstance, float deltaTime) {

        int levelUps = playerEntityInstance.getProgressionHandle().getLevelUps();

        if (playerEntityInstance != watchedPlayerEntityInstance || levelUps < seenLevelUps) {
            watchedPlayerEntityInstance = playerEntityInstance;
            seenLevelUps = levelUps;
        }

        glow = Math.max(0f, glow - deltaTime / ProgressionSetting.VITALITY_GLOW_SECONDS);

        if (levelUps == seenLevelUps)
            return;

        float shade = (progressionManager.getMoralityShade(playerEntityInstance) + 1f) * EngineSetting.HALF;

        seenLevelUps = levelUps;
        glow = ProgressionSetting.VITALITY_FULL;
        glowColor.set(shade, shade, shade);
    }
}
