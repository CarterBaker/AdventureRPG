package application.bootstrap.worldpipeline.worldstreammanager;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.List;

import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.menumanager.MainMenuSystem;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.kernel.kernelpipeline.kernelmanager.KernelManager;
import com.sun.management.ThreadMXBean;
import engine.assets.camera.CameraInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;

public class FlightBenchmarkSystem extends SystemPackage {

    /*
     * Times whole frames of the game in flight, then closes the engine. The main menu is closed and the player is
     * carried to a fixed column; once standing there and after a fixed number of frames for the world around it to
     * stream in, the player's camera is freed, raised a fixed height and flown along a fixed heading one fixed step
     * a frame, so every run draws the same sequence of views however fast it runs. Each measured frame's time, from
     * one update to the next, and the main thread's allocation are recorded, and the report gives the median, 95th
     * and 99th percentile and worst frame, the bytes allocated per frame and the collections run during the flight.
     */

    // Internal
    private MainMenuSystem mainMenuSystem;
    private PlayerManager playerManager;
    private KernelManager kernelManager;
    private ThreadMXBean threadMXBean;
    private List<GarbageCollectorMXBean> garbageCollectorMXBeans;

    // Flight
    private Vector3 stepVector3;
    private Vector3 directionVector3;
    private int windowID;
    private int settledFrames;
    private boolean flying;

    // Measurement
    private long[] frameNanos;
    private int measuredFrames;
    private long frameStartNanos;
    private long allocationStartBytes;
    private long collectionStartCount;
    private long collectionStartMillis;

    // Report
    private StringBuilder stringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Flight
        this.stepVector3 = new Vector3();
        this.directionVector3 = new Vector3();

        // Measurement
        this.frameNanos = new long[WorldSetting.BENCHMARK_FLIGHT_MEASURED_FRAMES];

        // Report
        this.stringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        // Internal
        this.mainMenuSystem = get(MainMenuSystem.class);
        this.playerManager = get(PlayerManager.class);
        this.kernelManager = get(KernelManager.class);
        this.threadMXBean = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        this.garbageCollectorMXBeans = ManagementFactory.getGarbageCollectorMXBeans();
    }

    @Override
    protected void awake() {

        double yaw = Math.toRadians(WorldSetting.BENCHMARK_FLIGHT_YAW_DEGREES);
        double pitch = Math.toRadians(WorldSetting.BENCHMARK_FLIGHT_PITCH_DEGREES);
        float level = (float) Math.cos(pitch);

        this.windowID = context.getWindow().getWindowID();
        stepVector3.set(
                (float) Math.sin(yaw) * WorldSetting.BENCHMARK_FLIGHT_STEP_METERS,
                0f,
                (float) Math.cos(yaw) * WorldSetting.BENCHMARK_FLIGHT_STEP_METERS);
        directionVector3.set(
                (float) Math.sin(yaw) * level,
                (float) Math.sin(pitch),
                (float) Math.cos(yaw) * level);

        mainMenuSystem.closeMenu();
        playerManager.teleportPlayerForWindow(
                windowID,
                Coordinate2Long.pack(
                        WorldSetting.BENCHMARK_FLIGHT_START_CHUNK_X,
                        WorldSetting.BENCHMARK_FLIGHT_START_CHUNK_Z),
                WorldSetting.BENCHMARK_FLIGHT_START_BLOCK_X,
                WorldSetting.BENCHMARK_FLIGHT_START_BLOCK_Z);
    }

    @Override
    protected void update() {

        if (flying) {
            measureFrame();
            return;
        }

        if (!playerManager.isPlayerPositionVerifiedForWindow(windowID))
            return;

        if (++settledFrames < WorldSetting.BENCHMARK_FLIGHT_SETTLE_FRAMES)
            return;

        takeOff();
    }

    // Flight \\

    private void takeOff() {

        WorldPositionStruct worldPositionStruct = playerManager.getPlayerPositionForWindow(windowID);

        playerManager.setFreeCameraForWindow(windowID, true);
        worldPositionStruct.getPosition().add(0f, WorldSetting.BENCHMARK_FLIGHT_ALTITUDE_METERS, 0f);
        playerManager.getCameraForWindow(windowID).setDirection(directionVector3);

        this.flying = true;
        this.collectionStartCount = countCollections();
        this.collectionStartMillis = sumCollectionMillis();
        this.allocationStartBytes = threadMXBean.getCurrentThreadAllocatedBytes();
        this.frameStartNanos = System.nanoTime();
    }

    private void measureFrame() {

        long now = System.nanoTime();

        frameNanos[measuredFrames++] = now - frameStartNanos;
        this.frameStartNanos = now;

        if (measuredFrames == frameNanos.length) {
            land();
            return;
        }

        WorldPositionStruct worldPositionStruct = playerManager.getPlayerPositionForWindow(windowID);
        CameraInstance cameraInstance = playerManager.getCameraForWindow(windowID);

        worldPositionStruct.getPosition().add(stepVector3);
        WorldPositionUtility.settleChunk(
                playerManager.getPlayerForWindow(windowID).getWorldHandle(),
                worldPositionStruct);
        cameraInstance.setDirection(directionVector3);
    }

    private void land() {

        long allocatedBytes = threadMXBean.getCurrentThreadAllocatedBytes() - allocationStartBytes;
        long collections = countCollections() - collectionStartCount;
        long collectionMillis = sumCollectionMillis() - collectionStartMillis;

        Arrays.sort(frameNanos);

        int medianIndex = toPercentileIndex(WorldSetting.BENCHMARK_FLIGHT_PERCENTILE_MEDIAN);
        int percentileIndex = toPercentileIndex(WorldSetting.BENCHMARK_PERCENTILE);
        int highPercentileIndex = toPercentileIndex(WorldSetting.BENCHMARK_FLIGHT_PERCENTILE_HIGH);

        stringBuilder.append(String.format(
                WorldSetting.BENCHMARK_FLIGHT_HEADER_FORMAT,
                playerManager.getPlayerForWindow(windowID).getWorldHandle().getWorldName(),
                WorldSetting.BENCHMARK_FLIGHT_START_CHUNK_X,
                WorldSetting.BENCHMARK_FLIGHT_START_CHUNK_Z,
                WorldSetting.BENCHMARK_FLIGHT_SETTLE_FRAMES,
                frameNanos.length,
                WorldSetting.BENCHMARK_FLIGHT_STEP_METERS,
                WorldSetting.BENCHMARK_FLIGHT_ALTITUDE_METERS,
                kernelManager.getCpuLevel()));
        stringBuilder.append(String.format(
                WorldSetting.BENCHMARK_FLIGHT_ROW_FORMAT,
                WorldSetting.BENCHMARK_FLIGHT_ROUTINE,
                toMillis(frameNanos[medianIndex]),
                toMillis(frameNanos[percentileIndex]),
                toMillis(frameNanos[highPercentileIndex]),
                toMillis(frameNanos[frameNanos.length - 1]),
                allocatedBytes / frameNanos.length,
                collections,
                collectionMillis));

        internal.windowPlatform.exit();
    }

    // Utility \\

    private long countCollections() {

        long collections = 0L;

        for (int i = 0; i < garbageCollectorMXBeans.size(); i++)
            collections += garbageCollectorMXBeans.get(i).getCollectionCount();

        return collections;
    }

    private long sumCollectionMillis() {

        long collectionMillis = 0L;

        for (int i = 0; i < garbageCollectorMXBeans.size(); i++)
            collectionMillis += garbageCollectorMXBeans.get(i).getCollectionTime();

        return collectionMillis;
    }

    private int toPercentileIndex(double percentile) {
        return (int) Math.ceil(frameNanos.length * percentile) - 1;
    }

    private double toMillis(long nanos) {
        return (double) nanos / EngineSetting.NANOS_PER_MILLI;
    }

    // Accessible \\

    public String getReport() {
        return stringBuilder.toString();
    }
}
