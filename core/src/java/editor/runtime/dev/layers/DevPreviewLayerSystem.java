package editor.runtime.dev.layers;

import application.runtime.npc.NpcSystem;
import application.runtime.player.PlayerRenderSystem;
import application.runtime.projectile.ProjectileSystem;
import application.runtime.sound.SoundListenerSystem;
import application.runtime.vehicle.VehicleSystem;
import editor.bootstrap.recorderpipeline.recordermanager.RecorderManager;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import engine.root.SystemPackage;

public class DevPreviewLayerSystem extends SystemPackage {

    /*
     * Shows in this Dev window what the Preview's layer eyes leave open, as a
     * painting tool's eyes show its layers: each frame it hands every channel
     * drawn or heard on its own whether it is shown to the window's system
     * that draws or hears it, live or played from the timeline alike. The
     * recorder's puppets of a hidden channel are never played (a hidden
     * channel is not one the session plays) and its interface is left out by
     * DevRecorderOverlaySystem.
     */

    // Internal
    private RecorderManager recorderManager;
    private PlayerRenderSystem playerRenderSystem;
    private NpcSystem npcSystem;
    private ProjectileSystem projectileSystem;
    private VehicleSystem vehicleSystem;
    private SoundListenerSystem soundListenerSystem;

    // Base \\

    @Override
    protected void get() {
        this.recorderManager = get(RecorderManager.class);
        this.playerRenderSystem = get(PlayerRenderSystem.class);
        this.npcSystem = get(NpcSystem.class);
        this.projectileSystem = get(ProjectileSystem.class);
        this.vehicleSystem = get(VehicleSystem.class);
        this.soundListenerSystem = get(SoundListenerSystem.class);
    }

    // Update \\

    @Override
    protected void update() {
        playerRenderSystem.setShown(recorderManager.isShownInPreview(RecorderChannel.PLAYER));
        npcSystem.setShown(recorderManager.isShownInPreview(RecorderChannel.CHARACTERS));
        projectileSystem.setShown(recorderManager.isShownInPreview(RecorderChannel.ITEMS));
        vehicleSystem.setShown(recorderManager.isShownInPreview(RecorderChannel.VEHICLES));
        soundListenerSystem.setSilenced(!recorderManager.isShownInPreview(RecorderChannel.SOUND));
    }
}
