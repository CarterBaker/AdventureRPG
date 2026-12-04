package editor.bootstrap.toolpipeline.toolmanager;

import application.kernel.windowpipeline.window.WindowInstance;
import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.bootstrap.toolpipeline.tool.ToolActionProvider;
import editor.bootstrap.toolpipeline.tool.ToolCanvasProvider;
import editor.bootstrap.toolpipeline.tool.ToolOptionStruct;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.toolpipeline.util.ToolOption;
import editor.runtime.EditorSetting;
import engine.root.ManagerPackage;
import engine.root.UtilityPackage.InternalException;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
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
     * or it is closed again. The tools, their options and the brush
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

    // Choices — the option whose drop-down is open, null while none is
    private ToolOption openChoice;

    // Status
    private int revision;
    private int optionRevision;
    private int stateRevision;
    private int savedStateRevision;
    private int savedBrushRevision;

    // Base \\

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

                ToolOptionStruct option = ToolCanvas.VALUES[i].findOption(ToolOption.VALUES[j]);

                if (option != null)
                    canvas2OptionValues[i][j] = option.getDefaultValue();
            }
        }
    }

    @Override
    protected void get() {
        this.activeWindowManager = get(ActiveWindowManager.class);
        this.brushManager = get(BrushManager.class);
        this.infoManager = get(InfoManager.class);
    }

    @Override
    protected void awake() {

        infoManager.addChangeListener(EditorSetting.INFO_SCHEMA_BRUSHES, this::rebuildBrush);
        infoManager.addDeleteListener(EditorSetting.INFO_SCHEMA_BRUSHES,
                entry -> brushManager.retireBrush(entry.getEntryName()));
        infoManager.addSelectionListener(EditorSetting.INFO_SCHEMA_BRUSHES,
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

    // The tools and the brush in use written once either moves; moving the target alone changes nothing kept
    private void saveChanges() {

        int brushRevision = brushManager.getRevision();

        if (stateRevision == savedStateRevision && brushRevision == savedBrushRevision)
            return;

        this.savedStateRevision = stateRevision;
        this.savedBrushRevision = brushRevision;
        toolStateBranch.save();
    }

    // Brushes \\

    // A brush edited in the Hierarchy built again live, its refusal reported when it cannot be built
    private void rebuildBrush(InfoEntryStruct entry) {

        try {
            brushManager.rebuildBrush(entry.getEntryName(), entry.getArpg());
        } catch (InternalException e) {
            errorLog(EditorSetting.BRUSH_MESSAGE_REFUSED + e.getMessage());
        }
    }

    // The brush in use picked in the Hierarchy, so the Info Panel shows it
    public void showActiveBrush() {

        String brushName = brushManager.getActiveBrush().getBrushName();

        infoManager.selectEntry(EditorSetting.INFO_SCHEMA_BRUSHES, brushName, brushName);
    }

    // Windows \\

    // A window the shared tool keys work in; a canvas comes with what supplies its canvas, a panel with null
    public void openWindow(WindowInstance window, ToolCanvasProvider provider) {

        toolWindows.add(window);

        if (provider != null)
            window2Provider.put(window, provider);
    }

    public void closeWindow(WindowInstance window) {

        toolWindows.remove(window);
        window2Provider.remove(window);
    }

    // True for a window the shared tool keys work in
    public boolean isToolWindow(WindowInstance window) {
        return toolWindows.contains(window);
    }

    // Tools \\

    public void selectTool(EditorTool tool) {

        ToolCanvas canvas = getCanvas();

        if (canvas != null)
            setTool(canvas, tool);
    }

    // A tool chosen on a canvas other than the one worked last, as a window handing work to another chooses for it
    public void selectTool(ToolCanvas canvas, EditorTool tool) {
        setTool(canvas, tool);
    }

    // A tool made a canvas's own, when the canvas takes it
    void setTool(ToolCanvas canvas, EditorTool tool) {

        if (!canvas.supports(tool) || canvas2Tool[canvas.ordinal()] == tool)
            return;

        canvas2Tool[canvas.ordinal()] = tool;
        notifyStateChanged();
    }

    // Actions \\

    // One of the target canvas's actions run by its window, when the canvas lists it
    public void runAction(String actionKey) {

        WindowInstance targetWindow = activeWindowManager.findRecent(window2Provider);
        ToolCanvasProvider provider = targetWindow != null ? window2Provider.get(targetWindow) : null;
        ToolCanvas canvas = provider != null ? provider.getToolCanvas() : null;

        if (canvas != null && canvas.hasAction(actionKey) && provider instanceof ToolActionProvider actionProvider)
            actionProvider.runToolAction(actionKey);
    }

    // Options \\

    // One of the target canvas's options moved a step, when the canvas honours it
    public void stepOption(ToolOption option, int direction) {

        ToolCanvas canvas = getCanvas();
        ToolOptionStruct range = canvas != null ? canvas.findOption(option) : null;

        if (range != null)
            setOption(canvas, option, range.step(getOption(canvas, option), direction));
    }

    // One of the target canvas's options moved one step on, past its end back to its start
    public void cycleOption(ToolOption option) {

        ToolCanvas canvas = getCanvas();
        ToolOptionStruct range = canvas != null ? canvas.findOption(option) : null;

        if (range != null)
            setOption(canvas, option, range.cycle(getOption(canvas, option)));
    }

    // The size the target canvas's tools work at stepped: the brush's tip where the canvas takes a brush, otherwise
    // the scale a part is placed at
    public void stepSize(int direction) {

        ToolCanvas canvas = getCanvas();

        if (canvas != null)
            stepOption(canvas.takesBrush() ? ToolOption.SIZE : ToolOption.SCALE, direction);
    }

    // One of the target canvas's options set outright, by a slider or a typed value, when the canvas honours it
    public void setTargetOption(ToolOption option, float value) {

        ToolCanvas canvas = getCanvas();

        if (canvas != null)
            setOption(canvas, option, value);
    }

    // A choice option's drop-down opened under its row, or closed when it is the one open; any other closes
    public void toggleChoice(ToolOption option) {
        this.openChoice = openChoice == option ? null : option;
        notifyChanged();
    }

    // The open drop-down's option set to the choice named, and the drop-down closed
    public void choose(String choiceName) {

        ToolCanvas canvas = getCanvas();
        ToolOptionStruct range = canvas != null && openChoice != null ? canvas.findOption(openChoice) : null;

        if (range != null && range.accepts(choiceName))
            setOption(canvas, openChoice, range.parse(choiceName));

        this.openChoice = null;
        notifyChanged();
    }

    // An option of a canvas set, held to the canvas's range for it; only a value that moves counts as a change
    void setOption(ToolCanvas canvas, ToolOption option, float value) {

        ToolOptionStruct range = canvas.findOption(option);

        if (range == null)
            return;

        float clamped = range.clamp(value);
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

    // An option's value moves without changing what the Tools panel lists, so its rows update in place
    private void notifyOptionChanged() {
        stateRevision++;
        optionRevision++;
    }

    // Accessible \\

    // What the target works on, null while there is no target or it takes no tools right now
    public ToolCanvas getCanvas() {
        return getWindowCanvas(getCanvasWindow());
    }

    // The window the Tools tab targets, null before any is worked in
    public WindowInstance getCanvasWindow() {
        return activeWindowManager.findRecent(window2Provider);
    }

    // What a window works on, null for a window that takes no tools or none right now
    public ToolCanvas getWindowCanvas(WindowInstance window) {

        ToolCanvasProvider provider = window != null ? window2Provider.get(window) : null;

        return provider != null ? provider.getToolCanvas() : null;
    }

    public EditorTool getTool(ToolCanvas canvas) {
        return canvas2Tool[canvas.ordinal()];
    }

    public float getOption(ToolCanvas canvas, ToolOption option) {
        return canvas2OptionValues[canvas.ordinal()][option.ordinal()];
    }

    // The target canvas's range for an option, null while there is no canvas or it does not honour the option
    public ToolOptionStruct findTargetOption(ToolOption option) {

        ToolCanvas canvas = getCanvas();

        return canvas != null ? canvas.findOption(option) : null;
    }

    // The option whose drop-down is open, null while none is
    public ToolOption getOpenChoice() {
        return openChoice;
    }

    // Moves whenever what the Tools panel lists changes: the target's canvas, the tool chosen on it, or a drop-down
    // opened or closed
    public int getRevision() {
        return revision;
    }

    // Moves whenever an option's value changes, which the Tools panel shows without listing anything again
    public int getOptionRevision() {
        return optionRevision;
    }
}
