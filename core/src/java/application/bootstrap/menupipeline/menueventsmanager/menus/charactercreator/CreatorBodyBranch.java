package application.bootstrap.menupipeline.menueventsmanager.menus.charactercreator;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.appearance.AppearanceHandle;
import application.bootstrap.entitypipeline.entity.EntityData;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.entitypipeline.race.RaceHandle;
import application.bootstrap.entitypipeline.racemanager.RaceManager;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedColor;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedDetail;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.progressionpipeline.gendermanager.GenderManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.graphics.color.Color;
import engine.root.BranchPackage;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CreatorBodyBranch extends BranchPackage {

    /*
     * Owns the race and gender rows and every slider the creator shows — the
     * build, the head's shape, each slider group and the detail amounts,
     * injected wherever the race's layout lists them — applying each to the
     * player. The race steps through the playable races (listed only when
     * there are several), the gender through the genders the race allows.
     * Height spans the range the entity template allows scaled to the race,
     * weight the template's range, the head sliders the creator's head
     * proportion range, a shape slider its own range and a detail its
     * creator range. A slider shows its value beside its name and moves its
     * knob with the cursor while dragged.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private CharacterCreatorBranch characterCreatorBranch;
    private GenderManager genderManager;
    private RaceManager raceManager;
    private PlayerManager playerManager;

    // Scratch
    private ObjectArrayList<RaceHandle> playableRaces;

    // Internal \\

    @Override
    protected void create() {
        this.playableRaces = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.characterCreatorBranch = get(CharacterCreatorBranch.class);
        this.genderManager = get(GenderManager.class);
        this.raceManager = get(RaceManager.class);
        this.playerManager = get(PlayerManager.class);
    }

    // Populate \\

    void populateBareBody(CreatorSessionInstance creatorSessionInstance) {

        if (hasRaceChoice()) {
            characterCreatorBranch.injectSectionHeader(
                    creatorSessionInstance, EntitySetting.APPEARANCE_CREATOR_SECTION_RACE);
            injectRaceRow(creatorSessionInstance);
        }

        characterCreatorBranch.injectSectionHeader(
                creatorSessionInstance, EntitySetting.APPEARANCE_CREATOR_SECTION_GENDER);
        injectGenderRow(creatorSessionInstance);
        characterCreatorBranch.injectSectionHeader(
                creatorSessionInstance, EntitySetting.APPEARANCE_CREATOR_SECTION_BUILD);
        injectBuild(creatorSessionInstance);
    }

    void injectBuild(CreatorSessionInstance creatorSessionInstance) {

        injectSlider(creatorSessionInstance, CreatorSlider.HEIGHT, 0);
        injectSlider(creatorSessionInstance, CreatorSlider.WEIGHT, 0);
    }

    void injectHeadShape(CreatorSessionInstance creatorSessionInstance) {

        injectSlider(creatorSessionInstance, CreatorSlider.HEAD_WIDTH, 0);
        injectSlider(creatorSessionInstance, CreatorSlider.HEAD_LENGTH, 0);
        injectSlider(creatorSessionInstance, CreatorSlider.HEAD_DEPTH, 0);
    }

    boolean hasShapeGroup(AppearanceData appearanceData, String groupName) {

        for (int i = 0; i < appearanceData.getShapeCount(); i++)
            if (isInGroup(appearanceData, i, groupName))
                return true;

        return false;
    }

    void injectShapeGroup(CreatorSessionInstance creatorSessionInstance, String groupName) {

        AppearanceData appearanceData = creatorSessionInstance.getPlayer().getRaceData().getAppearanceData();

        for (int i = 0; i < appearanceData.getShapeCount(); i++)
            if (isInGroup(appearanceData, i, groupName))
                injectSlider(creatorSessionInstance, CreatorSlider.SHAPE, i);
    }

    private boolean isInGroup(AppearanceData appearanceData, int shapeIndex, String groupName) {
        return appearanceData.getShape(shapeIndex).isShownToPlayer()
                && appearanceData.getShape(shapeIndex).getGroupName().equals(groupName);
    }

    void injectSlider(CreatorSessionInstance creatorSessionInstance, CreatorSlider slider, int index) {

        String argument = slider.name() + MenuSetting.CREATOR_ARGUMENT_SEPARATOR + index;
        String label = resolveLabel(slider, index, creatorSessionInstance.getPlayer());

        menuManager.inject(creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_OPTIONS,
                MenuSetting.MENU_CREATOR_SLIDER_ROW, row -> {
                    ElementInstance trackElementInstance =
                            row.findChildById(MenuSetting.ELEMENT_CREATOR_SLIDER_TRACK);

                    trackElementInstance.setOnDragArgOverride(argument);
                    trackElementInstance.findChildById(MenuSetting.ELEMENT_CREATOR_SLIDER_LABEL).setFontText(label);
                    refreshSlider(trackElementInstance, slider, index, creatorSessionInstance.getPlayer());
                });
    }

    // Race \\

    boolean hasRaceChoice() {

        raceManager.collectPlayableRaces(playableRaces);

        return playableRaces.size() > 1;
    }

    void injectRaceRow(CreatorSessionInstance creatorSessionInstance) {

        String raceTitle = toRaceTitle(creatorSessionInstance.getPlayer().getRaceData().getRaceName());

        menuManager.inject(creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_OPTIONS,
                MenuSetting.MENU_CREATOR_RACE_ROW, row -> {
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_LABEL)
                            .setFontText(EntitySetting.APPEARANCE_CREATOR_SECTION_RACE);
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_VALUE).setFontText(raceTitle);
                });
    }

    public void previousRace(WindowInstance windowInstance) {
        cycleRace(windowInstance, -1);
    }

    public void nextRace(WindowInstance windowInstance) {
        cycleRace(windowInstance, 1);
    }

    private void cycleRace(WindowInstance windowInstance, int step) {

        CreatorSessionInstance creatorSessionInstance = characterCreatorBranch.getSession(windowInstance);

        if (creatorSessionInstance == null)
            return;

        raceManager.collectPlayableRaces(playableRaces);

        if (playableRaces.isEmpty())
            return;

        EntityInstance playerEntityInstance = creatorSessionInstance.getPlayer();
        int index = 0;

        for (int i = 0; i < playableRaces.size(); i++)
            if (playableRaces.get(i).getRaceData() == playerEntityInstance.getRaceData())
                index = i;

        playerEntityInstance.setRaceData(
                playableRaces.get(Math.floorMod(index + step, playableRaces.size())).getRaceData());
        characterCreatorBranch.refreshTabs(creatorSessionInstance);
    }

    private String toRaceTitle(String raceName) {

        String fileName = raceName.substring(raceName.lastIndexOf(MenuSetting.CREATOR_FEATURE_PATH_SEPARATOR) + 1);

        return String.join(
                MenuSetting.CREATOR_WORD_SEPARATOR,
                fileName.split(MenuSetting.CREATOR_WORD_BOUNDARY_PATTERN));
    }

    // Gender \\

    void injectGenderRow(CreatorSessionInstance creatorSessionInstance) {

        String genderName = genderManager.getGenderHandleFromGenderID(creatorSessionInstance.getPlayer().getGenderID())
                .getDisplayName();

        menuManager.inject(creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_OPTIONS,
                MenuSetting.MENU_CREATOR_GENDER_ROW, row -> {
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_LABEL)
                            .setFontText(EntitySetting.APPEARANCE_CREATOR_SECTION_GENDER);
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_VALUE).setFontText(genderName);
                });
    }

    public void previousGender(WindowInstance windowInstance) {
        cycleGender(windowInstance, -1);
    }

    public void nextGender(WindowInstance windowInstance) {
        cycleGender(windowInstance, 1);
    }

    private void cycleGender(WindowInstance windowInstance, int step) {

        CreatorSessionInstance creatorSessionInstance = characterCreatorBranch.getSession(windowInstance);

        if (creatorSessionInstance == null)
            return;

        EntityInstance playerEntityInstance = creatorSessionInstance.getPlayer();
        RaceData raceData = playerEntityInstance.getRaceData();
        int index = 0;

        for (int i = 0; i < raceData.getGenderCount(); i++)
            if (raceData.getGenderID(i) == playerEntityInstance.getGenderID())
                index = i;

        playerEntityInstance.setGenderID(raceData.getGenderID(Math.floorMod(index + step, raceData.getGenderCount())));
        characterCreatorBranch.refreshOptions(creatorSessionInstance);
    }

    // Drag \\

    public void dragSlider(String argument, WindowInstance windowInstance, ElementInstance trackElementInstance) {

        CreatorSessionInstance creatorSessionInstance = characterCreatorBranch.getSession(windowInstance);

        if (creatorSessionInstance == null)
            return;

        String[] parts = argument.split(MenuSetting.CREATOR_ARGUMENT_SEPARATOR);
        CreatorSlider slider = CreatorSlider.valueOf(parts[0]);
        int index = Integer.parseInt(parts[1]);
        float fraction = (
                inputManager.getHoverMouseX(windowInstance)
                        - trackElementInstance.getComputedLeft()) / trackElementInstance.getComputedW();

        applyFraction(slider, index, creatorSessionInstance.getPlayer(), Math.max(0f, Math.min(1f, fraction)));
        refreshSlider(trackElementInstance, slider, index, creatorSessionInstance.getPlayer());
        playerManager.focusCharacterPreview(
                windowInstance.getWindowID(), resolveFocus(slider, index, creatorSessionInstance.getPlayer()));
    }

    private int[] resolveFocus(CreatorSlider slider, int index, EntityInstance playerEntityInstance) {

        if (!playerEntityInstance.hasAppearance())
            return null;

        AppearanceData appearanceData = playerEntityInstance.getRaceData().getAppearanceData();

        return switch (slider) {
            case SHAPE -> appearanceData.getShapeFocusBones(index);
            case HEAD_WIDTH, HEAD_LENGTH, HEAD_DEPTH -> appearanceData.getHeadFocusBones();
            default -> null;
        };
    }

    private void refreshSlider(
            ElementInstance trackElementInstance,
            CreatorSlider slider,
            int index,
            EntityInstance playerEntityInstance) {

        float fraction = resolveFraction(slider, index, playerEntityInstance);

        trackElementInstance.findChildById(
                MenuSetting.ELEMENT_CREATOR_SLIDER_KNOB).setPositionOverride(new DimensionVector2Struct(
                        DimensionValueStruct.ofPercent(fraction * MenuSetting.CREATOR_PERCENT_SCALE),
                        DimensionValueStruct.ofAbsolute(0f)));
        trackElementInstance.findChildById(MenuSetting.ELEMENT_CREATOR_SLIDER_VALUE)
                .setFontText(formatValue(slider, index, playerEntityInstance));
    }

    // Values \\

    private float resolveFraction(CreatorSlider slider, int index, EntityInstance playerEntityInstance) {

        float min = resolveMin(slider, index, playerEntityInstance);
        float range = resolveMax(slider, index, playerEntityInstance) - min;

        return range > 0f ? (resolveValue(slider, index, playerEntityInstance) - min) / range : 0f;
    }

    private void applyFraction(CreatorSlider slider, int index, EntityInstance playerEntityInstance, float fraction) {

        float min = resolveMin(slider, index, playerEntityInstance);
        float value = min + (resolveMax(slider, index, playerEntityInstance) - min) * fraction;

        switch (slider) {
            case HEIGHT -> applyHeight(playerEntityInstance, value);
            case WEIGHT -> playerEntityInstance.setWeight(value);
            case HEAD_WIDTH, HEAD_LENGTH, HEAD_DEPTH -> applyHeadProportion(slider, playerEntityInstance, value);
            case SHAPE -> playerEntityInstance.getAppearanceHandle().setShapeValue(index, value);
            case DETAIL -> playerEntityInstance.getAppearanceHandle().setDetail(SkinnedDetail.VALUES[index], value);
            case COLOR_HUE, COLOR_SATURATION, COLOR_BRIGHTNESS ->
                    applyColor(slider, playerEntityInstance, index, value);
        }
    }

    private void applyColor(CreatorSlider slider, EntityInstance playerEntityInstance, int index, float value) {

        Color color = playerEntityInstance.getAppearanceHandle().getColor(SkinnedColor.VALUES[index]);

        color.setHSB(
                slider == CreatorSlider.COLOR_HUE ? value : color.getHue(),
                slider == CreatorSlider.COLOR_SATURATION ? value : color.getSaturation(),
                slider == CreatorSlider.COLOR_BRIGHTNESS ? value : color.getBrightness());
    }

    private void applyHeight(EntityInstance playerEntityInstance, float height) {

        Vector3 size = playerEntityInstance.getSize();

        size.y = height;
        playerEntityInstance.setSize(size);
    }

    private void applyHeadProportion(CreatorSlider slider, EntityInstance playerEntityInstance, float proportion) {

        AppearanceHandle appearanceHandle = playerEntityInstance.getAppearanceHandle();
        Vector3 headProportion = appearanceHandle.getHeadProportion();

        appearanceHandle.setHeadProportion(
                slider == CreatorSlider.HEAD_WIDTH ? proportion : headProportion.x,
                slider == CreatorSlider.HEAD_LENGTH ? proportion : headProportion.y,
                slider == CreatorSlider.HEAD_DEPTH ? proportion : headProportion.z);
    }

    private float resolveValue(CreatorSlider slider, int index, EntityInstance playerEntityInstance) {
        return switch (slider) {
            case HEIGHT -> playerEntityInstance.getSize().y;
            case WEIGHT -> playerEntityInstance.getWeight();
            case HEAD_WIDTH -> playerEntityInstance.getAppearanceHandle().getHeadProportion().x;
            case HEAD_LENGTH -> playerEntityInstance.getAppearanceHandle().getHeadProportion().y;
            case HEAD_DEPTH -> playerEntityInstance.getAppearanceHandle().getHeadProportion().z;
            case SHAPE -> playerEntityInstance.getAppearanceHandle().getShapeValue(index);
            case DETAIL -> playerEntityInstance.getAppearanceHandle().getDetail(SkinnedDetail.VALUES[index]);
            case COLOR_HUE -> playerEntityInstance.getAppearanceHandle().getColor(SkinnedColor.VALUES[index]).getHue();
            case COLOR_SATURATION ->
                    playerEntityInstance.getAppearanceHandle().getColor(SkinnedColor.VALUES[index]).getSaturation();
            case COLOR_BRIGHTNESS ->
                    playerEntityInstance.getAppearanceHandle().getColor(SkinnedColor.VALUES[index]).getBrightness();
        };
    }

    private float resolveMin(CreatorSlider slider, int index, EntityInstance playerEntityInstance) {
        return switch (slider) {
            case HEIGHT -> playerEntityInstance.getEntityData().getSizeMin().y * playerEntityInstance.getRaceScale();
            case WEIGHT -> playerEntityInstance.getEntityData().getWeightMin();
            case HEAD_WIDTH, HEAD_LENGTH, HEAD_DEPTH -> MenuSetting.CREATOR_HEAD_PROPORTION_MIN;
            case SHAPE -> playerEntityInstance.getRaceData().getAppearanceData()
                    .getShapeMin(playerEntityInstance.getGenderID(), index);
            case DETAIL -> MenuSetting.CREATOR_DETAIL_MIN[index];
            case COLOR_HUE, COLOR_SATURATION, COLOR_BRIGHTNESS -> 0f;
        };
    }

    private float resolveMax(CreatorSlider slider, int index, EntityInstance playerEntityInstance) {
        return switch (slider) {
            case HEIGHT -> playerEntityInstance.getEntityData().getSizeMax().y * playerEntityInstance.getRaceScale();
            case WEIGHT -> playerEntityInstance.getEntityData().getWeightMax();
            case HEAD_WIDTH, HEAD_LENGTH, HEAD_DEPTH -> MenuSetting.CREATOR_HEAD_PROPORTION_MAX;
            case SHAPE -> playerEntityInstance.getRaceData().getAppearanceData()
                    .getShapeMax(playerEntityInstance.getGenderID(), index);
            case DETAIL -> MenuSetting.CREATOR_DETAIL_MAX[index];
            case COLOR_HUE, COLOR_SATURATION, COLOR_BRIGHTNESS -> 1f;
        };
    }

    private String formatValue(CreatorSlider slider, int index, EntityInstance playerEntityInstance) {

        float value = resolveValue(slider, index, playerEntityInstance);

        return switch (slider) {
            case HEIGHT -> String.format(MenuSetting.CREATOR_FORMAT_HEIGHT, value);
            case WEIGHT -> String.format(MenuSetting.CREATOR_FORMAT_WEIGHT, value);
            case COLOR_HUE -> String.format(
                    MenuSetting.CREATOR_FORMAT_DEGREES, value * MenuSetting.CREATOR_HUE_DEGREES);
            case HEAD_WIDTH, HEAD_LENGTH, HEAD_DEPTH, SHAPE, DETAIL, COLOR_SATURATION, COLOR_BRIGHTNESS ->
                    String.format(MenuSetting.CREATOR_FORMAT_PERCENT, value * MenuSetting.CREATOR_PERCENT_SCALE);
        };
    }

    // Text \\

    private String resolveLabel(CreatorSlider slider, int index, EntityInstance playerEntityInstance) {
        return switch (slider) {
            case SHAPE -> toTitle(
                    playerEntityInstance.getRaceData().getAppearanceData().getShape(index).getShapeName());
            case DETAIL -> MenuSetting.CREATOR_DETAIL_LABELS[index];
            default -> slider.getLabel();
        };
    }

    String toTitle(String name) {

        String[] words = name.split(MenuSetting.CREATOR_SHAPE_NAME_SEPARATOR);

        for (int i = 0; i < words.length; i++)
            if (!words[i].isEmpty())
                words[i] = Character.toUpperCase(words[i].charAt(0)) + words[i].substring(1);

        return String.join(MenuSetting.CREATOR_WORD_SEPARATOR, words);
    }

    // Randomize \\

    void randomizeBody(EntityInstance playerEntityInstance) {

        EntityData entityData = playerEntityInstance.getEntityData();
        RaceData raceData = playerEntityInstance.getRaceData();

        playerEntityInstance.setGenderID(raceData.getGenderID((int) (Math.random() * raceData.getGenderCount())));
        playerEntityInstance.setSize(entityData.getRandomSize().multiply(playerEntityInstance.getRaceScale()));
        playerEntityInstance.setWeight(entityData.getRandomWeight());

        if (!playerEntityInstance.hasAppearance())
            return;

        playerEntityInstance.getAppearanceHandle().setHeadProportion(
                randomBetween(MenuSetting.CREATOR_HEAD_PROPORTION_MIN, MenuSetting.CREATOR_HEAD_PROPORTION_MAX),
                randomBetween(MenuSetting.CREATOR_HEAD_PROPORTION_MIN, MenuSetting.CREATOR_HEAD_PROPORTION_MAX),
                randomBetween(MenuSetting.CREATOR_HEAD_PROPORTION_MIN, MenuSetting.CREATOR_HEAD_PROPORTION_MAX));

        AppearanceData appearanceData = raceData.getAppearanceData();

        for (int i = 0; i < appearanceData.getShapeCount(); i++)
            if (appearanceData.getShape(i).isShownToPlayer())
                playerEntityInstance.getAppearanceHandle().setShapeValue(
                        i,
                        randomBetween(
                                appearanceData.getShapeMin(playerEntityInstance.getGenderID(), i),
                                appearanceData.getShapeMax(playerEntityInstance.getGenderID(), i)));
    }

    private float randomBetween(float min, float max) {
        return min + (float) Math.random() * (max - min);
    }
}
