package application.bootstrap.vehiclepipeline.vehicle;

import application.bootstrap.soundpipeline.soundcue.SoundLoopInstance;
import engine.root.InstancePackage;

public class VehicleSoundInstance extends InstancePackage {

    /*
     * What one vehicle is heard by: the loops of its hull, its wake, its sails and its rigging, held by
     * VehicleSoundBranch, which makes it when the vehicle enters the world, every frame it floats, and how long until
     * its hull may sound against the ground again.
     */

    // Loops
    private SoundLoopInstance hullSoundLoopInstance;
    private SoundLoopInstance wakeSoundLoopInstance;
    private SoundLoopInstance sailSoundLoopInstance;
    private SoundLoopInstance riggingSoundLoopInstance;

    // Ground
    private float groundCooldown;

    // Constructor \\

    public void constructor(
            SoundLoopInstance hullSoundLoopInstance,
            SoundLoopInstance wakeSoundLoopInstance,
            SoundLoopInstance sailSoundLoopInstance,
            SoundLoopInstance riggingSoundLoopInstance) {

        // Loops
        this.hullSoundLoopInstance = hullSoundLoopInstance;
        this.wakeSoundLoopInstance = wakeSoundLoopInstance;
        this.sailSoundLoopInstance = sailSoundLoopInstance;
        this.riggingSoundLoopInstance = riggingSoundLoopInstance;

        // Ground
        this.groundCooldown = 0f;
    }

    // Accessible \\

    public SoundLoopInstance getHullLoop() {
        return hullSoundLoopInstance;
    }

    public SoundLoopInstance getWakeLoop() {
        return wakeSoundLoopInstance;
    }

    public SoundLoopInstance getSailLoop() {
        return sailSoundLoopInstance;
    }

    public SoundLoopInstance getRiggingLoop() {
        return riggingSoundLoopInstance;
    }

    public float getGroundCooldown() {
        return groundCooldown;
    }

    public void setGroundCooldown(float groundCooldown) {
        this.groundCooldown = groundCooldown;
    }
}
