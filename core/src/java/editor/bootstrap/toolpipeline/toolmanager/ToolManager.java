package editor.bootstrap.toolpipeline.toolmanager;

import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.bootstrap.toolpipeline.ToolSetting;
import editor.bootstrap.toolpipeline.tool.ToolActionProvider;
import editor.bootstrap.toolpipeline.tool.ToolCanvasProvider;
import editor.bootstrap.toolpipeline.tool.ToolOptionStruct;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.toolpipeline.util.ToolOption;
import engine.root.ManagerPackage;
import engine.root.UtilityPackage.InternalException;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

public class ToolManager extends ManagerPackage {

    /*
     * Owns the editor's tools the way a paint program's toolbox does: every
     * canvas keeps the tool chosen for it and its own value of every option
     * it honours, size included, and the Tools panel, the tool keys and the
     * brush size keys all work on the target, the canvas window
     * ActiveWindowManager names worked in last, else the first opened; an
     * action the target's canvas lists runs on that window. Activating a
     * panel keeps the target, so a tool chosen there reaches the canvas it
     * was chosen for. Every window the shared tool keys work in
     * opens itself here, a canvas with what supplies its canvas, a panel
     * without, through openWindow() and closeWindow(), the one pair that
     * owns them. A tool the target's canvas does not take is refused. A
     * change of option moves its own revision, so the panel sets its values
     * in place while a slider drags. One choice option at a time may have its
     * drop-down open, listing its choices under its row until one is picked
     * or it is closed again. An option pulled by its key is handed to the
     * target's EditorInputSystem, which sets it with the pointer. The tools, their options and the brush
     * in use are kept between sessions
     * through ToolStateBranch, written once on the frame after they change.
     * Brushes are content: an edit or delete in the Hierarchy reaches the
     * shared BrushManager here, a brush picked there becomes the brush in
     * use, and showActiveBrush() picks the brush in use in the Hierarchy so
     * the Info Panel shows it.
     */

    // Internal
    private ActiveWindowManager activeWindowManager;
    private BrushManager brushManager;
    private InfoManager infoManager;
    private ToolStateBranch toolStateBranch;

    // Windows
    private Object2ObjectOpenHashMap<WindowInstance, ToolCanvasProvider> window2Provider;
    private ObjectOpenHashSet<WindowInstance> toolWindows;

    // Target
    private ToolCanvas shownCanvas;

    // Tools
    private EditorTool[] canvas2Tool;
    private float[][] canvas2OptionValues;

    // Actions
    private ObjectLinkedOpenHashSet<String> foldedGroups;

    // Choices
    private ToolOption openChoice;

    // Pull
    private ToolOption pulledOption;

    // Status
    private int revision;
    private int optionRevision;
    private int stateRevision;
    private int savedStateRevision;
    private int savedBrushRevision;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.toolStateBranch = create(ToolStateBranch.class);

        // Windows
        this.window2Provider = new Object2ObjectOpenHashMap<>();
        this.toolWindows = new ObjectOpenHashSet<>();

        // Tools
        this.canvas2Tool = new EditorTool[ToolCanvas.VALUES.length];
        this.canvas2OptionValues = new float[ToolCanvas.VALUES.length][ToolOption.VALUES.length];

        for (int i = 0; i < ToolCanvas.VALUES.length; i++) {

            canvas2Tool[i] = ToolCanvas.VALUES[i].getDefaultTool();

            for (int j = 0; j < ToolOption.VALUES.length; j++) {

                ToolOptionStruct toolOptionStruct = ToolCanvas.VALUES[i].findOption(ToolOption.VALUES[j]);

                if (toolOptionStruct != null)
                    canvas2OptionValues[i][j] = toolOptionStruct.getDefaultValue();
            }
        }

        // Actions
        this.foldedGroups = new ObjectLinkedOpenHashSet<>();
    }

    @Override
    protected void get() {

        this.activeWindowManager = get(ActiveWindowManager.class);
        this.brushManager = get(BrushManager.class);
        this.infoManager = get(InfoManager.class);
    }

    @Override
    protected void awake() {

        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_BRUSHES, this::rebuildBrush);
        infoManager.addDeleteListener(InfoSetting.INFO_SCHEMA_BRUSHES,
                entry -> brushManager.retireBrush(entry.getEntryName()));
        infoManager.addSelectionListener(InfoSetting.INFO_SCHEMA_BRUSHES,
                entry -> brushManager.selectBrush(entry.getEntryName()));
        toolStateBranch.restore();

        // Status
        this.savedStateRevision = stateRevision;
        this.savedBrushRevision = brushManager.getRevision();
    }

    // Update \\

    @Override
    protected void update() {

        ToolCanvas canvas = getCanvas();

        if (canvas != shownCanvas) {
            this.shownCanvas = canvas;
            notifyChanged();
        }

        saveChanges();
    }

    private void saveChanges() {

        int brushRevision = brushManager.getRevision();

        if (stateRevision == savedStateRevision && brushRevision == savedBrushRevision)
            return;

        this.savedStateRevision = stateRevision;
        this.savedBrushRevision = brushRevision;
        toolStateBranch.save();
    }

    // Brushes \\

    private void rebuildBrush(InfoEntryStruct infoEntryStruct) {
        try {
            brushManager.rebuildBrush(infoEntryStruct.getEntryName(), infoEntryStruct.getArpg());
        } catch (InternalException e) {
            errorLog(ToolSetting.BRUSH_MESSAGE_REFUSED + e.getMessage());
        }
    }

    public void showActiveBrush() {

        String brushName = brushManager.getActiveBrush().getBrushName();

        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_BRUSHES, brushName, brushName);
    }

    // Windows \\

    public void openWindow(WindowInstance windowInstance, ToolCanvasProvider provider) {

        toolWindows.add(windowInstance);

        if (provider != null)
            window2Provider.put(windowInstance, provider);
    }

    public void closeWindow(WindowInstance windowInstance) {

        toolWindows.remove(windowInstance);
        window2Provider.remove(windowInstance);
    }

    public boolean isToolWindow(WindowInstance windowInstance) {
        return toolWindows.contains(windowInstance);
    }

    // Tools \\

    public void selectTool(EditorTool tool) {

        ToolCanvas canvas = getCanvas();

        if (canvas != null)
            setTool(canvas, tool);
    }

    public void selectTool(ToolCanvas canvas, EditorTool tool) {
        setTool(canvas, tool);
    }

    void setTool(ToolCanvas canvas, EditorTool tool) {

        if (!canvas.supports(tool) || canvas2Tool[canvas.ordinal()] == tool)
            return;

        canvas2Tool[canvas.ordinal()] = tool;
        notifyStateChanged();
    }

    // Actions \\

    public void runAction(String actionKey) {

        WindowInstance targetWindowInstance = activeWindowManager.findRecent(window2Provider);
        ToolCanvasProvider provider = targetWindowInstance != null ? window2Provider.get(targetWindowInstance) : null;
        ToolCanvas canvas = provider != null ? provider.getToolCanvas() : null;

        if (canvas != null && canvas.hasAction(actionKey) && provider instanceof ToolActionProvider actionProvider)
            actionProvider.runToolAction(actionKey);
    }

    public void toggleActionGroup(String title) {

        if (!foldedGroups.remove(title))
            foldedGroups.add(title);

        notifyStateChanged();
    }

    void foldActionGroup(String title) {
        foldedGroups.add(title);
    }

    // Options \\

    public void stepOption(ToolOption option, int direction) {

        ToolCanvas canvas = getCanvas();
        ToolOptionStruct rangeToolOptionStruct = canvas != null ? canvas.findOption(option) : null;

        if (rangeToolOptionStruct != null)
            setOption(canvas, option, rangeToolOptionStruct.step(getOption(canvas, option), direction));
    }

    public void cycleOption(ToolOption option) {

        ToolCanvas canvas = getCanvas();
        ToolOptionStruct rangeToolOptionStruct = canvas != null ? canvas.findOption(option) : null;

        if (rangeToolOptionStruct != null)
            setOption(canvas, option, rangeToolOptionStruct.cycle(getOption(canvas, option)));
    }

    public void stepSize(int direction) {

        ToolCanvas canvas = getCanvas();

        if (canvas != null)
            stepOption(canvas.takesBrush() ? ToolOption.SIZE : ToolOption.SCALE, direction);
    }

    public void setTargetOption(ToolOption option, float value) {

        ToolCanvas canvas = getCanvas();

        if (canvas != null)
            setOption(canvas, option, value);
    }

    public void toggleChoice(ToolOption option) {

        this.openChoice = openChoice == option ? null : option;
        notifyChanged();
    }

    public void choose(String choiceName) {

        ToolCanvas canvas = getCanvas();
        ToolOptionStruct rangeToolOptionStruct =
                canvas != null && openChoice != null ? canvas.findOption(openChoice) : null;

        if (rangeToolOptionStruct != null && rangeToolOptionStruct.accepts(choiceName))
            setOption(canvas, openChoice, rangeToolOptionStruct.parse(choiceName));

        this.openChoice = null;
        notifyChanged();
    }

    public void pullOption(ToolOption option) {

        ToolCanvas canvas = getCanvas();

        if (canvas != null && canvas.findOption(option) != null && getTool(canvas).hasOption(option))
            this.pulledOption = option;
    }

    ToolOption takePulledOption(WindowInstance windowInstance) {

        if (pulledOption == null || getCanvasWindow() != windowInstance)
            return null;

        ToolOption option = pulledOption;

        this.pulledOption = null;

        return option;
    }

    void setOption(ToolCanvas canvas, ToolOption option, float value) {

        ToolOptionStruct rangeToolOptionStruct = canvas.findOption(option);

        if (rangeToolOptionStruct == null)
            return;

        float clamped = rangeToolOptionStruct.clamp(value);
        float[] optionValues = canvas2OptionValues[canvas.ordinal()];

        if (optionValues[option.ordinal()] == clamped)
            return;

        optionValues[option.ordinal()] = clamped;
        notifyOptionChanged();
    }

    // Status \\

    private void notifyChanged() {
        revision++;
    }

    private void notifyStateChanged() {

        stateRevision++;
        notifyChanged();
    }

    private void notifyOptionChanged() {

        stateRevision++;
        optionRevision++;
    }

    // Accessible \\

    public ToolCanvas getCanvas() {
        return getWindowCanvas(getCanvasWindow());
    }

    public WindowInstance getCanvasWindow() {
        return activeWindowManager.findRecent(window2Provider);
    }

    public ToolCanvas getWindowCanvas(WindowInstance windowInstance) {

        ToolCanvasProvider provider = windowInstance != null ? window2Provider.get(windowInstance) : null;

        return provider != null ? provider.getToolCanvas() : null;
    }

    public EditorTool getTool(ToolCanvas canvas) {
        return canvas2Tool[canvas.ordinal()];
    }

    public float getOption(ToolCanvas canvas, ToolOption option) {
        return canvas2OptionValues[canvas.ordinal()][option.ordinal()];
    }

    public ToolOptionStruct findTargetOption(ToolOption option) {

        ToolCanvas canvas = getCanvas();

        return canvas != null ? canvas.findOption(option) : null;
    }

    public boolean isActionGroupFolded(String title) {
        return foldedGroups.contains(title);
    }

    ObjectLinkedOpenHashSet<String> getFoldedGroups() {
        return foldedGroups;
    }

    public ToolOption getOpenChoice() {
        return openChoice;
    }

    public int getRevision() {
        return revision;
    }

    public int getOptionRevision() {
        return optionRevision;
    }
}
