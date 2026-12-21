package engine.root;

import java.util.concurrent.Future;

import application.kernel.frameratepipeline.frameratemanager.FrameRateManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.kernelpipeline.kernelmanager.KernelManager;
import application.kernel.profilerpipeline.profilermanager.ProfilerManager;
import application.kernel.threadpipeline.thread.ThreadHandle;
import application.kernel.threadpipeline.threadmanager.ThreadManager;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.assets.camera.CameraData;
import engine.assets.camera.CameraInstance;
import engine.assets.camera.OrthographicCameraData;
import engine.assets.camera.OrthographicCameraInstance;

public abstract class EngineUtility {

    /*
     * Static base for every *Utility class. Provides engine-wide logging and
     * throwException(), and holds the kernel managers assigned during their
     * awake() so thread submission and camera creation are reachable without
     * passing the engine around, letting them go once the engine's
     * application has ended.
     */

    // Internal \\

    // Instance
    protected static final UtilityPackage UTILITY = new UtilityPackage() {
    };

    // Internal
    static EnginePackage engine;
    static InputManager inputManager;
    static ThreadManager threadManager;
    static KernelManager kernelManager;
    static WindowManager windowManager;
    static FrameRateManager frameRateManager;
    static ProfilerManager profilerManager;

    public static void assignInputManager(InputManager inputInputManager) {

        if (inputManager != null)
            throwException("Illegal reassignment of input manager attempted during runtime");

        inputManager = inputInputManager;
    }

    public static void assignThreadManager(ThreadManager inputThreadManager) {

        if (threadManager != null)
            throwException("Illegal reassignment of thread manager attempted during runtime");

        threadManager = inputThreadManager;
    }

    public static void assignKernelManager(KernelManager inputKernelManager) {

        if (kernelManager != null)
            throwException("Illegal reassignment of kernel manager attempted during runtime");

        kernelManager = inputKernelManager;
    }

    public static void assignWindowManager(WindowManager inputWindowManager) {

        if (windowManager != null)
            throwException("Illegal reassignment of window manager attempted during runtime");

        windowManager = inputWindowManager;
    }

    public static void assignFrameRateManager(FrameRateManager inputFrameRateManager) {

        if (frameRateManager != null)
            throwException("Illegal reassignment of frame rate manager attempted during runtime");

        frameRateManager = inputFrameRateManager;
    }

    public static void assignProfilerManager(ProfilerManager inputProfilerManager) {

        if (profilerManager != null)
            throwException("Illegal reassignment of profiler manager attempted during runtime");

        profilerManager = inputProfilerManager;
    }

    static void detachEngine() {

        engine = null;
        inputManager = null;
        threadManager = null;
        kernelManager = null;
        windowManager = null;
        frameRateManager = null;
        profilerManager = null;
    }

    // Thread \\

    static ThreadHandle getThreadHandle(String threadName) {
        return threadManager.getThreadHandleFromThreadName(threadName);
    }

    static Future<?> executeAsync(ThreadHandle threadHandle, Runnable task) {
        return threadManager.executeAsync(threadHandle, task);
    }

    // Camera \\

    static CameraInstance createCamera(float fov, float width, float height) {

        CameraInstance cameraInstance = engine.createInstance(CameraInstance.class);

        cameraInstance.constructor(new CameraData(fov, width, height));

        return cameraInstance;
    }

    static OrthographicCameraInstance createOrthographicCamera(float width, float height) {

        OrthographicCameraInstance orthographicCameraInstance = engine.createInstance(OrthographicCameraInstance.class);

        orthographicCameraInstance.constructor(new OrthographicCameraData(width, height));

        return orthographicCameraInstance;
    }

    // Debug \\

    public static void debug() {
        UTILITY.debug();
    }

    public static void debug(Object input) {
        UTILITY.debug(input);
    }

    public static void timeStampDebug(Object input) {
        UTILITY.timeStampDebug(input);
    }

    // Log \\

    public static void log(Object input) {
        UTILITY.log(input);
    }

    public static void errorLog(Object input) {
        UTILITY.errorLog(input);
    }

    public static void timeStampLog(Object input) {
        UTILITY.timeStampLog(input);
    }

    // Exception Handling \\

    public static <T> T throwException() {
        return UTILITY.throwException();
    }

    public static <T> T throwException(String message) {
        return UTILITY.throwException(message);
    }

    public static <T> T throwException(Throwable cause) {
        return UTILITY.throwException(cause);
    }

    public static <T> T throwException(String message, Throwable cause) {
        return UTILITY.throwException(message, cause);
    }

    public static <T> T throwException(Object input) {
        return UTILITY.throwException(input);
    }

    public static <T> T throwException(Object input, Throwable cause) {
        return UTILITY.throwException(input, cause);
    }
}