package application.bootstrap.lawpipeline.util;

import application.bootstrap.lawpipeline.LawSetting;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.UtilityPackage;

public final class LawNewsUtility extends UtilityPackage {

    /*
     * How word of anything travels: the place it happened in knows from that day on; farther off it arrives later, at
     * LAW_NEWS_BLOCKS_PER_DAY, fades sooner the farther it had to come, and beyond its reach never arrives at all.
     */

    // News \\

    public static float resolveNews(double distance, double age, double reachBlocks, double rememberedDays) {

        double beyond = Math.max(0.0, distance - LawSetting.LAW_PLACE_BLOCKS);

        if (beyond >= reachBlocks || age < beyond / LawSetting.LAW_NEWS_BLOCKS_PER_DAY)
            return LawSetting.LAW_NEWS_UNHEARD;

        return (float) (1.0 - age / (rememberedDays * (1.0 - beyond / reachBlocks)));
    }

    public static double resolveDistance(
            WorldHandle worldHandle,
            double fromX,
            double fromZ,
            double worldX,
            double worldZ) {
        return Math.hypot(
                WorldWrapUtility.wrappedBlockDeltaX(worldHandle, fromX, worldX),
                WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, fromZ, worldZ));
    }
}
