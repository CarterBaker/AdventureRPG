package engine.root;

import java.io.File;
import java.util.concurrent.Future;
import java.util.function.Consumer;

import application.kernel.profilerpipeline.profiler.ProfilerPhase;
import application.kernel.threadpipeline.thread.ThreadHandle;
import application.kernel.windowpipeline.window.WindowData;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.assets.camera.CameraInstance;
import engine.assets.camera.OrthographicCameraInstance;
import engine.settings.Settings;
import engine.util.io.AssetManifestStruct;
import engine.util.log.LogUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class EnginePackage extends ManagerPackage {

    /*
     * Root of the system hierarchy. Drives the game loop, the engine state
     * machine and the engine registry, and propagates every lifecycle phase to
     * its systems and to each active context. Contexts created with a crash
     * listener run inside an isolation boundary, so a failure stops only that
     * context while the engine keeps running. Once its application has
     * ended, the engine detaches its kernel so another engine can run after
     * it in the same JVM. A start the player turns back from is abandoned,
     * which ends the process before anything is disposed or saved. Every
     * loader queues only the assets the engine's asset manifest admits.
     */

    // Core
    static final ThreadLocal<EngineStruct> ENGINE_STRUCT = new ThreadLocal<>();
    static final ThreadLocal<ContextPackage> ISOLATION_BOUNDARY = new ThreadLocal<>();

    // Root
    public final File path;
    public final File settingsFile;
    public final WindowPlatform windowPlatform;

    // Internal
    private EngineState engineState;
    private AssetManifestStruct assetManifestStruct;

    // System Management
    Object2ObjectLinkedOpenHashMap<Class<?>, SystemPackage> internalRegistry;

    // Context Management
    private ObjectArrayList<ContextPackage> pendingContextList;
    private ObjectArrayList<ContextPackage> activeContextList;
    private ContextPackage[] contextArray;

    // Timing
    private long frameCount;
    private float deltaTime;
    private float fixedInterval;
    private float elapsedTime;
    private int maxSteps;
    private long frameTimeMillis;
    private long frameTimeOffsetMillis;

    // Fixed Clock
    private boolean fixedClock;
    private float fixedFrameSeconds;
    private double fixedTimeMillis;

    // Internal \\

    EnginePackage() {

        super(ENGINE_STRUCT.get() != null ? ENGINE_STRUCT.get().settings : null);

        EngineStruct engineStruct = ENGINE_STRUCT.get();

        if (engineStruct == null)
            throwException("Engine must be created via EnginePackage.setupConstructor()");

        // Root
        this.path = engineStruct.path;
        this.settingsFile = engineStruct.settingsFile;
        this.windowPlatform = engineStruct.windowPlatform;

        // Internal
        this.engineState = EngineState.KERNEL;
        EngineUtility.engine = this;

        // System Management
        this.internalRegistry = new Object2ObjectLinkedOpenHashMap<>();

        // Context Management
        this.pendingContextList = new ObjectArrayList<>();
        this.activeContextList = new ObjectArrayList<>();
        this.contextArray = new ContextPackage[0];

        // Timing
        this.fixedInterval = EngineSetting.FIXED_TIME_STEP;
        this.maxSteps = EngineSetting.MAX_FIXED_STEPS_PER_FRAME;
    }

    static final class EngineStruct extends StructPackage {

        /*
         * Carries the root references through to EnginePackage during
         * reflective construction.
         */

        // Internal
        final Settings settings;
        final File settingsFile;
        final File path;
        final WindowPlatform windowPlatform;

        // Internal \\

        EngineStruct(
                Settings settings,
                File settingsFile,
                File path,
                WindowPlatform windowPlatform) {

            // Identity
            this.settings = settings;
            this.settingsFile = settingsFile;
            this.path = path;
            this.windowPlatform = windowPlatform;
        }
    }

    public static void setupConstructor(
            Settings settings,
            File settingsFile,
            File path,
            WindowPlatform windowPlatform) {
        ENGINE_STRUCT.set(
                new EngineStruct(
                        settings,
                        settingsFile,
                        path,
                        windowPlatform));
    }

    // Engine State \\

    final void setInternalState(EngineState target) {
        this.engineState = target;
    }

    // System Context \\

    @Override
    final void setContext(SystemContext systemContext) {
        this.internalSystemContext = systemContext;
    }

    @Override
    boolean verifyContext(SystemContext systemContext) {

        this.setContext(systemContext);

        return true;
    }

    // System Retrieval \\

    @SuppressWarnings("unchecked")
    final <T> T get(boolean bypass, Class<T> type) {

        if (!bypass && this.getContext() != SystemContext.GET)
            throwException(
                    "Get called outside GET phase.\n" +
                            "Requested: " + type.getSimpleName() + "\n" +
                            "Current process: " + this.getContext());

        T systemPackage = (T) this.internalRegistry.get(type);

        if (systemPackage == null)
            throwException(
                    "System not found in registry.\n" +
                            "Requested type: " + type.getSimpleName() + "\n" +
                            "This system either doesn't exist, hasn't been created yet, or was already released.");

        return systemPackage;
    }

    public final <T> T getUnchecked(Class<T> type) {
        return get(true, type);
    }

    public final <T> T getUnchecked(ContextPackage context, Class<T> type) {

        if (context != null) {

            T local = context.getLocal(type);

            if (local != null)
                return local;
        }

        return get(true, type);
    }

    // Context Management \\

    public <T extends ContextPackage> T createContext(Class<T> contextClass, WindowInstance windowInstance) {
        return createContext(contextClass, windowInstance, null);
    }

    public <T extends ContextPackage> T createContext(
            Class<T> contextClass,
            WindowInstance windowInstance,
            Runnable crashListener) {

        if (windowInstance == null)
            throwException("createContext() requires a WindowInstance — null was passed.");

        if (windowInstance.hasContext())
            throwException(
                    "Window is already paired with a context.\n" +
                            "Window ID: " + windowInstance.getWindowID() + "\n" +
                            "Existing context: " + windowInstance.getContext().getClass().getSimpleName());

        try {
            SystemPackage.setupConstructor(this.settings, this, this);

            var constructor = contextClass.getDeclaredConstructor();
            T context = constructor.newInstance();

            context.pendingStart = true;
            context.setCrashListener(crashListener);
            context.setWindow(windowInstance);
            windowInstance.setContext(context);

            this.pendingContextList.add(context);

            primeContextLifecycle(context);
            return context;
        } catch (Exception e) {
            throw new InternalException("Failed to create context: " + contextClass.getSimpleName(), e);
        } finally {
            this.windowPlatform.restoreMainContext();
            SystemPackage.SYSTEM_STRUCT.remove();
        }
    }

    private void primeContextLifecycle(ContextPackage context) {

        SystemContext previousSystemContext = this.internalSystemContext;

        this.windowPlatform.makeContextCurrent(context.getWindow().getGLWindow());
        EngineUtility.windowManager.beginContextWindow(context.getWindow());

        try {
            this.internalSystemContext = SystemContext.CREATE;
            runContextPhase(context, ContextPackage::internalCreate);

            this.internalSystemContext = SystemContext.GET;
            runContextPhase(context, ContextPackage::internalGet);

            this.internalSystemContext = SystemContext.AWAKE;
            runContextPhase(context, ContextPackage::internalAwake);

            this.internalSystemContext = SystemContext.RELEASE;
            runContextPhase(context, ContextPackage::internalRelease);
        }
        finally {
            EngineUtility.windowManager.endContextWindow();
            this.windowPlatform.restoreMainContext();
            this.internalSystemContext = previousSystemContext;
        }
    }

    public void destroyContext(ContextPackage context) {

        runIsolated(context, ContextPackage::internalDispose);

        WindowInstance windowInstance = context.getWindow();

        if (windowInstance != null)
            windowInstance.setContext(null);

        this.pendingContextList.remove(context);
        this.activeContextList.remove(context);
        this.cacheContextArray();
    }

    private void flushPendingContexts() {

        if (this.pendingContextList.isEmpty())
            return;

        for (int i = 0; i < this.pendingContextList.size(); i++) {

            ContextPackage context = this.pendingContextList.get(i);

            context.pendingStart = false;
            this.windowPlatform.makeContextCurrent(context.getWindow().getGLWindow());
            EngineUtility.windowManager.beginContextWindow(context.getWindow());

            try {
                runContextPhase(context, ContextPackage::internalStart);
            }

            finally {
                EngineUtility.windowManager.endContextWindow();
                this.windowPlatform.restoreMainContext();
            }

            this.activeContextList.add(context);
        }

        this.pendingContextList.clear();
        this.cacheContextArray();
    }

    private void flushCrashedContexts() {

        ContextPackage[] contexts = this.contextArray;

        for (int i = 0; i < contexts.length; i++) {

            ContextPackage context = contexts[i];

            if (context.isCrashed() && this.activeContextList.contains(context))
                context.notifyCrashListener();
        }
    }

    private void cacheContextArray() {
        this.contextArray = this.activeContextList.toArray(new ContextPackage[0]);
    }

    private void runActiveContexts(Consumer<ContextPackage> phase) {

        ContextPackage[] contexts = this.contextArray;

        for (int i = 0; i < contexts.length; i++) {

            EngineUtility.windowManager.beginContextWindow(contexts[i].getWindow());

            try {
                runContextPhase(contexts[i], phase);
            }

            finally {
                EngineUtility.windowManager.endContextWindow();
            }
        }

        this.windowPlatform.restoreMainContext();
    }

    // Isolation \\

    public final void isolate(ContextPackage context, Runnable work) {

        if (context == null) {
            work.run();
            return;
        }

        runContextPhase(context, isolatedContext -> work.run());
    }

    public final Runnable isolateAsync(Runnable task) {

        ContextPackage context = ISOLATION_BOUNDARY.get();

        if (context == null)
            return task;

        return () -> isolate(context, task);
    }

    private void runContextPhase(ContextPackage context, Consumer<ContextPackage> phase) {
        if (!context.isCrashed())
            runIsolated(context, phase);
    }

    private void runIsolated(ContextPackage context, Consumer<ContextPackage> work) {

        if (!context.isIsolated()) {
            work.accept(context);
            return;
        }

        ContextPackage previousBoundary = ISOLATION_BOUNDARY.get();

        ISOLATION_BOUNDARY.set(context);

        try {
            work.accept(context);
        }

        catch (Throwable failure) {
            context.crash(failure);
        }

        finally {
            ISOLATION_BOUNDARY.set(previousBoundary);
        }
    }

    // Thread Management \\

    @Override
    protected final ThreadHandle getThreadHandleFromThreadName(String threadName) {
        return EngineUtility.getThreadHandle(threadName);
    }

    // Submit \\

    @Override
    protected final Future<?> executeAsync(ThreadHandle threadHandle, Runnable task) {
        return EngineUtility.executeAsync(threadHandle, task);
    }

    // Game State \\

    public final void execute(float delta) {

        if (fixedClock) {
            this.deltaTime = fixedFrameSeconds;
            this.fixedTimeMillis += fixedFrameSeconds * EngineSetting.MILLIS_PER_SECOND;
        } else
            this.deltaTime = delta;

        execute();
    }

    private void execute() {
        switch (engineState) {
            case KERNEL -> this.kernelCycle();
            case BOOTSTRAP -> this.bootstrapCycle();
            case CREATE -> this.createCycle();
            case START -> this.startCycle();
            case UPDATE -> this.updateCycle();
            case EXIT -> this.exitCycle();
        }
    }

    private final void kernelCycle() {

        this.internalKernel();
        preFrameCycle(EngineState.BOOTSTRAP);
    }

    private final void bootstrapCycle() {

        this.internalBootstrap();
        this.createGameWindow();
        preFrameCycle(EngineState.CREATE);
    }

    private final void preFrameCycle(EngineState nextState) {

        this.preGet();
        this.preAwake();
        this.preRelease();
        this.setInternalState(nextState);
        this.execute();
    }

    private final void createCycle() {

        this.internalCreate();
        this.internalGet();
        this.internalAwake();
        this.internalRelease();
        this.setInternalState(EngineState.START);
    }

    private final void startCycle() {

        this.internalStart();
        this.setInternalState(EngineState.UPDATE);
    }

    private final void updateCycle() {

        EngineUtility.frameRateManager.beginFrame();
        EngineUtility.profilerManager.beginFrame();

        this.flushPendingContexts();
        this.flushCrashedContexts();

        this.internalUpdate();
        EngineUtility.profilerManager.markPhase(ProfilerPhase.UPDATE);

        this.internalFixedUpdate();
        EngineUtility.profilerManager.markPhase(ProfilerPhase.FIXED_UPDATE);

        this.internalLateUpdate();
        EngineUtility.profilerManager.markPhase(ProfilerPhase.LATE_UPDATE);

        this.internalRender();
        EngineUtility.profilerManager.markPhase(ProfilerPhase.RENDER);

        this.internalDraw();
        EngineUtility.profilerManager.markPhase(ProfilerPhase.DRAW);

        EngineUtility.frameRateManager.capFrameRate();
    }

    private final void exitCycle() {
        this.internalDispose();
    }

    // Kernel \\

    private void internalKernel() {

        this.assetManifestStruct = assetManifest();
        this.setContext(SystemContext.KERNEL);

        kernel();

        this.cacheSubSystems();

        this.setContext(SystemContext.CREATE);

        for (int i = 0; i < this.systemArray.length; i++)
            this.systemArray[i].internalCreate();
    }

    protected void kernel() {
    }

    // Assets \\

    protected AssetManifestStruct assetManifest() {
        return AssetManifestStruct.EVERYTHING;
    }

    final boolean admitsAsset(File file) {
        return assetManifestStruct.admits(file);
    }

    // Bootstrap \\

    private final void internalBootstrap() {

        this.setContext(SystemContext.BOOTSTRAP);

        this.bootstrap();

        this.cacheSubSystems();

        this.setContext(SystemContext.CREATE);

        for (int i = 0; i < this.systemArray.length; i++)
            this.systemArray[i].internalCreate();
    }

    protected void bootstrap() {
    }

    // Create \\

    @Override
    protected final void internalCreate() {

        this.setContext(SystemContext.CREATE);
        super.internalCreate();
    }

    // Get \\

    private final void preGet() {

        this.setContext(SystemContext.GET);

        for (int i = 0; i < this.systemArray.length; i++)
            this.systemArray[i].internalGet();
    }

    @Override
    protected final void internalGet() {

        this.setContext(SystemContext.GET);
        super.internalGet();
    }

    // Awake \\

    private final void preAwake() {

        this.stampFrameTime();
        this.setContext(SystemContext.AWAKE);

        for (int i = 0; i < this.systemArray.length; i++)
            this.systemArray[i].internalAwake();
    }

    @Override
    protected final void internalAwake() {

        this.stampFrameTime();
        this.setContext(SystemContext.AWAKE);
        super.internalAwake();
    }

    // Frame Time \\

    private final void stampFrameTime() {
        this.frameTimeMillis = fixedClock
                ? (long) fixedTimeMillis
                : System.currentTimeMillis() + frameTimeOffsetMillis;
    }

    // Fixed Clock \\

    public final void beginFixedClock(float frameSeconds) {

        this.fixedClock = true;
        this.fixedFrameSeconds = frameSeconds;
        this.fixedTimeMillis = frameTimeMillis;
    }

    public final void setFixedFrameSeconds(float frameSeconds) {
        this.fixedFrameSeconds = frameSeconds;
    }

    public final void endFixedClock() {

        if (!fixedClock)
            return;

        this.fixedClock = false;
        this.frameTimeOffsetMillis = (long) fixedTimeMillis - System.currentTimeMillis();
    }

    public final boolean isFixedClock() {
        return this.fixedClock;
    }

    // Release \\

    private final void preRelease() {

        this.setContext(SystemContext.RELEASE);

        for (int i = 0; i < this.systemArray.length; i++)
            this.systemArray[i].internalRelease();

        this.clearGarbage();
    }

    @Override
    protected final void internalRelease() {

        this.setContext(SystemContext.RELEASE);
        super.internalRelease();
    }

    // Start \\

    @Override
    protected final void internalStart() {

        this.setContext(SystemContext.START);
        super.internalStart();
    }

    // Update \\

    @Override
    protected final void internalUpdate() {

        this.stampFrameTime();

        this.setContext(SystemContext.UPDATE);

        super.internalUpdate();

        this.runActiveContexts(ContextPackage::internalUpdate);
    }

    // Fixed Update \\

    @Override
    protected final void internalFixedUpdate() {

        this.elapsedTime += deltaTime;

        int steps = 0;

        while (this.elapsedTime >= this.fixedInterval && steps < this.maxSteps) {

            this.elapsedTime -= fixedInterval;
            steps++;

            this.setContext(SystemContext.FIXED_UPDATE);

            super.internalFixedUpdate();

            this.runActiveContexts(ContextPackage::internalFixedUpdate);
        }
    }

    // Late Update \\

    @Override
    protected final void internalLateUpdate() {

        this.setContext(SystemContext.LATE_UPDATE);

        super.internalLateUpdate();

        this.runActiveContexts(ContextPackage::internalLateUpdate);
    }

    // Render \\

    @Override
    protected final void internalRender() {

        this.setContext(SystemContext.RENDER);

        super.internalRender();

        this.runActiveContexts(ContextPackage::internalRender);
    }

    // Draw \\

    private final void internalDraw() {

        this.setContext(SystemContext.DRAW);
        this.setFrameCount();
        this.draw();
    }

    protected void draw() {
    }

    // Dispose \\

    @Override
    protected final void internalDispose() {

        this.setContext(SystemContext.DISPOSE);

        for (int i = 0; i < this.contextArray.length; i++)
            runIsolated(this.contextArray[i], ContextPackage::internalDispose);

        super.internalDispose();
    }

    // Utility \\

    private final void setFrameCount() {
        this.frameCount++;
    }

    private final void createGameWindow() {

        WindowInstance mainWindowInstance = create(WindowInstance.class);

        mainWindowInstance.constructor(new WindowData(
                0,
                settings.windowWidth,
                settings.windowHeight,
                EngineSetting.WINDOW_TITLE));

        EngineUtility.windowManager.registerMainWindow(mainWindowInstance);
    }

    // Camera \\

    public final CameraInstance createCamera(float fov, float width, float height) {
        return EngineUtility.createCamera(fov, width, height);
    }

    public final OrthographicCameraInstance createOrthographicCamera(float width, float height) {
        return EngineUtility.createOrthographicCamera(width, height);
    }

    // Accessible \\

    public final float getDeltaTime() {
        return this.deltaTime;
    }

    public final int getMeasuredFPS() {
        return EngineUtility.frameRateManager.getMeasuredFPS();
    }

    public final long getTime() {
        return this.frameTimeMillis;
    }

    public final void close(ContextPackage context) {
        if (context != null && context.getWindow() == EngineUtility.windowManager.getMainWindow())
            this.shutdown();
    }

    public final void shutdown() {

        this.engineState = EngineState.EXIT;
        this.windowPlatform.exit();
        execute(0f);
    }

    public final void abandonStart() {

        LogUtility.closeSession();
        Runtime.getRuntime().halt(0);
    }

    public final void detachKernel() {

        if (this.engineState != EngineState.EXIT)
            throwException("The kernel can only be detached once the engine has shut down.\n" +
                    "Current state: " + this.engineState);

        EngineUtility.detachEngine();
    }
}