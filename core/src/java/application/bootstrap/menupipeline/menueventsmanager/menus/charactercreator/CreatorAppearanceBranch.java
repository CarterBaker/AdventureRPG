package application.bootstrap.menupipeline.menueventsmanager.menus.charactercreator;

import java.util.Arrays;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.appearance.AppearanceHandle;
import application.bootstrap.entitypipeline.appearance.AppearanceLayerStruct;
import application.bootstrap.entitypipeline.appearance.AppearanceOptionKind;
import application.bootstrap.entitypipeline.appearance.AppearanceOptionStruct;
import application.bootstrap.entitypipeline.appearance.AppearanceSectionStruct;
import application.bootstrap.entitypipeline.appearance.AppearanceTabStruct;
import application.bootstrap.entitypipeline.appearance.AppearanceViewStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.feature.FeatureHandle;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.entitypipeline.featuremanager.FeatureManager;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedLayerSource;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedOverlayStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedVariantStruct;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.graphics.color.Color;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CreatorAppearanceBranch extends BranchPackage {

    /*
     * Fills the look tabs as the player's race lays them out — each section
     * under its header, listing the options it has for this character — and
     * applies their choices to the player's AppearanceHandle. Colors are
     * swatch grids painted from the race's palettes; overlays a style row
     * and how far they show; the slider groups, the build, the head and the
     * detail amounts are sliders owned by CreatorBodyBranch, as are the race
     * and gender rows. A feature is a stepper over the features
     * FeatureManager holds that fit the character, sorted by name, led by
     * None where the slot may be bare — a new feature file shows up here
     * with no code change. Only what the race offers the player is listed or
     * randomized.
     */

    // Internal
    private MenuManager menuManager;
    private FeatureManager featureManager;
    private CharacterCreatorBranch characterCreatorBranch;
    private CreatorBodyBranch creatorBodyBranch;

    // Colors
    private MenuColorStruct swatchSelectedMenuColorStruct;
    private MenuColorStruct swatchUnselectedMenuColorStruct;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.swatchSelectedMenuColorStruct = new MenuColorStruct(MenuSetting.CREATOR_SWATCH_SELECTED_COLOR);
        this.swatchUnselectedMenuColorStruct = new MenuColorStruct(MenuSetting.CREATOR_SWATCH_UNSELECTED_COLOR);
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.featureManager = get(FeatureManager.class);
        this.characterCreatorBranch = get(CharacterCreatorBranch.class);
        this.creatorBodyBranch = get(CreatorBodyBranch.class);
    }

    // Tabs \\

    int getLookTabCount(EntityInstance playerEntityInstance) {
        return playerEntityInstance.hasAppearance()
                ? playerEntityInstance.getRaceData().getAppearanceData().getCreatorTabCount()
                : 1;
    }

    String getLookTabTitle(EntityInstance playerEntityInstance, int index) {
        return creatorBodyBranch.toTitle(playerEntityInstance.hasAppearance()
                ? playerEntityInstance.getRaceData().getAppearanceData().getCreatorTab(index).getTabName()
                : EntitySetting.APPEARANCE_CREATOR_TAB_BODY);
    }

    AppearanceViewStruct getLookTabView(EntityInstance playerEntityInstance, int index) {
        return playerEntityInstance.hasAppearance()
                ? playerEntityInstance.getRaceData().getAppearanceData().getCreatorTab(index).getView()
                : null;
    }

    // View \\

    void showOption(CreatorSessionInstance creatorSessionInstance, AppearanceOptionKind kind, int index) {

        AppearanceTabStruct appearanceTabStruct = creatorSessionInstance.getPlayer().getRaceData().getAppearanceData()
                .getCreatorTab(creatorSessionInstance.getLookTabIndex());

        for (int s = 0; s < appearanceTabStruct.getSectionCount(); s++)
            if (listsOption(appearanceTabStruct.getSection(s), kind, index)) {
                characterCreatorBranch.showChange(creatorSessionInstance,
                        appearanceTabStruct.getSection(s).getView() != null
                                ? appearanceTabStruct.getSection(s).getView()
                                : appearanceTabStruct.getView());
                return;
            }
    }

    private boolean listsOption(AppearanceSectionStruct appearanceSectionStruct, AppearanceOptionKind kind, int index) {

        for (int o = 0; o < appearanceSectionStruct.getOptionCount(); o++)
            if (appearanceSectionStruct.getOption(o).getKind() == kind
                    && appearanceSectionStruct.getOption(o).getIndex() == index)
                return true;

        return false;
    }

    void showDetail(CreatorSessionInstance creatorSessionInstance, int detailIndex) {

        AppearanceData appearanceData = creatorSessionInstance.getPlayer().getRaceData().getAppearanceData();

        showOption(creatorSessionInstance, AppearanceOptionKind.DETAIL, detailIndex);

        for (int i = 0; i < appearanceData.getLayerCount(); i++)
            if (appearanceData.getLayer(i).getDetailIndex() == detailIndex)
                showOption(creatorSessionInstance, AppearanceOptionKind.OVERLAY, i);
    }

    // Populate \\

    void populateLook(CreatorSessionInstance creatorSessionInstance) {

        EntityInstance playerEntityInstance = creatorSessionInstance.getPlayer();

        if (!playerEntityInstance.hasAppearance()) {
            creatorBodyBranch.populateBareBody(creatorSessionInstance);
            return;
        }

        AppearanceTabStruct appearanceTabStruct = playerEntityInstance.getRaceData().getAppearanceData().getCreatorTab(
                creatorSessionInstance.getLookTabIndex());

        for (int s = 0; s < appearanceTabStruct.getSectionCount(); s++) {

            AppearanceSectionStruct appearanceSectionStruct = appearanceTabStruct.getSection(s);
            int shownCount = countShown(playerEntityInstance, appearanceSectionStruct);

            if (shownCount == 0)
                continue;

            characterCreatorBranch.injectSectionHeader(
                    creatorSessionInstance, creatorBodyBranch.toTitle(appearanceSectionStruct.getSectionName()));

            for (int o = 0; o < appearanceSectionStruct.getOptionCount(); o++)
                if (isShown(playerEntityInstance, appearanceSectionStruct.getOption(o)))
                    injectOption(creatorSessionInstance, appearanceSectionStruct.getOption(o), shownCount > 1);
        }
    }

    private int countShown(EntityInstance playerEntityInstance, AppearanceSectionStruct appearanceSectionStruct) {

        int count = 0;

        for (int o = 0; o < appearanceSectionStruct.getOptionCount(); o++)
            if (isShown(playerEntityInstance, appearanceSectionStruct.getOption(o)))
                count++;

        return count;
    }

    private boolean isShown(EntityInstance playerEntityInstance, AppearanceOptionStruct appearanceOptionStruct) {

        AppearanceData appearanceData = playerEntityInstance.getRaceData().getAppearanceData();

        if (!appearanceData.isOffered(appearanceOptionStruct.getKind(), appearanceOptionStruct.getIndex()))
            return false;

        return switch (appearanceOptionStruct.getKind()) {
            case BUILD, HEAD, COLOR, DETAIL, FEATURE -> true;
            case OVERLAY -> isLayerShown(playerEntityInstance, appearanceData, appearanceOptionStruct.getIndex());
            case SLIDERS -> creatorBodyBranch.hasShapeGroup(appearanceData, appearanceOptionStruct.getGroupName());
        };
    }

    private boolean isLayerShown(EntityInstance playerEntityInstance, AppearanceData appearanceData, int layerIndex) {
        return playerEntityInstance.getRaceGender().getOverlay(layerIndex) != null
                || appearanceData.getLayer(layerIndex).getSkinnedLayerStruct().getSkinnedLayerSource()
                        == SkinnedLayerSource.SPOTS;
    }

    private void injectOption(
            CreatorSessionInstance creatorSessionInstance,
            AppearanceOptionStruct appearanceOptionStruct,
            boolean labelled) {
        switch (appearanceOptionStruct.getKind()) {
            case BUILD -> creatorBodyBranch.injectBuild(creatorSessionInstance);
            case HEAD -> creatorBodyBranch.injectHeadShape(creatorSessionInstance);
            case COLOR -> injectColor(creatorSessionInstance, appearanceOptionStruct.getIndex(), labelled);
            case DETAIL ->
                    creatorBodyBranch.injectSlider(
                            creatorSessionInstance, CreatorSlider.DETAIL, appearanceOptionStruct.getIndex());
            case OVERLAY -> injectOverlay(creatorSessionInstance, appearanceOptionStruct.getIndex());
            case FEATURE -> injectFeature(
                    creatorSessionInstance, FeatureSlot.VALUES[appearanceOptionStruct.getIndex()]);
            case SLIDERS ->
                    creatorBodyBranch.injectShapeGroup(creatorSessionInstance, appearanceOptionStruct.getGroupName());
        }
    }

    private void injectColor(CreatorSessionInstance creatorSessionInstance, int colorIndex, boolean labelled) {

        if (labelled)
            characterCreatorBranch.injectSectionHeader(creatorSessionInstance,
                    creatorSessionInstance.getPlayer().getRaceData().getAppearanceData().getColorLabel(colorIndex));

        injectSwatches(
                creatorSessionInstance, colorIndex,
                creatorSessionInstance.getPlayer().getAppearanceHandle().getColor(colorIndex));

        for (CreatorSlider slider : MenuSetting.CREATOR_COLOR_SLIDERS)
            creatorBodyBranch.injectSlider(creatorSessionInstance, slider, colorIndex);
    }

    // Overlays \\

    private void injectOverlay(CreatorSessionInstance creatorSessionInstance, int layerIndex) {

        EntityInstance playerEntityInstance = creatorSessionInstance.getPlayer();
        AppearanceLayerStruct appearanceLayerStruct =
                playerEntityInstance.getRaceData().getAppearanceData().getLayer(layerIndex);
        SkinnedOverlayStruct skinnedOverlayStruct = playerEntityInstance.getRaceGender().getOverlay(layerIndex);

        if (skinnedOverlayStruct != null)
            injectStyleRow(creatorSessionInstance, layerIndex, appearanceLayerStruct.getLayerName(),
                    skinnedOverlayStruct);

        creatorBodyBranch.injectSlider(
                creatorSessionInstance, CreatorSlider.DETAIL, appearanceLayerStruct.getDetailIndex());
    }

    private void injectStyleRow(
            CreatorSessionInstance creatorSessionInstance,
            int layerIndex,
            String layerName,
            SkinnedOverlayStruct skinnedOverlayStruct) {

        String styleName = skinnedOverlayStruct.getStyleName(
                resolveStyle(creatorSessionInstance.getPlayer(), layerIndex, skinnedOverlayStruct));

        menuManager.inject(creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_OPTIONS,
                MenuSetting.MENU_CREATOR_STYLE_ROW, row -> {
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_LABEL)
                            .setFontText(creatorBodyBranch.toTitle(layerName));
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_VALUE)
                            .setFontText(styleName);
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_PREVIOUS)
                            .setActionArgOverride(layerName);
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_NEXT)
                            .setActionArgOverride(layerName);
                });
    }

    public void previousStyle(String overlayName, WindowInstance windowInstance) {
        cycleStyle(windowInstance, overlayName, -1);
    }

    public void nextStyle(String overlayName, WindowInstance windowInstance) {
        cycleStyle(windowInstance, overlayName, 1);
    }

    private void cycleStyle(WindowInstance windowInstance, String layerName, int step) {

        CreatorSessionInstance creatorSessionInstance = characterCreatorBranch.getSession(windowInstance);

        if (creatorSessionInstance == null || !creatorSessionInstance.getPlayer().hasAppearance())
            return;

        EntityInstance playerEntityInstance = creatorSessionInstance.getPlayer();
        int layerIndex = playerEntityInstance.getRaceData().getAppearanceData().findLayer(layerName);
        SkinnedOverlayStruct skinnedOverlayStruct = layerIndex != EngineSetting.INDEX_NOT_FOUND
                ? playerEntityInstance.getRaceGender().getOverlay(layerIndex)
                : null;

        if (skinnedOverlayStruct == null)
            return;

        playerEntityInstance.getAppearanceHandle().setOverlayStyle(
                layerIndex,
                Math.floorMod(
                        resolveStyle(playerEntityInstance, layerIndex, skinnedOverlayStruct) + step,
                        skinnedOverlayStruct.getStyleCount()));
        showOption(creatorSessionInstance, AppearanceOptionKind.OVERLAY, layerIndex);
        characterCreatorBranch.refreshOptions(creatorSessionInstance);
    }

    private int resolveStyle(
            EntityInstance playerEntityInstance,
            int layerIndex,
            SkinnedOverlayStruct skinnedOverlayStruct) {

        int styleIndex = playerEntityInstance.getAppearanceHandle().getOverlayStyle(layerIndex);

        return styleIndex >= 0 && styleIndex < skinnedOverlayStruct.getStyleCount()
                ? styleIndex
                : skinnedOverlayStruct.getDefaultStyle();
    }

    // Features \\

    private void injectFeature(CreatorSessionInstance creatorSessionInstance, FeatureSlot featureSlot) {

        AppearanceHandle appearanceHandle = creatorSessionInstance.getPlayer().getAppearanceHandle();

        injectFeatureRow(creatorSessionInstance, appearanceHandle, featureSlot);

        if (appearanceHandle.hasFeature(featureSlot) && appearanceHandle.getFeature(featureSlot).hasVariants())
            injectVariantRow(creatorSessionInstance, appearanceHandle, featureSlot);
    }

    private void injectVariantRow(
            CreatorSessionInstance creatorSessionInstance,
            AppearanceHandle appearanceHandle,
            FeatureSlot featureSlot) {

        SkinnedVariantStruct skinnedVariantStruct = appearanceHandle.getFeature(featureSlot).getVariants();
        String variantName = skinnedVariantStruct.getName(
                skinnedVariantStruct.resolve(appearanceHandle.getFeatureVariant(featureSlot)));

        menuManager.inject(creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_OPTIONS,
                MenuSetting.MENU_CREATOR_VARIANT_ROW, row -> {
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_LABEL)
                            .setFontText(toTitle(featureSlot.name()) + MenuSetting.CREATOR_VARIANT_SUFFIX);
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_VALUE)
                            .setFontText(variantName);
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_PREVIOUS)
                            .setActionArgOverride(featureSlot.name());
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_NEXT)
                            .setActionArgOverride(featureSlot.name());
                });
    }

    public void previousVariant(String slotName, WindowInstance windowInstance) {
        cycleVariant(windowInstance, FeatureSlot.valueOf(slotName), -1);
    }

    public void nextVariant(String slotName, WindowInstance windowInstance) {
        cycleVariant(windowInstance, FeatureSlot.valueOf(slotName), 1);
    }

    private void cycleVariant(WindowInstance windowInstance, FeatureSlot featureSlot, int step) {

        CreatorSessionInstance creatorSessionInstance = characterCreatorBranch.getSession(windowInstance);

        if (creatorSessionInstance == null || !creatorSessionInstance.getPlayer().hasAppearance())
            return;

        AppearanceHandle appearanceHandle = creatorSessionInstance.getPlayer().getAppearanceHandle();

        if (!appearanceHandle.hasFeature(featureSlot) || !appearanceHandle.getFeature(featureSlot).hasVariants())
            return;

        SkinnedVariantStruct skinnedVariantStruct = appearanceHandle.getFeature(featureSlot).getVariants();

        appearanceHandle.setFeatureVariant(
                featureSlot,
                Math.floorMod(
                        skinnedVariantStruct.resolve(appearanceHandle.getFeatureVariant(featureSlot)) + step,
                        skinnedVariantStruct.getCount()));
        showOption(creatorSessionInstance, AppearanceOptionKind.FEATURE, featureSlot.ordinal());
        characterCreatorBranch.refreshOptions(creatorSessionInstance);
    }

    private void injectFeatureRow(
            CreatorSessionInstance creatorSessionInstance,
            AppearanceHandle appearanceHandle,
            FeatureSlot featureSlot) {
        menuManager.inject(creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_OPTIONS,
                MenuSetting.MENU_CREATOR_FEATURE_ROW, row -> {
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_LABEL)
                            .setFontText(toTitle(featureSlot.name()));
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_VALUE)
                            .setFontText(toFeatureTitle(appearanceHandle.getFeature(featureSlot)));
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_PREVIOUS)
                            .setActionArgOverride(featureSlot.name());
                    row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_NEXT)
                            .setActionArgOverride(featureSlot.name());
                });
    }

    public void previousFeature(String featureSlotName, WindowInstance windowInstance) {
        cycleFeature(windowInstance, FeatureSlot.valueOf(featureSlotName), -1);
    }

    public void nextFeature(String featureSlotName, WindowInstance windowInstance) {
        cycleFeature(windowInstance, FeatureSlot.valueOf(featureSlotName), 1);
    }

    private void cycleFeature(WindowInstance windowInstance, FeatureSlot featureSlot, int step) {

        CreatorSessionInstance creatorSessionInstance = characterCreatorBranch.getSession(windowInstance);

        if (creatorSessionInstance == null || !creatorSessionInstance.getPlayer().hasAppearance())
            return;

        AppearanceHandle appearanceHandle = creatorSessionInstance.getPlayer().getAppearanceHandle();
        ObjectArrayList<FeatureHandle> options = resolveOptions(
                creatorSessionInstance.getPlayer().getRaceData().getAppearanceData(), featureSlot,
                featureSlot.isRemovable());
        int index = Math.floorMod(options.indexOf(appearanceHandle.getFeature(featureSlot)) + step, options.size());

        applyFeature(appearanceHandle, featureSlot, options.get(index));
        showOption(creatorSessionInstance, AppearanceOptionKind.FEATURE, featureSlot.ordinal());
        characterCreatorBranch.refreshOptions(creatorSessionInstance);
    }

    private void applyFeature(AppearanceHandle appearanceHandle, FeatureSlot featureSlot, FeatureHandle featureHandle) {
        if (featureHandle == null)
            appearanceHandle.clearFeature(featureSlot);
        else
            appearanceHandle.setFeature(featureHandle);
    }

    private ObjectArrayList<FeatureHandle> resolveOptions(
            AppearanceData appearanceData,
            FeatureSlot featureSlot,
            boolean includeNone) {

        ObjectArrayList<FeatureHandle> options = new ObjectArrayList<>();
        ObjectArrayList<FeatureHandle> slotFeatures = featureManager.getFeatureHandlesForSlot(featureSlot);

        for (int i = 0; i < slotFeatures.size(); i++)
            if (appearanceData.isCompatible(slotFeatures.get(i)))
                options.add(slotFeatures.get(i));

        options.sort((first, second) -> first.getFeatureName().compareTo(second.getFeatureName()));

        if (includeNone)
            options.add(0, null);

        return options;
    }

    // Colors \\

    private void injectSwatches(
            CreatorSessionInstance creatorSessionInstance,
            int colorIndex,
            Color currentColor) {

        AppearanceData appearanceData = creatorSessionInstance.getPlayer().getRaceData().getAppearanceData();
        Color[] colors = appearanceData.getPalette(colorIndex);
        String colorName = appearanceData.getColorName(colorIndex);
        ElementInstance rowElementInstance = null;

        for (int i = 0; i < colors.length; i++) {

            if (i % MenuSetting.CREATOR_SWATCHES_PER_ROW == 0)
                rowElementInstance = menuManager.inject(
                        creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_OPTIONS,
                        MenuSetting.MENU_CREATOR_SWATCH_ROW);

            Color color = colors[i];
            String argument = colorName + MenuSetting.CREATOR_ARGUMENT_SEPARATOR + i;

            menuManager.inject(rowElementInstance, MenuSetting.MENU_CREATOR_SWATCH, swatch -> {
                swatch.setActionArgOverride(argument);
                swatch.setColorOverride(new MenuColorStruct(color));
                swatch.findChildById(
                        MenuSetting.ELEMENT_CREATOR_SWATCH_RING).setColorOverride(isSameColor(color, currentColor)
                                ? swatchSelectedMenuColorStruct
                                : swatchUnselectedMenuColorStruct);
            });
        }
    }

    public void pickColor(String argument, WindowInstance windowInstance) {

        CreatorSessionInstance creatorSessionInstance = characterCreatorBranch.getSession(windowInstance);

        if (creatorSessionInstance == null || !creatorSessionInstance.getPlayer().hasAppearance())
            return;

        String[] parts = argument.split(MenuSetting.CREATOR_ARGUMENT_SEPARATOR);
        AppearanceData appearanceData = creatorSessionInstance.getPlayer().getRaceData().getAppearanceData();
        int colorIndex = appearanceData.findColor(parts[0]);

        if (colorIndex == EngineSetting.INDEX_NOT_FOUND)
            return;

        Color color = appearanceData.getPalette(colorIndex)[Integer.parseInt(parts[1])];

        creatorSessionInstance.getPlayer().getAppearanceHandle().setColor(colorIndex, color.r, color.g, color.b);
        showOption(creatorSessionInstance, AppearanceOptionKind.COLOR, colorIndex);
        characterCreatorBranch.refreshOptions(creatorSessionInstance);
    }

    private boolean isSameColor(Color first, Color second) {
        return Math.abs(first.r - second.r) <= MenuSetting.CREATOR_COLOR_MATCH_EPSILON
                && Math.abs(first.g - second.g) <= MenuSetting.CREATOR_COLOR_MATCH_EPSILON
                && Math.abs(first.b - second.b) <= MenuSetting.CREATOR_COLOR_MATCH_EPSILON;
    }

    // Randomize \\

    void randomizeAppearance(EntityInstance playerEntityInstance) {

        if (!playerEntityInstance.hasAppearance())
            return;

        AppearanceHandle appearanceHandle = playerEntityInstance.getAppearanceHandle();
        AppearanceData appearanceData = playerEntityInstance.getRaceData().getAppearanceData();

        for (FeatureSlot featureSlot : FeatureSlot.VALUES) {

            ObjectArrayList<FeatureHandle> options = resolveOptions(appearanceData, featureSlot, false);

            if (appearanceData.isOffered(AppearanceOptionKind.FEATURE, featureSlot.ordinal()) && !options.isEmpty())
                appearanceHandle.setFeature(options.get(randomIndex(options.size())));
        }

        for (int i = 0; i < appearanceData.getColorCount(); i++) {

            if (!appearanceData.isOffered(AppearanceOptionKind.COLOR, i))
                continue;

            Color[] colors = appearanceData.getPalette(i);
            Color color = colors[randomIndex(colors.length)];

            appearanceHandle.setColor(i, color.r, color.g, color.b);
        }

        for (int i = 0; i < appearanceData.getLayerCount(); i++) {

            SkinnedOverlayStruct skinnedOverlayStruct = playerEntityInstance.getRaceGender().getOverlay(i);

            if (skinnedOverlayStruct != null && appearanceData.isOffered(AppearanceOptionKind.OVERLAY, i))
                appearanceHandle.setOverlayStyle(i, randomIndex(skinnedOverlayStruct.getStyleCount()));
        }

        for (FeatureSlot featureSlot : FeatureSlot.VALUES)
            if (appearanceData.isOffered(AppearanceOptionKind.FEATURE, featureSlot.ordinal())
                    && appearanceHandle.hasFeature(featureSlot)
                    && appearanceHandle.getFeature(featureSlot).hasVariants())
                appearanceHandle.setFeatureVariant(
                        featureSlot,
                        randomIndex(appearanceHandle.getFeature(featureSlot).getVariants().getCount()));
    }

    private int randomIndex(int count) {
        return (int) (Math.random() * count);
    }

    // Text \\

    private String toFeatureTitle(FeatureHandle featureHandle) {

        if (featureHandle == null)
            return MenuSetting.CREATOR_FEATURE_NONE;

        String featureName = featureHandle.getFeatureName();
        String fileName = featureName.substring(
                featureName.lastIndexOf(MenuSetting.CREATOR_FEATURE_PATH_SEPARATOR) + 1);
        String[] words = fileName.split(MenuSetting.CREATOR_WORD_BOUNDARY_PATTERN);
        int wordCount = words.length > 1 ? words.length - 1 : words.length;

        return String.join(MenuSetting.CREATOR_WORD_SEPARATOR, Arrays.copyOf(words, wordCount));
    }

    private String toTitle(String enumName) {
        return enumName.charAt(0) + enumName.substring(1).toLowerCase();
    }
}
