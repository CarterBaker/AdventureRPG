package application.bootstrap.itempipeline.itempattern;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedTileSwapStruct;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.kingdompipeline.heraldry.ArmsPart;
import application.bootstrap.kingdompipeline.heraldry.ArmsStruct;
import application.bootstrap.reputepipeline.repute.PortraitPart;
import application.bootstrap.reputepipeline.repute.PortraitStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.EngineSetting;
import engine.root.HandlePackage;
import engine.util.mathematics.matrices.Matrix4;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

public class ItemPatternHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded item pattern, owned by ItemPatternManager. One item's look is a long holding the
     * option taken for every choice, a few bits each, the first option of every choice at zero, so a look costs an item
     * nothing more than the number and is compared, copied and rolled without an object. rollLook() draws a look for a
     * new piece of gear from its seed and tier, and showArms() turns every choice that shows a part of a coat of arms
     * to the one borne, as showPortrait() does for somebody wanted. A model the item is worn as takes its finishes as
     * swapped tiles (writeTileSwaps). The meshes built so far are kept here: a part's mesh is told apart by the bits of
     * its own choice and of the finishes its textures belong to, so looks that differ only elsewhere share it; until a
     * part's mesh has been read, every bit counts.
     */

    // Internal
    private ItemPatternData itemPatternData;

    // Meshes
    private long[][] optionLookMasks;
    private Long2ObjectOpenHashMap<MeshHandle>[] look2MeshHandles;

    // Constructor \\

    @SuppressWarnings("unchecked")
    public void constructor(ItemPatternData itemPatternData) {

        // Internal
        this.itemPatternData = itemPatternData;

        // Meshes
        this.optionLookMasks = new long[itemPatternData.getPartCount()][];
        this.look2MeshHandles = new Long2ObjectOpenHashMap[itemPatternData.getPartCount()];

        for (int part = 0; part < optionLookMasks.length; part++) {

            optionLookMasks[part] = new long[itemPatternData.getChoice(part).getOptionCount()];
            Arrays.fill(optionLookMasks[part], ItemSetting.ITEM_LOOK_MASK_UNREAD);
            look2MeshHandles[part] = new Long2ObjectOpenHashMap<>();
        }
    }

    // Look \\

    public long rollLook(long seed, short tierID) {

        long look = ItemSetting.ITEM_LOOK_DEFAULT;

        for (int choice = 0; choice < getChoiceCount(); choice++)
            look = withOption(look, choice, getChoice(choice).rollOption(
                    BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                            seed ^ ItemSetting.ITEM_LOOK_SALT, choice, tierID)),
                    tierID));

        return look;
    }

    public long showArms(long look, ArmsStruct armsStruct) {

        for (int choice = 0; choice < getChoiceCount(); choice++) {

            ArmsPart armsPart = getChoice(choice).getShownArmsPart();
            int option = armsPart != null
                    ? getChoice(choice).findShownOption(armsStruct.getPartName(armsPart))
                    : EngineSetting.INDEX_NOT_FOUND;

            if (option != EngineSetting.INDEX_NOT_FOUND)
                look = withOption(look, choice, option);
        }

        return look;
    }

    public long showPortrait(long look, PortraitStruct portraitStruct) {

        for (int choice = 0; choice < getChoiceCount(); choice++) {

            PortraitPart portraitPart = getChoice(choice).getShownPortraitPart();
            int option = portraitPart != null
                    ? getChoice(choice).findShownOption(portraitStruct.getPartName(portraitPart))
                    : EngineSetting.INDEX_NOT_FOUND;

            if (option != EngineSetting.INDEX_NOT_FOUND)
                look = withOption(look, choice, option);
        }

        return look;
    }

    public long withOption(long look, int choiceIndex, int optionIndex) {
        return look & ~toChoiceMask(choiceIndex)
                | (long) optionIndex << choiceIndex * ItemSetting.ITEM_LOOK_CHOICE_BITS;
    }

    public ItemPatternOptionStruct getOption(long look, int choiceIndex) {
        return getChoice(choiceIndex).getOption(toOptionIndex(look, choiceIndex));
    }

    private int toOptionIndex(long look, int choiceIndex) {
        return (int) (look >>> choiceIndex * ItemSetting.ITEM_LOOK_CHOICE_BITS & ItemSetting.ITEM_LOOK_OPTION_MASK);
    }

    public long toChoiceMask(int choiceIndex) {
        return ItemSetting.ITEM_LOOK_OPTION_MASK << choiceIndex * ItemSetting.ITEM_LOOK_CHOICE_BITS;
    }

    // Worn \\

    public void writeTileSwaps(long look, SkinnedTileSwapStruct skinnedTileSwapStruct) {
        for (int choice = getPartCount(); choice < getChoiceCount(); choice++) {

            int paintedTile = getChoice(choice).getPaintedTile();
            int shownTile = getOption(look, choice).getTile();

            if (shownTile != paintedTile)
                skinnedTileSwapStruct.add(paintedTile, shownTile);
        }
    }

    // Meshes \\

    public MeshHandle findMeshHandle(int part, long look) {
        return look2MeshHandles[part].get(look & optionLookMasks[part][toOptionIndex(look, part)]);
    }

    public void setOptionLookMask(int part, long look, long lookMask) {
        optionLookMasks[part][toOptionIndex(look, part)] = lookMask;
    }

    public void addMeshHandle(int part, long look, MeshHandle meshHandle) {
        look2MeshHandles[part].put(look & optionLookMasks[part][toOptionIndex(look, part)], meshHandle);
    }

    // Accessible \\

    public String getItemPatternName() {
        return itemPatternData.getItemPatternName();
    }

    public Matrix4 getGripMatrix() {
        return itemPatternData.getGripMatrix();
    }

    public ItemPatternChoiceStruct getChoice(int choiceIndex) {
        return itemPatternData.getChoice(choiceIndex);
    }

    public int getChoiceCount() {
        return itemPatternData.getChoiceCount();
    }

    public boolean showsArms() {
        return itemPatternData.showsArms();
    }

    public boolean showsPortrait() {
        return itemPatternData.showsPortrait();
    }

    public int getPartCount() {
        return itemPatternData.getPartCount();
    }
}
