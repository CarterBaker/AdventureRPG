package application.bootstrap.renderpipeline.pbo;

import java.nio.ByteBuffer;

import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.pbomanager.PBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.InstancePackage;

public class PBOInstance extends InstancePackage {

    /*
     * Double-buffered pixel-pack buffer. Two slots alternate so capture() reads
     * the slot queued longest ago while queuing a fresh read into the other,
     * of the screen or of a render target, never blocking the CPU. All GL work
     * routes through PBOManager.
     */

    // Internal
    private PBOManager pboManager;

    // Buffers
    private int[] pboHandles;
    private boolean[] pending;
    private int writeSlot;

    // Window
    private WindowInstance windowInstance;
    private int width;
    private int height;

    // Internal \\

    @Override
    protected void create() {

        // Values
        this.pboHandles = new int[RenderSetting.PBO_RING_SIZE];
        this.pending = new boolean[RenderSetting.PBO_RING_SIZE];
    }

    // Constructor \\

    public void constructor(int pboA, int pboB, WindowInstance windowInstance, int width, int height) {

        this.pboHandles[0] = pboA;
        this.pboHandles[1] = pboB;
        this.windowInstance = windowInstance;
        this.width = width;
        this.height = height;
    }

    @Override
    protected void get() {
        this.pboManager = get(PBOManager.class);
    }

    // Capture \\

    public boolean capture(WindowInstance windowInstance, int width, int height, ByteBuffer destination) {
        return pboManager.capture(this, windowInstance, width, height, destination);
    }

    public boolean captureFbo(WindowInstance windowInstance, FBOInstance fboInstance, ByteBuffer destination) {
        return pboManager.captureFbo(this, windowInstance, fboInstance, destination);
    }

    public void queue(WindowInstance windowInstance, int width, int height) {
        pboManager.queue(this, windowInstance, width, height);
    }

    public boolean tryRetrieve(ByteBuffer destination) {
        return pboManager.tryRetrieve(this, destination);
    }

    // Accessible — read and written by PBOManager \\

    public int[] getPboHandles() {
        return pboHandles;
    }

    public void setPboHandles(int pboA, int pboB) {

        this.pboHandles[0] = pboA;
        this.pboHandles[1] = pboB;
    }

    public boolean[] getPending() {
        return pending;
    }

    public int getWriteSlot() {
        return writeSlot;
    }

    public void advanceWriteSlot() {
        writeSlot = 1 - writeSlot;
    }

    public WindowInstance getAllocatedWindow() {
        return windowInstance;
    }

    public void setAllocatedWindow(WindowInstance windowInstance) {
        this.windowInstance = windowInstance;
    }

    public void setSize(int width, int height) {

        this.width = width;
        this.height = height;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }
}