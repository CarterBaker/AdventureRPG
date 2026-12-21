package application.bootstrap.menupipeline.menueventsmanager.menus;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.animationpipeline.animationmanager.AnimationManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.photofiltermanager.PhotoFilterManager;
import application.bootstrap.renderpipeline.postprocessingmanager.PostEffectsSystem;
import application.bootstrap.renderpipeline.rendermanager.ScreenshotSystem;
import application.bootstrap.settingspipeline.settingssystem.SettingsSystem;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.InputNameUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.settings.KeyBindings;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class PhotoModeBranch extends BranchPackage {

    /*
     * Runs photo mode for this context's window, opened from the pause menu
     * and leaving back to it on Pause or Leave. The world stays paused behind
     * it as the pause menu left it. The camera leaves the player where they
     * stand and flies free near them (PlayerManager), the HUD gives way, and
     * the panel at the side steps the look laid over the scene (a photo
     * filter, exposure, contrast, saturation, vignette and grain, through
     * PostEffectsSystem), the field of view, the pose the player holds —
     * every pose made for their own rig, so each race and species holds its
     * own — and whether the player is in the picture. Fly Camera or the Photo
     * Panel binding puts the panel away to fly the camera, a line along the
     * foot of the view saying how to bring it back, and the binding brings
     * it back; Take Photo or
     * the Screenshot binding takes the shot (ScreenshotSystem), never with the
     * panel in it.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private PlayerManager playerManager;
    private PhotoFilterManager photoFilterManager;
    private AnimationManager animationManager;
    private SettingsSystem settingsSystem;
    private PostEffectsSystem postEffectsSystem;
    private ScreenshotSystem screenshotSystem;
    private PauseMenuBranch pauseMenuBranch;

    // State
    private boolean active;
    private boolean closeArmed;
    private MenuInstance panelMenuInstance;
    private MenuInstance flyHintMenuInstance;

    // Look
    private short photoFilterID;
    private int poseIndex;
    private boolean playerHidden;
    private float[] values;
    private ObjectArrayList<AnimationClipHandle> poses;

    // Internal \\

    @Override
    protected void create() {

        // Look
        this.values = new float[PhotoModeOption.VALUES.length];
        this.poses = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.playerManager = get(PlayerManager.class);
        this.photoFilterManager = get(PhotoFilterManager.class);
        this.animationManager = get(AnimationManager.class);
        this.settingsSystem = get(SettingsSystem.class);
        this.postEffectsSystem = get(PostEffectsSystem.class);
        this.screenshotSystem = get(ScreenshotSystem.class);
        this.pauseMenuBranch = get(PauseMenuBranch.class);
    }

    @Override
    protected void update() {

        if (!active)
            return;

        WindowInstance windowInstance = context.getWindow();

        if (inputManager.bindingClicked(KeyBindings.PAUSE, windowInstance) && closeArmed) {
            leave(windowInstance);
            return;
        }

        if (inputManager.bindingClicked(KeyBindings.PHOTO_PANEL, windowInstance))
            togglePanel(windowInstance);

        this.closeArmed = true;
    }

    @Override
    protected void dispose() {
        if (active)
            playerManager.endPhotoMode(context.getWindow().getWindowID());
    }

    // Open / Close \\

    public void enter(WindowInstance windowInstance) {

        int windowID = windowInstance.getWindowID();

        if (active || !playerManager.hasPlayerForWindow(windowID))
            return;

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(windowID);

        pauseMenuBranch.handOver();
        playerManager.beginPhotoMode(windowID);
        animationManager.collectPoseClips(playerEntityInstance.getAnimationStateHandle().getRigHandle(), poses);

        for (PhotoModeOption option : PhotoModeOption.VALUES)
            values[option.ordinal()] = option.getNeutral();

        values[PhotoModeOption.FIELD_OF_VIEW.ordinal()] = windowInstance.getActiveCamera().getFOV();
        this.photoFilterID = photoFilterManager.getPlainPhotoFilterID();
        this.poseIndex = EngineSetting.INDEX_NOT_FOUND;
        this.playerHidden = false;
        this.active = true;
        this.closeArmed = false;

        openPanel(windowInstance);
        applyLook(windowInstance);
    }

    public void leave(WindowInstance windowInstance) {

        if (!active)
            return;

        this.panelMenuInstance = menuManager.closeMenu(panelMenuInstance);
        this.flyHintMenuInstance = menuManager.closeMenu(flyHintMenuInstance);
        this.active = false;

        playerManager.endPhotoMode(windowInstance.getWindowID());
        postEffectsSystem.clearPhotoLook();
        settingsSystem.applyFieldOfView();
        pauseMenuBranch.reopen(windowInstance);
    }

    private void togglePanel(WindowInstance windowInstance) {

        if (panelMenuInstance != null) {
            flyCamera(windowInstance);
            return;
        }

        openPanel(windowInstance);
    }

    public void flyCamera(WindowInstance windowInstance) {

        if (!active || panelMenuInstance == null)
            return;

        this.panelMenuInstance = menuManager.closeMenu(panelMenuInstance);
        this.flyHintMenuInstance = menuManager.openMenu(MenuSetting.MENU_PHOTO_FLY_HINT, windowInstance);
        flyHintMenuInstance.getEntryPoint(MenuSetting.ENTRY_PHOTO_FLY_HINT).setFontText(String.format(
                MenuSetting.PHOTO_FORMAT_FLY_HINT,
                InputNameUtility.getName(KeyBindings.PHOTO_PANEL),
                InputNameUtility.getName(KeyBindings.SCREENSHOT),
                InputNameUtility.getName(KeyBindings.PAUSE)));
    }

    private void openPanel(WindowInstance windowInstance) {

        this.flyHintMenuInstance = menuManager.closeMenu(flyHintMenuInstance);
        this.panelMenuInstance = menuManager.openMenu(MenuSetting.MENU_PHOTO_MODE, windowInstance);
        panelMenuInstance.getEntryPoint(MenuSetting.ENTRY_PHOTO_HINT).setFontText(String.format(
                MenuSetting.PHOTO_FORMAT_HINT,
                InputNameUtility.getName(KeyBindings.PHOTO_PANEL),
                InputNameUtility.getName(KeyBindings.SCREENSHOT),
                InputNameUtility.getName(KeyBindings.PAUSE)));
        refreshRows();
    }

    // Photo \\

    public void takePhoto() {
        screenshotSystem.request();
    }

    // Rows \\

    public void previousOption(String optionName, WindowInstance windowInstance) {
        stepOption(windowInstance, PhotoModeOption.valueOf(optionName), -1);
    }

    public void nextOption(String optionName, WindowInstance windowInstance) {
        stepOption(windowInstance, PhotoModeOption.valueOf(optionName), 1);
    }

    private void stepOption(WindowInstance windowInstance, PhotoModeOption option, int step) {

        if (!active)
            return;

        switch (option) {
            case FILTER -> this.photoFilterID = photoFilterManager.stepPhotoFilterID(photoFilterID, step);
            case POSE -> stepPose(windowInstance, step);
            case HIDE_PLAYER -> {
                this.playerHidden = !playerHidden;
                playerManager.setPhotoPlayerHidden(windowInstance.getWindowID(), playerHidden);
            }
            default -> values[option.ordinal()] = option.step(values[option.ordinal()], step);
        }

        applyLook(windowInstance);
        refreshRows();
    }

    private void stepPose(WindowInstance windowInstance, int step) {

        this.poseIndex = Math.floorMod(poseIndex + 1 + step, poses.size() + 1) - 1;
        playerManager.setPhotoPose(windowInstance.getWindowID(), poseIndex >= 0 ? poses.get(poseIndex) : null);
    }

    private void refreshRows() {

        if (panelMenuInstance == null)
            return;

        menuManager.ejectAll(panelMenuInstance, MenuSetting.ENTRY_PHOTO_ROWS);

        for (PhotoModeOption option : PhotoModeOption.VALUES)
            menuManager.inject(panelMenuInstance, MenuSetting.ENTRY_PHOTO_ROWS,
                    MenuSetting.MENU_PHOTO_ROW, row -> {
                row.findChildById(MenuSetting.ELEMENT_SETTINGS_ROW_LABEL).setFontText(option.getLabel());
                row.findChildById(MenuSetting.ELEMENT_SETTINGS_ROW_VALUE).setFontText(formatOption(option));
                row.findChildById(MenuSetting.ELEMENT_SETTINGS_ROW_PREVIOUS).setActionArgOverride(option.name());
                row.findChildById(MenuSetting.ELEMENT_SETTINGS_ROW_NEXT).setActionArgOverride(option.name());
            });
    }

    private String formatOption(PhotoModeOption option) {
        return switch (option) {
            case FILTER -> photoFilterManager.getPhotoFilterHandleFromPhotoFilterID(photoFilterID).getDisplayName();
            case POSE -> poseIndex >= 0 ? formatPose(poses.get(poseIndex)) : MenuSetting.PHOTO_VALUE_NO_POSE;
            case HIDE_PLAYER -> playerHidden ? MenuSetting.SETTINGS_VALUE_ON : MenuSetting.SETTINGS_VALUE_OFF;
            case FIELD_OF_VIEW -> String.format(MenuSetting.SETTINGS_FORMAT_FIELD_OF_VIEW,
                    values[option.ordinal()]);
            default -> String.format(MenuSetting.SETTINGS_FORMAT_PERCENT,
                    values[option.ordinal()] * MenuSetting.SETTINGS_SLIDER_PERCENT_SCALE);
        };
    }

    private String formatPose(AnimationClipHandle poseAnimationClipHandle) {

        String name = poseAnimationClipHandle.getClipName();
        String last = name.substring(name.lastIndexOf(EngineSetting.PATH_SEPARATOR) + 1);

        return last.replaceAll(MenuSetting.PHOTO_POSE_WORD_SPLIT, MenuSetting.PHOTO_POSE_WORD_SPACE);
    }

    // Look \\

    private void applyLook(WindowInstance windowInstance) {

        postEffectsSystem.setPhotoLook(
                photoFilterManager.getPhotoFilterHandleFromPhotoFilterID(photoFilterID),
                values[PhotoModeOption.EXPOSURE.ordinal()],
                values[PhotoModeOption.CONTRAST.ordinal()],
                values[PhotoModeOption.SATURATION.ordinal()],
                values[PhotoModeOption.VIGNETTE.ordinal()],
                values[PhotoModeOption.GRAIN.ordinal()]);
        windowInstance.getActiveCamera().setFOV(values[PhotoModeOption.FIELD_OF_VIEW.ordinal()]);
    }
}
