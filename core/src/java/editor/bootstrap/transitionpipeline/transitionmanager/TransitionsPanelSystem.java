package editor.bootstrap.transitionpipeline.transitionmanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.recorderpipeline.recordermanager.RecorderManager;
import editor.bootstrap.transitionpipeline.TransitionSetting;
import editor.bootstrap.transitionpipeline.transition.TransitionHandle;
import editor.bootstrap.transitionpipeline.util.TransitionKind;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TransitionsPanelSystem extends SystemPackage {

    /*
     * Binds this window to a UI render target and shows the transitions.
     * When the transitions' revision moves it refills the list — a row for
     * every transition by its display name with how long it first runs, the
     * selected one marked — and the selected transition's details: how it
     * carries one picture into the next, the way it sweeps when it sweeps,
     * the colour it passes through or opens onto, its edge, its pace and its
     * length. The status line follows the recorder's, so laying a transition
     * from here says what it did.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private TransitionManager transitionManager;
    private RecorderManager recorderManager;

    // Menus
    private MenuInstance menuInstance;
    private ElementInstance elementInstance;
    private ElementInstance listTitleElementInstance;

    // State
    private int shownRevision;
    private int shownRecorderRevision;

    // Internal \\

    @Override
    protected void create() {

        // State
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.shownRecorderRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.transitionManager = get(TransitionManager.class);
        this.recorderManager = get(RecorderManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(TransitionSetting.TRANSITIONS_MENU, windowInstance);

        this.elementInstance = requireEntryPoint(TransitionSetting.TRANSITIONS_ENTRY_STATUS);
        this.listTitleElementInstance = requireEntryPoint(TransitionSetting.TRANSITIONS_ENTRY_LIST_TITLE);

        requireEntryPoint(TransitionSetting.TRANSITIONS_ENTRY_TRANSITIONS);
        requireEntryPoint(TransitionSetting.TRANSITIONS_ENTRY_DETAILS);
    }

    private ElementInstance requireEntryPoint(int entryPoint) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entryPoint);

        if (elementInstance == null)
            throwException("Transitions menu '" + TransitionSetting.TRANSITIONS_MENU + "' has no entry point "
                    + entryPoint + ".");

        return elementInstance;
    }

    // Update \\

    @Override
    protected void update() {

        if (transitionManager.getRevision() != shownRevision) {
            this.shownRevision = transitionManager.getRevision();
            refreshTransitions();
            refreshDetails();
        }

        if (recorderManager.getRevision() != shownRecorderRevision) {
            this.shownRecorderRevision = recorderManager.getRevision();
            elementInstance.setFontText(recorderManager.getStatusText());
        }
    }

    // Transitions \\

    private void refreshTransitions() {

        menuManager.ejectAll(menuInstance, TransitionSetting.TRANSITIONS_ENTRY_TRANSITIONS);

        ObjectArrayList<TransitionHandle> transitions = transitionManager.getTransitions();
        TransitionHandle selectedTransitionHandle = transitionManager.getSelectedTransition();

        listTitleElementInstance.setFontText(
                String.format(TransitionSetting.TRANSITIONS_FORMAT_LIST_TITLE, transitions.size()));

        if (transitions.isEmpty()) {
            injectText(
                    TransitionSetting.TRANSITIONS_ENTRY_TRANSITIONS, TransitionSetting.TRANSITIONS_TEXT_NO_TRANSITIONS);
            return;
        }

        for (int i = 0; i < transitions.size(); i++) {

            TransitionHandle transitionHandle = transitions.get(i);
            ElementInstance elementInstance = menuManager.inject(
                    menuInstance,
                    TransitionSetting.TRANSITIONS_ENTRY_TRANSITIONS,
                    transitionHandle == selectedTransitionHandle
                            ? TransitionSetting.TRANSITIONS_TEMPLATE_TRANSITION_ROW_SELECTED
                            : TransitionSetting.TRANSITIONS_TEMPLATE_TRANSITION_ROW);

            elementInstance.setOnDragArgOverride(transitionHandle.getTransitionName());
            elementInstance.findChildById(TransitionSetting.TRANSITIONS_ELEMENT_ROW_LABEL).setFontText(
                    transitionHandle.getDisplayName());
            elementInstance.findChildById(TransitionSetting.TRANSITIONS_ELEMENT_ROW_VALUE).setFontText(
                    String.format(TransitionSetting.TRANSITIONS_FORMAT_SECONDS, transitionHandle.getSeconds()));
        }
    }

    // Details \\

    private void refreshDetails() {

        menuManager.ejectAll(menuInstance, TransitionSetting.TRANSITIONS_ENTRY_DETAILS);

        TransitionHandle transitionHandle = transitionManager.getSelectedTransition();
        TransitionKind kind = transitionHandle.getKind();
        Vector3 color = transitionHandle.getColor();

        injectHeader(transitionHandle.getDisplayName());
        injectDetail(TransitionSetting.TRANSITIONS_TEXT_NAME, transitionHandle.getTransitionName());
        injectDetail(TransitionSetting.TRANSITIONS_TEXT_KIND, kind.getLabel());

        if (kind == TransitionKind.WIPE || kind == TransitionKind.PUSH)
            injectDetail(TransitionSetting.TRANSITIONS_TEXT_DIRECTION, transitionHandle.getDirection().getLabel());

        injectDetail(TransitionSetting.TRANSITIONS_TEXT_COLOR,
                String.format(TransitionSetting.TRANSITIONS_FORMAT_COLOR, color.x, color.y, color.z));

        if (kind == TransitionKind.WIPE || kind == TransitionKind.IRIS)
            injectDetail(TransitionSetting.TRANSITIONS_TEXT_SOFTNESS,
                    String.format(TransitionSetting.TRANSITIONS_FORMAT_DECIMAL, transitionHandle.getSoftness()));

        injectDetail(TransitionSetting.TRANSITIONS_TEXT_EASING, transitionHandle.getEasing().getLabel());
        injectDetail(TransitionSetting.TRANSITIONS_TEXT_LENGTH,
                String.format(TransitionSetting.TRANSITIONS_FORMAT_SECONDS, transitionHandle.getSeconds()));
        injectText(TransitionSetting.TRANSITIONS_ENTRY_DETAILS, TransitionSetting.TRANSITIONS_TEXT_DRAG_HINT);
        injectText(TransitionSetting.TRANSITIONS_ENTRY_DETAILS, TransitionSetting.TRANSITIONS_TEXT_CUT_HINT);
        injectText(TransitionSetting.TRANSITIONS_ENTRY_DETAILS, TransitionSetting.TRANSITIONS_TEXT_EDGE_HINT);
        injectText(TransitionSetting.TRANSITIONS_ENTRY_DETAILS, TransitionSetting.TRANSITIONS_TEXT_LENGTH_HINT);
        injectText(TransitionSetting.TRANSITIONS_ENTRY_DETAILS, TransitionSetting.TRANSITIONS_TEXT_EDIT_HINT);
    }

    private void injectDetail(String label, String value) {

        ElementInstance elementInstance = menuManager.inject(
                menuInstance, TransitionSetting.TRANSITIONS_ENTRY_DETAILS,
                TransitionSetting.TRANSITIONS_TEMPLATE_DETAIL_ROW);

        elementInstance.findChildById(TransitionSetting.TRANSITIONS_ELEMENT_ROW_LABEL).setFontText(label);
        elementInstance.findChildById(TransitionSetting.TRANSITIONS_ELEMENT_ROW_VALUE).setFontText(value);
    }

    // Utility \\

    private void injectHeader(String text) {
        menuManager.inject(
                menuInstance, TransitionSetting.TRANSITIONS_ENTRY_DETAILS,
                TransitionSetting.TRANSITIONS_TEMPLATE_HEADER_ROW)
                .findChildById(TransitionSetting.TRANSITIONS_ELEMENT_ROW_LABEL).setFontText(text);
    }

    private void injectText(int entryPoint, String text) {
        menuManager.inject(menuInstance, entryPoint, TransitionSetting.TRANSITIONS_TEMPLATE_TEXT_ROW)
                .findChildById(TransitionSetting.TRANSITIONS_ELEMENT_ROW_LABEL).setFontText(text);
    }
}
