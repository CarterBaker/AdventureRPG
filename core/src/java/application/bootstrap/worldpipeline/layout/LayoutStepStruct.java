package application.bootstrap.worldpipeline.layout;

import application.bootstrap.worldpipeline.passage.PassageStandKind;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LayoutStepStruct extends StructPackage {

    /*
     * One step of a layout as LayoutArpgUtility read it: the part it runs,
     * the odds it runs at all, and every setting a part may read, each left
     * at its default where the step names none: the role it draws and the
     * site rule it places by, how many it lays and how long, how its streets
     * bend and how widely they fan, a radius and a spacing, a lot setback,
     * lot limit, fill role and leading roles, the kind of stand it fills, whether lots step up slopes,
     * and a part's own chance.
     */

    // Part
    private final LayoutPart part;
    private final float odds;

    // Settings
    private final String role;
    private final LayoutSite site;
    private final LayoutRangeStruct countLayoutRangeStruct;
    private final LayoutRangeStruct lengthBlocksLayoutRangeStruct;
    private final float bend;
    private final float spreadDegrees;
    private final int radiusBlocks;
    private final int spacingBlocks;
    private final int setbackBlocks;
    private final int maxLots;
    private final String fill;
    private final ObjectArrayList<LayoutRoleStruct> roles;
    private final boolean terrace;
    private final PassageStandKind passageStandKind;
    private final float chance;
    private final int fromBlocks;
    private final int toBlocks;
    private final boolean straight;

    // Constructor \\

    public LayoutStepStruct(
            LayoutPart part,
            float odds,
            String role,
            LayoutSite site,
            LayoutRangeStruct countLayoutRangeStruct,
            LayoutRangeStruct lengthBlocksLayoutRangeStruct,
            float bend,
            float spreadDegrees,
            int radiusBlocks,
            int spacingBlocks,
            int setbackBlocks,
            int maxLots,
            String fill,
            ObjectArrayList<LayoutRoleStruct> roles,
            boolean terrace,
            PassageStandKind passageStandKind,
            float chance,
            int fromBlocks,
            int toBlocks,
            boolean straight) {

        // Part
        this.part = part;
        this.odds = odds;

        // Settings
        this.role = role;
        this.site = site;
        this.countLayoutRangeStruct = countLayoutRangeStruct;
        this.lengthBlocksLayoutRangeStruct = lengthBlocksLayoutRangeStruct;
        this.bend = bend;
        this.spreadDegrees = spreadDegrees;
        this.radiusBlocks = radiusBlocks;
        this.spacingBlocks = spacingBlocks;
        this.setbackBlocks = setbackBlocks;
        this.maxLots = maxLots;
        this.fill = fill;
        this.roles = roles;
        this.terrace = terrace;
        this.passageStandKind = passageStandKind;
        this.chance = chance;
        this.fromBlocks = fromBlocks;
        this.toBlocks = toBlocks;
        this.straight = straight;
    }

    // Accessible \\

    public LayoutPart getPart() {
        return part;
    }

    public float getOdds() {
        return odds;
    }

    public String getRole() {
        return role;
    }

    public LayoutSite getSite() {
        return site;
    }

    public LayoutRangeStruct getCount() {
        return countLayoutRangeStruct;
    }

    public LayoutRangeStruct getLengthBlocks() {
        return lengthBlocksLayoutRangeStruct;
    }

    public float getBend() {
        return bend;
    }

    public float getSpreadDegrees() {
        return spreadDegrees;
    }

    public int getRadiusBlocks() {
        return radiusBlocks;
    }

    public int getSpacingBlocks() {
        return spacingBlocks;
    }

    public int getSetbackBlocks() {
        return setbackBlocks;
    }

    public int getMaxLots() {
        return maxLots;
    }

    public String getFill() {
        return fill;
    }

    public ObjectArrayList<LayoutRoleStruct> getRoles() {
        return roles;
    }

    public boolean isTerrace() {
        return terrace;
    }

    public PassageStandKind getStand() {
        return passageStandKind;
    }

    public float getChance() {
        return chance;
    }

    public int getFromBlocks() {
        return fromBlocks;
    }

    public int getToBlocks() {
        return toBlocks;
    }

    public boolean isStraight() {
        return straight;
    }
}
