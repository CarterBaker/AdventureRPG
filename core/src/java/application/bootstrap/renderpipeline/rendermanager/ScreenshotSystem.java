package application.bootstrap.renderpipeline.rendermanager;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.imageio.ImageIO;

import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.pbo.PBOInstance;
import application.bootstrap.renderpipeline.pbomanager.PBOManager;
import application.bootstrap.renderpipeline.postprocessingmanager.PostEffectsSystem;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.threadpipeline.thread.ThreadHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.graphics.color.PackedColorUtility;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.settings.KeyBindings;

public class ScreenshotSystem extends SystemPackage {

    /*
     * Takes this window's screenshots: the world as the post effects finish
     * it, photo mode's look included and no menu, HUD or overlay drawn over
     * it, at the window's full size. The Screenshot binding takes one
     * whenever a player is in the world, and photo mode's Take Photo asks
     * for one through request(). The read is queued on the GPU one frame and
     * fetched the next, then written as a PNG to the Screenshots folder of
     * the game's documents on the General thread, so a shot never stalls the
     * frame. Shots asked for while one is still on its way are let go.
     */

    // Internal
    private InputManager inputManager;
    private PlayerManager playerManager;
    private PBOManager pboManager;
    private WindowManager windowManager;
    private PostEffectsSystem postEffectsSystem;
    private ThreadHandle threadHandle;

    // Capture
    private PBOInstance pBOInstance;
    private ByteBuffer readback;
    private boolean requested;
    private boolean queued;
    private int queuedWidth;
    private int queuedHeight;

    // Naming
    private DateTimeFormatter nameFormat;

    // Internal \\

    @Override
    protected void create() {

        // Naming
        this.nameFormat = DateTimeFormatter.ofPattern(RenderSetting.SCREENSHOT_NAME_PATTERN);
    }

    @Override
    protected void get() {

        this.inputManager = get(InputManager.class);
        this.playerManager = get(PlayerManager.class);
        this.pboManager = get(PBOManager.class);
        this.windowManager = get(WindowManager.class);
        this.postEffectsSystem = get(PostEffectsSystem.class);
        this.threadHandle = getThreadHandleFromThreadName(EngineSetting.GENERAL_THREAD_NAME);
    }

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        if (playerManager.hasPlayerForWindow(windowInstance.getWindowID())
                && inputManager.bindingClicked(KeyBindings.SCREENSHOT, windowInstance))
            request();

        if (queued)
            fetch(windowInstance);
        else if (requested)
            queue(windowInstance);
    }

    // Capture \\

    public void request() {
        this.requested = true;
    }

    private void queue(WindowInstance windowInstance) {

        FBOInstance compositeFBOInstance = postEffectsSystem.getCompositeFbo();
        WindowInstance previousWindowInstance = windowManager.enterGLContext(windowInstance);

        if (pBOInstance == null)
            this.pBOInstance = pboManager.createPbo(
                    windowInstance.getGLWindow(), compositeFBOInstance.getWidth(),
                    compositeFBOInstance.getHeight());

        ensureReadback(compositeFBOInstance.getWidth(), compositeFBOInstance.getHeight());
        pBOInstance.captureFbo(windowInstance.getGLWindow(), compositeFBOInstance, readback);
        windowManager.exitGLContext(previousWindowInstance);

        this.requested = false;
        this.queued = true;
        this.queuedWidth = compositeFBOInstance.getWidth();
        this.queuedHeight = compositeFBOInstance.getHeight();
    }

    private void fetch(WindowInstance windowInstance) {

        WindowInstance previousWindowInstance = windowManager.enterGLContext(windowInstance);
        boolean retrieved = pBOInstance.tryRetrieve(readback);

        windowManager.exitGLContext(previousWindowInstance);
        this.queued = false;

        if (!retrieved)
            return;

        BufferedImage image = toImage(queuedWidth, queuedHeight);
        File file = resolveFile();

        executeAsync(threadHandle, () -> write(image, file));
    }

    private void ensureReadback(int width, int height) {

        int length = width * height * EngineSetting.BYTES_PER_PIXEL_BGRA;

        if (readback == null || readback.capacity() < length)
            this.readback = ByteBuffer.allocateDirect(length).order(ByteOrder.nativeOrder());
    }

    private BufferedImage toImage(int width, int height) {

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        int stride = width * EngineSetting.BYTES_PER_PIXEL_BGRA;

        for (int y = 0; y < height; y++) {

            int row = (height - 1 - y) * stride;

            for (int x = 0; x < width; x++) {

                int at = row + x * EngineSetting.BYTES_PER_PIXEL_BGRA;
                int blue = readback.get(at + EngineSetting.BGRA_BLUE_OFFSET) & EngineSetting.UNSIGNED_BYTE_MASK;
                int green = readback.get(at + EngineSetting.BGRA_GREEN_OFFSET) & EngineSetting.UNSIGNED_BYTE_MASK;
                int red = readback.get(at + EngineSetting.BGRA_RED_OFFSET) & EngineSetting.UNSIGNED_BYTE_MASK;

                image.setRGB(x, y, PackedColorUtility.pack(red, green, blue));
            }
        }

        return image;
    }

    // Writing \\

    private File resolveFile() {

        File directory = new File(internal.path, EngineSetting.SCREENSHOT_DIRECTORY);
        String stem = RenderSetting.SCREENSHOT_NAME_PREFIX + LocalDateTime.now().format(nameFormat);
        File file = new File(directory, stem + RenderSetting.SCREENSHOT_EXTENSION);

        for (int copy = RenderSetting.SCREENSHOT_FIRST_COPY; file.exists(); copy++)
            file = new File(directory, stem + RenderSetting.SCREENSHOT_COPY_SEPARATOR + copy
                    + RenderSetting.SCREENSHOT_EXTENSION);

        return file;
    }

    // Worker
    private void write(BufferedImage image, File file) {
        try {

            if (!file.getParentFile().exists() && !file.getParentFile().mkdirs())
                throw new IOException("could not make " + file.getParentFile().getAbsolutePath());

            if (!ImageIO.write(image, RenderSetting.SCREENSHOT_FORMAT, file))
                errorLog("No image writer for format '" + RenderSetting.SCREENSHOT_FORMAT + "'");
            else
                log("Screenshot saved: " + file.getAbsolutePath());
        } catch (IOException e) {
            errorLog("Failed to save screenshot: " + file.getAbsolutePath(), e);
        }
    }
}
