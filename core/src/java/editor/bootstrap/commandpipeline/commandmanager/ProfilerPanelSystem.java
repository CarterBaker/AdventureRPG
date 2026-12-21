package editor.bootstrap.commandpipeline.commandmanager;

import java.util.Comparator;

import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.profilerpipeline.profiler.ProfilerGpuStruct;
import application.kernel.profilerpipeline.profiler.ProfilerPhase;
import application.kernel.profilerpipeline.profiler.ProfilerSampleStruct;
import application.kernel.profilerpipeline.profiler.ProfilerStatisticsUtility;
import application.kernel.profilerpipeline.profiler.ProfilerSystemStruct;
import application.kernel.profilerpipeline.profiler.ProfilerThreadStruct;
import application.kernel.profilerpipeline.profilermanager.ProfilerManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.commandpipeline.CommandSetting;
import editor.bootstrap.commandpipeline.command.ProfilerView;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ProfilerPanelSystem extends SystemPackage {

    /*
     * Binds this window to a UI render target and shows the engine profiler.
     * Holds profiler sampling open for as long as the tab lives. A few times a
     * second it redraws the frame time graph, one bar per recent frame scaled
     * so the frame budget sits at mid height, and refills a fixed pool of rows
     * with the current view sorted heaviest first, rewriting only text that
     * changed. Pausing freezes the panel while the profiler keeps measuring.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private ProfilerManager profilerManager;

    // Menus
    private MenuInstance menuInstance;
    private ElementInstance elementInstance;
    private ElementInstance pauseLabelElementInstance;
    private ElementInstance[] headerColumns;

    // Graph
    private ElementInstance[] barFills;
    private int[] barSteps;
    private boolean[] barsOverBudget;
    private DimensionVector2Struct[] barSizes;
    private MenuColorStruct menuColorStruct;
    private MenuColorStruct overBudgetColorMenuColorStruct;
    private float budgetMillis;
    private float scaleMillis;

    // Rows
    private ElementInstance[][] rowColumns;
    private int rowCursor;

    // State
    private ProfilerView view;
    private boolean paused;
    private float refreshElapsed;

    // Scratch
    private float[] percentileScratch;
    private ObjectArrayList<ProfilerSystemStruct> systemScratch;
    private ObjectArrayList<ProfilerSampleStruct> sampleScratch;
    private ObjectArrayList<ProfilerGpuStruct> gpuScratch;

    // Sorting
    private Comparator<ProfilerSystemStruct> systemOrder;
    private Comparator<ProfilerSampleStruct> sampleOrder;
    private Comparator<ProfilerGpuStruct> gpuOrder;

    // Internal \\

    @Override
    protected void create() {

        // Graph
        this.barFills = new ElementInstance[CommandSetting.PROFILER_GRAPH_BAR_COUNT];
        this.barSteps = new int[CommandSetting.PROFILER_GRAPH_BAR_COUNT];
        this.barsOverBudget = new boolean[CommandSetting.PROFILER_GRAPH_BAR_COUNT];
        this.barSizes = new DimensionVector2Struct[CommandSetting.PROFILER_GRAPH_HEIGHT_STEPS + 1];

        for (int step = 0; step <= CommandSetting.PROFILER_GRAPH_HEIGHT_STEPS; step++)
            this.barSizes[step] = new DimensionVector2Struct(
                    DimensionValueStruct.ofPercent(CommandSetting.PROFILER_GRAPH_BAR_WIDTH_PERCENT),
                    DimensionValueStruct.ofPercent(EngineSetting.PERCENT_MAX * step
                            / CommandSetting.PROFILER_GRAPH_HEIGHT_STEPS));

        this.menuColorStruct = new MenuColorStruct(ThemeColor.ACCENT, EngineSetting.COLOR_CHANNEL_MAX);
        this.overBudgetColorMenuColorStruct = new MenuColorStruct(ThemeColor.DANGER, EngineSetting.COLOR_CHANNEL_MAX);
        this.budgetMillis = EngineSetting.MILLIS_PER_SECOND_FLOAT / EngineSetting.TARGET_FRAME_RATE;
        this.scaleMillis = budgetMillis * CommandSetting.PROFILER_GRAPH_SCALE_BUDGETS;

        // Rows
        this.headerColumns = new ElementInstance[CommandSetting.PROFILER_COLUMNS_OVERVIEW.length];
        this.rowColumns =
                new ElementInstance[CommandSetting.PROFILER_ROW_COUNT][CommandSetting.PROFILER_COLUMNS_OVERVIEW.length];

        // State
        this.view = ProfilerView.OVERVIEW;
        this.refreshElapsed = CommandSetting.PROFILER_REFRESH_SECONDS;

        // Scratch
        this.percentileScratch = new float[EngineSetting.PROFILER_HISTORY_FRAMES];
        this.systemScratch = new ObjectArrayList<>();
        this.sampleScratch = new ObjectArrayList<>();
        this.gpuScratch = new ObjectArrayList<>();

        // Sorting
        this.systemOrder = Comparator.comparingDouble(
                (ProfilerSystemStruct profilerSystemStruct) -> profilerSystemStruct.getTotal().getAverage()).reversed();
        this.sampleOrder = Comparator.comparingDouble(ProfilerSampleStruct::getAverage).reversed();
        this.gpuOrder = Comparator.comparingDouble(
                (ProfilerGpuStruct profilerGpuStruct) -> profilerGpuStruct.getMillis().getAverage()).reversed();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.profilerManager = get(ProfilerManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(CommandSetting.PROFILER_MENU_PROFILER, windowInstance);

        this.elementInstance = requireEntryPoint(CommandSetting.PROFILER_ENTRY_STATUS);
        this.pauseLabelElementInstance = requireEntryPoint(CommandSetting.PROFILER_ENTRY_PAUSE_LABEL);

        resolveColumns(requireEntryPoint(CommandSetting.PROFILER_ENTRY_HEADER), headerColumns);
        requireEntryPoint(CommandSetting.PROFILER_ENTRY_GRAPH_LABEL).setFontText(String.format(
                CommandSetting.PROFILER_TEXT_GRAPH, scaleMillis, budgetMillis));

        buildGraph();
        buildRows();
        applyHeader();

        profilerManager.acquireSampling();
    }

    @Override
    protected void dispose() {
        profilerManager.releaseSampling();
    }

    // Build \\

    private ElementInstance requireEntryPoint(int entryPoint) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entryPoint);

        if (elementInstance == null)
            throwException(
            "Profiler menu '" + CommandSetting.PROFILER_MENU_PROFILER + "' has no entry point " + entryPoint + ".");

        return elementInstance;
    }

    private void buildGraph() {

        requireEntryPoint(CommandSetting.PROFILER_ENTRY_GRAPH);

        for (int i = 0; i < CommandSetting.PROFILER_GRAPH_BAR_COUNT; i++) {

            ElementInstance elementInstance =
                    menuManager.inject(
                    menuInstance, CommandSetting.PROFILER_ENTRY_GRAPH, CommandSetting.PROFILER_MENU_BAR);

            barFills[i] = elementInstance.findChildById(CommandSetting.PROFILER_ELEMENT_BAR_FILL);
            barFills[i].setSizeOverride(barSizes[0]);
            barFills[i].setColorOverride(menuColorStruct);
        }
    }

    private void buildRows() {

        requireEntryPoint(CommandSetting.PROFILER_ENTRY_ROWS);

        for (int i = 0; i < CommandSetting.PROFILER_ROW_COUNT; i++)
            resolveColumns(
                    menuManager.inject(
                    menuInstance, CommandSetting.PROFILER_ENTRY_ROWS, CommandSetting.PROFILER_MENU_ROW),
                    rowColumns[i]);
    }

    private void resolveColumns(ElementInstance elementInstance, ElementInstance[] columns) {

        columns[CommandSetting.PROFILER_COLUMN_NAME] =
                elementInstance.findChildById(CommandSetting.PROFILER_ELEMENT_COLUMN_NAME);
        columns[CommandSetting.PROFILER_COLUMN_A] =
                elementInstance.findChildById(CommandSetting.PROFILER_ELEMENT_COLUMN_A);
        columns[CommandSetting.PROFILER_COLUMN_B] =
                elementInstance.findChildById(CommandSetting.PROFILER_ELEMENT_COLUMN_B);
        columns[CommandSetting.PROFILER_COLUMN_C] =
                elementInstance.findChildById(CommandSetting.PROFILER_ELEMENT_COLUMN_C);
        columns[CommandSetting.PROFILER_COLUMN_D] =
                elementInstance.findChildById(CommandSetting.PROFILER_ELEMENT_COLUMN_D);
    }

    // Update \\

    @Override
    protected void update() {

        this.refreshElapsed += internal.getDeltaTime();

        if (refreshElapsed < CommandSetting.PROFILER_REFRESH_SECONDS)
            return;

        this.refreshElapsed = 0f;
        refreshStatus();

        if (!paused)
            refresh();
    }

    private void refresh() {

        refreshGraph();

        this.rowCursor = 0;

        switch (view) {
            case OVERVIEW -> fillOverview();
            case SYSTEMS -> fillSystems();
            case GROUPS -> fillGroups();
            case GPU -> fillGpu();
            case THREADS -> fillThreads();
        }

        while (rowCursor < CommandSetting.PROFILER_ROW_COUNT)
            writeRow(
            CommandSetting.PROFILER_TEXT_EMPTY, CommandSetting.PROFILER_TEXT_EMPTY, CommandSetting.PROFILER_TEXT_EMPTY,
                    CommandSetting.PROFILER_TEXT_EMPTY, CommandSetting.PROFILER_TEXT_EMPTY);
    }

    // Status \\

    private void refreshStatus() {

        if (profilerManager.isCapturing()) {
            writeText(elementInstance, String.format(
                    CommandSetting.PROFILER_TEXT_STATUS_CAPTURING, profilerManager.getCaptureFramesRemaining()));
            return;
        }

        String report = profilerManager.getLastReportFile() != null
                ? CommandSetting.PROFILER_TEXT_STATUS_REPORT + profilerManager.getLastReportFile().getAbsolutePath()
                : CommandSetting.PROFILER_TEXT_STATUS_NO_REPORT;

        writeText(elementInstance, String.format(
                paused ? CommandSetting.PROFILER_TEXT_STATUS_PAUSED : CommandSetting.PROFILER_TEXT_STATUS_LIVE,
                report));
    }

    // Graph \\

    private void refreshGraph() {

        ProfilerSampleStruct profilerSampleStruct = profilerManager.getFrameSample();

        for (int i = 0; i < CommandSetting.PROFILER_GRAPH_BAR_COUNT; i++) {

            float millis = profilerSampleStruct.getHistory(CommandSetting.PROFILER_GRAPH_BAR_COUNT - 1 - i);
            int step = Math.round(Math.min(millis / scaleMillis, 1f)
                    * CommandSetting.PROFILER_GRAPH_HEIGHT_STEPS);
            boolean overBudget = millis > budgetMillis;

            if (step != barSteps[i]) {
                barFills[i].setSizeOverride(barSizes[step]);
                barSteps[i] = step;
            }

            if (overBudget != barsOverBudget[i]) {
                barFills[i].setColorOverride(overBudget ? overBudgetColorMenuColorStruct : menuColorStruct);
                barsOverBudget[i] = overBudget;
            }
        }
    }

    // Views \\

    private void fillOverview() {

        ProfilerSampleStruct frameProfilerSampleStruct = profilerManager.getFrameSample();
        float frameAverage = frameProfilerSampleStruct.getAverage();

        writeRow(
                CommandSetting.PROFILER_OVERVIEW_FPS,
                formatFps(frameAverage),
                formatFps(percentile(frameProfilerSampleStruct)),
                CommandSetting.PROFILER_TEXT_EMPTY,
                formatFps(frameProfilerSampleStruct.getLast()));
        writeSampleRow(CommandSetting.PROFILER_OVERVIEW_FRAME, frameProfilerSampleStruct);

        writeSection(CommandSetting.PROFILER_OVERVIEW_CPU_SECTION);

        for (ProfilerPhase phase : ProfilerPhase.VALUES)
            writeSampleRow(
                    CommandSetting.PROFILER_OVERVIEW_PHASE_PREFIX + phase.displayName
                    + CommandSetting.PROFILER_OVERVIEW_PHASE_SUFFIX,
                    profilerManager.getPhaseSample(phase));

        writeSection(CommandSetting.PROFILER_OVERVIEW_GPU_SECTION);

        for (ProfilerGpuStruct profilerGpuStruct : profilerManager.getGpuRecords())
            if (profilerGpuStruct.getLabel().equals(EngineSetting.PROFILER_GPU_FRAME_LABEL))
                writeSampleRow(
                CommandSetting.PROFILER_OVERVIEW_PHASE_PREFIX + profilerGpuStruct.getLabel(),
                profilerGpuStruct.getMillis());

        writeSection(CommandSetting.PROFILER_OVERVIEW_MEMORY_SECTION);
        writeSampleRow(CommandSetting.PROFILER_OVERVIEW_PHASE_PREFIX + EngineSetting.PROFILER_MEMORY_HEAP_USED,
                profilerManager.getHeapUsed());
        writeSampleRow(CommandSetting.PROFILER_OVERVIEW_PHASE_PREFIX + EngineSetting.PROFILER_MEMORY_HEAP_COMMITTED,
                profilerManager.getHeapCommitted());
        writeSampleRow(CommandSetting.PROFILER_OVERVIEW_PHASE_PREFIX + EngineSetting.PROFILER_MEMORY_GC_COLLECTIONS,
                profilerManager.getCollections());
        writeSampleRow(CommandSetting.PROFILER_OVERVIEW_PHASE_PREFIX + EngineSetting.PROFILER_MEMORY_GC_MILLIS,
                profilerManager.getCollectionMillis());

        writeSection(CommandSetting.PROFILER_OVERVIEW_COUNTER_SECTION);

        for (ProfilerSampleStruct counterProfilerSampleStruct : profilerManager.getCounters())
            writeSampleRow(
            CommandSetting.PROFILER_OVERVIEW_PHASE_PREFIX + counterProfilerSampleStruct.getName(),
            counterProfilerSampleStruct);
    }

    private void fillSystems() {

        float frameAverage = profilerManager.getFrameSample().getAverage();

        systemScratch.clear();
        systemScratch.addAll(profilerManager.getSystems());
        systemScratch.sort(systemOrder);

        for (int i = 0; i < systemScratch.size() && rowCursor < CommandSetting.PROFILER_ROW_COUNT; i++) {

            ProfilerSystemStruct profilerSystemStruct = systemScratch.get(i);
            ProfilerSampleStruct profilerSampleStruct = profilerSystemStruct.getTotal();

            if (profilerSampleStruct.getAverage() <= 0f)
                break;

            writeRow(
                    profilerSystemStruct.getName(),
                    formatMillis(profilerSampleStruct.getAverage()),
                    formatMillis(profilerSampleStruct.getPeak()),
                    formatShare(profilerSampleStruct.getAverage(), frameAverage),
                    profilerSystemStruct.getGroupName());
        }
    }

    private void fillGroups() {

        float frameAverage = profilerManager.getFrameSample().getAverage();

        sampleScratch.clear();
        sampleScratch.addAll(profilerManager.getGroups());
        sampleScratch.sort(sampleOrder);

        for (int i = 0; i < sampleScratch.size() && rowCursor < CommandSetting.PROFILER_ROW_COUNT; i++) {

            ProfilerSampleStruct profilerSampleStruct = sampleScratch.get(i);

            writeRow(
                    profilerSampleStruct.getName(),
                    formatMillis(profilerSampleStruct.getAverage()),
                    formatMillis(profilerSampleStruct.getPeak()),
                    formatShare(profilerSampleStruct.getAverage(), frameAverage),
                    CommandSetting.PROFILER_TEXT_EMPTY);
        }
    }

    private void fillGpu() {

        gpuScratch.clear();
        gpuScratch.addAll(profilerManager.getGpuRecords());
        gpuScratch.sort(gpuOrder);

        for (int i = 0; i < gpuScratch.size() && rowCursor < CommandSetting.PROFILER_ROW_COUNT; i++) {

            ProfilerGpuStruct profilerGpuStruct = gpuScratch.get(i);

            writeRow(
                    profilerGpuStruct.getLabel(),
                    formatMillis(profilerGpuStruct.getMillis().getAverage()),
                    formatMillis(profilerGpuStruct.getMillis().getPeak()),
                    formatCount(profilerGpuStruct.getDrawCalls().getAverage()),
                    formatCount(profilerGpuStruct.getTriangles().getAverage()));
        }
    }

    private void fillThreads() {
        for (ProfilerThreadStruct profilerThreadStruct : profilerManager.getThreads()) {

            if (rowCursor >= CommandSetting.PROFILER_ROW_COUNT)
                return;

            writeRow(
                    profilerThreadStruct.getName(),
                    formatMillis(profilerThreadStruct.getBusyMillis().getAverage()),
                    formatShare(profilerThreadStruct.getUtilization().getAverage(), 1f),
                    formatDecimal(profilerThreadStruct.getCompletedTasks().getAverage()),
                    formatDecimal(profilerThreadStruct.getInFlight().getAverage()));
        }
    }

    // Rows \\

    private void writeSection(String title) {
        writeRow(
                title, CommandSetting.PROFILER_TEXT_EMPTY, CommandSetting.PROFILER_TEXT_EMPTY,
                CommandSetting.PROFILER_TEXT_EMPTY,
                CommandSetting.PROFILER_TEXT_EMPTY);
    }

    private void writeSampleRow(String name, ProfilerSampleStruct profilerSampleStruct) {
        writeRow(
                name,
                formatDecimal(profilerSampleStruct.getAverage()),
                formatDecimal(percentile(profilerSampleStruct)),
                formatDecimal(profilerSampleStruct.getPeak()),
                formatDecimal(profilerSampleStruct.getLast()));
    }

    private void writeRow(String name, String a, String b, String c, String d) {

        if (rowCursor >= CommandSetting.PROFILER_ROW_COUNT)
            return;

        ElementInstance[] columns = rowColumns[rowCursor++];

        writeText(columns[CommandSetting.PROFILER_COLUMN_NAME], name);
        writeText(columns[CommandSetting.PROFILER_COLUMN_A], a);
        writeText(columns[CommandSetting.PROFILER_COLUMN_B], b);
        writeText(columns[CommandSetting.PROFILER_COLUMN_C], c);
        writeText(columns[CommandSetting.PROFILER_COLUMN_D], d);
    }

    private void writeText(ElementInstance elementInstance, String text) {
        if (!text.equals(elementInstance.getText()))
            elementInstance.setFontText(text);
    }

    // Utility \\

    private float percentile(ProfilerSampleStruct profilerSampleStruct) {
        return ProfilerStatisticsUtility.percentile(
                profilerSampleStruct, EngineSetting.PROFILER_PERCENTILES[1], percentileScratch);
    }

    private String formatMillis(float millis) {
        return String.format(CommandSetting.PROFILER_FORMAT_MILLIS, millis);
    }

    private String formatDecimal(float value) {
        return String.format(CommandSetting.PROFILER_FORMAT_DECIMAL, value);
    }

    private String formatCount(float value) {
        return String.format(CommandSetting.PROFILER_FORMAT_COUNT, value);
    }

    private String formatFps(float frameMillis) {
        return String.format(
                CommandSetting.PROFILER_FORMAT_FPS,
                frameMillis > 0f ? EngineSetting.MILLIS_PER_SECOND_FLOAT / frameMillis : 0f);
    }

    private String formatShare(float part, float whole) {
        return String.format(
                CommandSetting.PROFILER_FORMAT_PERCENT, whole > 0f ? part / whole * EngineSetting.PERCENT_MAX : 0f);
    }

    // Accessible \\

    public void showView(ProfilerView view) {

        this.view = view;
        applyHeader();
        refresh();
    }

    public void togglePause() {

        this.paused = !paused;
        writeText(
                pauseLabelElementInstance, paused ? CommandSetting.PROFILER_TEXT_RESUME
                : CommandSetting.PROFILER_TEXT_PAUSE);
        refreshStatus();
    }

    public void capture() {

        profilerManager.beginCapture();
        refreshStatus();
    }

    private void applyHeader() {
        for (int i = 0; i < headerColumns.length; i++)
            writeText(headerColumns[i], view.columns[i]);
    }
}
