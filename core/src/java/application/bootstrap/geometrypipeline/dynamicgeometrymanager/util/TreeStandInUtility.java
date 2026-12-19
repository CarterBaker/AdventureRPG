package application.bootstrap.geometrypipeline.dynamicgeometrymanager.util;

import application.bootstrap.geometrypipeline.dynamicgeometry.MacroStandInStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeForm;
import application.bootstrap.worldpipeline.tree.TreeStandIn;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.TreeImpostorUtility;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public final class TreeStandInUtility extends EngineUtility {

    /*
     * Shapes the trees macro terrain stands in one by one, in its flat-colored
     * layout and on the very crown TreeImpostorUtility lays out, so a tree
     * keeps its bulk as it passes from a mega's leaf cards to macro terrain
     * and from one tier of macro terrain to the next. Every shape is a lathe
     * of rings about the tree's upright axis, turned from where its seed
     * starts them: a round lump is a dome of rings each half a side round
     * from the one above, so its facets stagger like foliage, closed by a
     * point above and below; a pointed lump is a cone rising from one ring
     * over a shallow underside; and a trunk is a tapered tube standing in the
     * ground. The farthest tier draws the whole crown as one spire whose foot
     * reaches down to the root, so a tree too far for its trunk to show never
     * floats. Positions are tile-local blocks, and every vertex carries the
     * chunk its tree roots in.
     */

    // Turn \\

    public static float resolveTurn(long seed) {
        return BiomeFieldUtility.hash01(seed ^ WorldSetting.TREE_STAND_IN_TURN_SALT) * EngineSetting.FULL_TURN_RADIANS;
    }

    // Crown \\

    public static void emitCrown(
            MacroStandInStruct macroStandInStruct,
            TreeStandIn standIn,
            TreeForm form,
            float[] crown,
            float[] lumps,
            float rootX,
            float rootY,
            float rootZ,
            float turn,
            int topColor,
            int sideColor,
            float cover) {

        macroStandInStruct.beginShape();

        if (standIn == TreeStandIn.SPIRE)
            emitSpire(macroStandInStruct, form, crown, rootX, rootY, rootZ, turn, topColor, sideColor, cover);
        else
            emitLumps(macroStandInStruct, standIn, form, crown, lumps, rootX, rootY, rootZ, turn, topColor, sideColor,
            cover);

        macroStandInStruct.endShape();
    }

    private static void emitLumps(
            MacroStandInStruct macroStandInStruct,
            TreeStandIn standIn,
            TreeForm form,
            float[] crown,
            float[] lumps,
            float rootX,
            float rootY,
            float rootZ,
            float turn,
            int topColor,
            int sideColor,
            float cover) {

        boolean faceted = standIn == TreeStandIn.FACETED;
        int sides = faceted ? WorldSetting.TREE_STAND_IN_FACETED_SIDES : WorldSetting.TREE_STAND_IN_PLAIN_SIDES;
        int count = TreeImpostorUtility.layoutCrown(form, crown, lumps);

        for (int lump = 0; lump < count; lump++) {

            int offset = lump * WorldSetting.TREE_IMPOSTOR_LUMP_FLOATS;
            float centerY = rootY + lumps[offset + WorldSetting.TREE_IMPOSTOR_LUMP_CENTER_Y];
            float radiusH = lumps[offset + WorldSetting.TREE_IMPOSTOR_LUMP_RADIUS_H];
            float radiusV = lumps[offset + WorldSetting.TREE_IMPOSTOR_LUMP_RADIUS_V];

            if (isPointed(form))
                emitLathe(
                        macroStandInStruct, sides, turn, rootX, centerY, rootZ, radiusH, radiusV,
                        WorldSetting.TREE_STAND_IN_CONE_LEVELS, WorldSetting.TREE_STAND_IN_CONE_REACHES,
                        WorldSetting.TREE_STAND_IN_CONE_TIP, WorldSetting.TREE_STAND_IN_CONE_FOOT,
                        topColor, sideColor, cover);
            else if (faceted)
                emitLathe(
                        macroStandInStruct, sides, turn, rootX, centerY, rootZ, radiusH, radiusV,
                        WorldSetting.TREE_STAND_IN_DOME_LEVELS, WorldSetting.TREE_STAND_IN_DOME_REACHES,
                        WorldSetting.TREE_STAND_IN_DOME_TIP, WorldSetting.TREE_STAND_IN_DOME_FOOT,
                        topColor, sideColor, cover);
            else
                emitLathe(
                        macroStandInStruct, sides, turn, rootX, centerY, rootZ, radiusH, radiusV,
                        WorldSetting.TREE_STAND_IN_DIAMOND_LEVELS, WorldSetting.TREE_STAND_IN_DIAMOND_REACHES,
                        WorldSetting.TREE_STAND_IN_DIAMOND_TIP, WorldSetting.TREE_STAND_IN_DIAMOND_FOOT,
                        topColor, sideColor, cover);
        }
    }

    private static void emitSpire(
            MacroStandInStruct macroStandInStruct,
            TreeForm form,
            float[] crown,
            float rootX,
            float rootY,
            float rootZ,
            float turn,
            int topColor,
            int sideColor,
            float cover) {

        float radius = crown[WorldSetting.TREE_IMPOSTOR_CROWN_RADIUS];

        if (radius <= 0f)
            return;

        float bottom = crown[WorldSetting.TREE_IMPOSTOR_CROWN_BOTTOM];
        float top = crown[WorldSetting.TREE_IMPOSTOR_CROWN_TOP];
        float waist = bottom + (top - bottom) * (isPointed(form)
                ? WorldSetting.TREE_STAND_IN_SPIRE_POINTED_WAIST
                : WorldSetting.TREE_STAND_IN_SPIRE_ROUND_WAIST);

        emitLathe(
                macroStandInStruct, WorldSetting.TREE_STAND_IN_PLAIN_SIDES, turn, rootX, rootY + waist, rootZ, radius,
                1f,
                WorldSetting.TREE_STAND_IN_DIAMOND_LEVELS, WorldSetting.TREE_STAND_IN_DIAMOND_REACHES,
                top - waist, -waist - WorldSetting.TREE_TRUNK_SINK_BLOCKS,
                topColor, sideColor, cover);
    }

    private static boolean isPointed(TreeForm form) {
        return form == TreeForm.CONIFER || form == TreeForm.COLUMNAR;
    }

    // Trunk \\

    public static void emitTrunk(
            MacroStandInStruct macroStandInStruct,
            TreeStandIn standIn,
            float rootX,
            float rootY,
            float rootZ,
            float halfWidth,
            float top,
            float turn,
            int topColor,
            int sideColor,
            float cover) {

        if (standIn == TreeStandIn.SPIRE || top <= 0f)
            return;

        int sides = standIn == TreeStandIn.FACETED
                ? WorldSetting.TREE_STAND_IN_FACETED_TRUNK_SIDES
                : WorldSetting.TREE_STAND_IN_PLAIN_TRUNK_SIDES;
        float radius = halfWidth * WorldSetting.TREE_STAND_IN_TRUNK_REACH;

        macroStandInStruct.beginShape();

        int upper = emitRing(
                macroStandInStruct, sides, turn, rootX, rootY + top, rootZ,
                radius * WorldSetting.TREE_STAND_IN_TRUNK_TAPER,
                topColor, sideColor, cover);
        int lower = emitRing(
                macroStandInStruct, sides, turn, rootX, rootY - WorldSetting.TREE_TRUNK_SINK_BLOCKS, rootZ, radius,
                topColor, sideColor, cover);

        connectRings(macroStandInStruct, upper, lower, sides, false);
        macroStandInStruct.endShape();
    }

    // Lathe \\

    private static void emitLathe(
            MacroStandInStruct macroStandInStruct,
            int sides,
            float turn,
            float centerX,
            float centerY,
            float centerZ,
            float radiusH,
            float radiusV,
            float[] levels,
            float[] reaches,
            float tip,
            float foot,
            int topColor,
            int sideColor,
            float cover) {

        float halfSide = (float) Math.PI / sides;
        int tipVertex = macroStandInStruct.addVertex(centerX, centerY + tip * radiusV, centerZ, topColor, sideColor,
                cover);
        int firstRing = tipVertex + 1;

        for (int ring = 0; ring < levels.length; ring++)
            emitRing(
                    macroStandInStruct, sides, turn + ring * halfSide, centerX, centerY + levels[ring] * radiusV,
                    centerZ,
                    reaches[ring] * radiusH, topColor, sideColor, cover);

        int footVertex = macroStandInStruct.addVertex(centerX, centerY + foot * radiusV, centerZ, topColor, sideColor,
                cover);
        int lastRing = firstRing + (levels.length - 1) * sides;

        connectPoint(macroStandInStruct, tipVertex, firstRing, sides);

        for (int ring = 0; ring < levels.length - 1; ring++)
            connectRings(macroStandInStruct, firstRing + ring * sides, firstRing + (ring + 1) * sides, sides, true);

        connectPoint(macroStandInStruct, footVertex, lastRing, sides);
    }

    private static int emitRing(
            MacroStandInStruct macroStandInStruct,
            int sides,
            float turn,
            float centerX,
            float y,
            float centerZ,
            float radius,
            int topColor,
            int sideColor,
            float cover) {

        int first = EngineSetting.INDEX_NOT_FOUND;

        for (int side = 0; side < sides; side++) {

            float angle = turn + side * EngineSetting.FULL_TURN_RADIANS / sides;
            int vertex = macroStandInStruct.addVertex(
                    centerX + (float) Math.cos(angle) * radius, y, centerZ + (float) Math.sin(angle) * radius,
                    topColor, sideColor, cover);

            if (side == 0)
                first = vertex;
        }

        return first;
    }

    private static void connectPoint(MacroStandInStruct macroStandInStruct, int point, int ring, int sides) {
        for (int side = 0; side < sides; side++)
            macroStandInStruct.addTriangle(point, ring + side, ring + (side + 1) % sides);
    }

    private static void connectRings(
            MacroStandInStruct macroStandInStruct,
            int upper,
            int lower,
            int sides,
            boolean staggered) {
        for (int side = 0; side < sides; side++) {

            int next = (side + 1) % sides;

            if (staggered) {
                macroStandInStruct.addTriangle(upper + side, upper + next, lower + side);
                macroStandInStruct.addTriangle(upper + next, lower + next, lower + side);
                continue;
            }

            macroStandInStruct.addTriangle(upper + side, upper + next, lower + next);
            macroStandInStruct.addTriangle(upper + side, lower + next, lower + side);
        }
    }
}
