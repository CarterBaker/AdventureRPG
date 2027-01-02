package application.bootstrap.menupipeline.menueventsmanager.menus;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.kingdompipeline.kingdom.KingdomStruct;
import application.bootstrap.kingdompipeline.kingdommanager.KingdomManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.place.PlaceSpotStruct;
import application.bootstrap.worldpipeline.place.PlaceStruct;
import application.bootstrap.worldpipeline.placemanager.PlaceManager;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.longs.Long2DoubleLinkedOpenHashMap;

public class PlaceTitleBranch extends BranchPackage {

    /*
     * Writes the name of a place across the screen as the player comes into it, with what it lies in beneath: the
     * place around a town, the land or sea around a small place, the province around a wide one or the ocean around a
     * sea, and on land the kingdom that holds it below that. Only names that differ from the last ones shown are
     * written, in that order and with no gap where one is left out. Where the player stands is looked up a couple of
     * times a second, and a place is announced once the player has been in it a moment, so a path along a border stays
     * quiet, and not again until they have been gone a good while. A province or an ocean crossed inside one place is
     * announced alone, and nothing but the town inside a town. One title runs at a time; a menu that stops play takes
     * it down, and out among the planets there is none.
     */

    // Internal
    private MenuManager menuManager;
    private PlayerManager playerManager;
    private VehicleManager vehicleManager;
    private WorldManager worldManager;
    private WorldStreamManager worldStreamManager;
    private PlaceManager placeManager;
    private SettlementManager settlementManager;
    private KingdomManager kingdomManager;

    // State
    private MenuInstance titleMenuInstance;
    private float titleSeconds;
    private float lookSeconds;
    private double playSeconds;
    private WorldHandle visitedWorldHandle;
    private long enteredPlaceID;
    private long enteredSurroundingsID;
    private double enteredSeconds;
    private Long2DoubleLinkedOpenHashMap placeID2SeenSeconds;

    // Shown
    private PlaceStruct shownPlaceStruct;
    private PlaceStruct shownStretchPlaceStruct;
    private PlaceStruct shownSurroundingsPlaceStruct;
    private String shownKingdomName;

    // Scratch
    private PlaceSpotStruct placeSpotStruct;
    private PlaceStruct townPlaceStruct;
    private GlobeFrameStruct globeFrameStruct;
    private SurfacePointStruct surfacePointStruct;

    // Internal \\

    @Override
    protected void create() {

        // State
        this.placeID2SeenSeconds = new Long2DoubleLinkedOpenHashMap();
        this.placeID2SeenSeconds.defaultReturnValue(Double.NEGATIVE_INFINITY);

        // Shown
        forgetShown();

        // Scratch
        this.placeSpotStruct = new PlaceSpotStruct();
        this.globeFrameStruct = new GlobeFrameStruct();
        this.surfacePointStruct = new SurfacePointStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.menuManager = get(MenuManager.class);
        this.playerManager = get(PlayerManager.class);
        this.vehicleManager = get(VehicleManager.class);
        this.worldManager = get(WorldManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.placeManager = get(PlaceManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.kingdomManager = get(KingdomManager.class);
    }

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();
        boolean playing = playerManager.isPlayingForWindow(windowInstance.getWindowID());

        this.titleSeconds += internal.getDeltaTime();

        if (!playing || titleSeconds >= MenuSetting.PLACE_TITLE_SECONDS)
            this.titleMenuInstance = menuManager.closeMenu(titleMenuInstance);

        if (!playing)
            return;

        this.playSeconds += internal.getDeltaTime();
        this.lookSeconds += internal.getDeltaTime();

        if (lookSeconds < MenuSetting.PLACE_TITLE_LOOK_SECONDS)
            return;

        this.lookSeconds = 0f;

        if (locate(playerManager.getPlayerForWindow(windowInstance.getWindowID())))
            announce(windowInstance);
    }

    // Locate \\

    private boolean locate(EntityInstance playerEntityInstance) {

        WorldHandle worldHandle = playerEntityInstance.getWorldHandle();
        long chunkCoordinate = playerEntityInstance.getWorldPositionStruct().getChunkCoordinate();
        GridInstance gridInstance = worldStreamManager.getGridForChunk(chunkCoordinate);

        if (gridInstance == null || !worldHandle.isGlobe() || !worldManager.requestMap(worldHandle)
                || vehicleManager.findVoyageFrame(playerEntityInstance) != null)
            return false;

        if (worldHandle != visitedWorldHandle) {
            this.visitedWorldHandle = worldHandle;
            placeID2SeenSeconds.clear();
            forgetShown();
        }

        Vector3 position = playerEntityInstance.getWorldPositionStruct().getPosition();

        gridInstance.resolveFrame(chunkCoordinate, globeFrameStruct);
        surfacePointStruct.setHome(
                worldHandle, chunkCoordinate, globeFrameStruct.getCanonicalCoordinate(), globeFrameStruct.getTurns());
        placeManager.resolvePlaces(
                surfacePointStruct.resolve(
                        (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + position.x,
                        (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + position.z),
                placeSpotStruct);

        LayoutPlanStruct layoutPlanStruct = settlementManager.findTown(
                worldHandle, surfacePointStruct.getCanonicalX(), position.y, surfacePointStruct.getCanonicalZ());

        this.townPlaceStruct = layoutPlanStruct != null
                ? placeManager.resolveTown(worldHandle, layoutPlanStruct)
                : null;

        return true;
    }

    // Announce \\

    private void announce(WindowInstance windowInstance) {

        PlaceStruct placeStruct = placeSpotStruct.getPlace();
        PlaceStruct surroundingsPlaceStruct = placeSpotStruct.getSurroundings();
        long standingPlaceID = (townPlaceStruct != null ? townPlaceStruct : placeStruct).getPlaceID();

        if (standingPlaceID != enteredPlaceID || surroundingsPlaceStruct.getPlaceID() != enteredSurroundingsID) {
            this.enteredPlaceID = standingPlaceID;
            this.enteredSurroundingsID = surroundingsPlaceStruct.getPlaceID();
            this.enteredSeconds = playSeconds;
        }

        boolean townNew = townPlaceStruct != null && visit(townPlaceStruct);
        boolean placeNew = visit(placeStruct);
        boolean surroundingsNew = visit(surroundingsPlaceStruct);

        visit(placeSpotStruct.getStretch());

        if (titleMenuInstance != null || playSeconds - enteredSeconds < MenuSetting.PLACE_TITLE_ENTER_SECONDS)
            return;

        if (townNew)
            show(windowInstance, townPlaceStruct, placeStruct);

        if (townPlaceStruct != null)
            return;

        if (placeNew && placeSpotStruct.isWithinStretch())
            show(windowInstance, placeStruct, placeSpotStruct.getStretch());
        else if (placeNew)
            show(windowInstance, placeStruct, surroundingsPlaceStruct);
        else if (surroundingsNew && !placeSpotStruct.isWithinStretch())
            show(windowInstance, surroundingsPlaceStruct, surroundingsPlaceStruct);
    }

    private String resolveKingdomName() {

        if (placeSpotStruct.getStretch().isOpenSea())
            return MenuSetting.PLACE_TITLE_NONE;

        KingdomStruct kingdomStruct = kingdomManager.findKingdom(
                visitedWorldHandle, placeSpotStruct.getProvince().getPlaceID());

        return kingdomStruct != null ? kingdomStruct.getKingdomName() : MenuSetting.PLACE_TITLE_NONE;
    }

    private boolean visit(PlaceStruct placeStruct) {

        long placeID = placeStruct.getPlaceID();

        if (playSeconds - placeID2SeenSeconds.get(placeID) > MenuSetting.PLACE_TITLE_FORGET_SECONDS)
            return true;

        placeID2SeenSeconds.putAndMoveToLast(placeID, playSeconds);

        return false;
    }

    private void show(WindowInstance windowInstance, PlaceStruct placeStruct, PlaceStruct aroundPlaceStruct) {

        placeID2SeenSeconds.putAndMoveToLast(placeStruct.getPlaceID(), playSeconds);

        if (townPlaceStruct == null && !placeSpotStruct.isWithinStretch())
            placeID2SeenSeconds.putAndMoveToLast(placeSpotStruct.getSurroundings().getPlaceID(), playSeconds);

        while (placeID2SeenSeconds.size() > MenuSetting.PLACE_TITLE_SEEN_CAPACITY)
            placeID2SeenSeconds.removeFirstDouble();

        boolean aroundNew = aroundPlaceStruct != placeStruct && !isShown(aroundPlaceStruct);
        String kingdomName = resolveKingdomName();
        String newKingdomName = kingdomName.equals(shownKingdomName) ? MenuSetting.PLACE_TITLE_NONE : kingdomName;

        markShown(placeStruct);
        markShown(aroundPlaceStruct);
        this.shownKingdomName = kingdomName;

        this.titleSeconds = 0f;
        this.titleMenuInstance = menuManager.openMenu(MenuSetting.MENU_HUD_PLACE, windowInstance);
        titleMenuInstance.getEntryPoint(MenuSetting.ENTRY_HUD_PLACE_NAME).setFontText(placeStruct.getPlaceName());
        titleMenuInstance.getEntryPoint(MenuSetting.ENTRY_HUD_PLACE_AROUND).setFontText(
                aroundNew ? aroundPlaceStruct.getPlaceName() : newKingdomName);
        titleMenuInstance.getEntryPoint(MenuSetting.ENTRY_HUD_PLACE_KINGDOM).setFontText(
                aroundNew ? newKingdomName : MenuSetting.PLACE_TITLE_NONE);
    }

    // Shown \\

    private boolean isShown(PlaceStruct placeStruct) {
        return isSame(placeStruct, shownPlaceStruct)
                || isSame(placeStruct, shownStretchPlaceStruct)
                || isSame(placeStruct, shownSurroundingsPlaceStruct);
    }

    private boolean isSame(PlaceStruct placeStruct, PlaceStruct shownStruct) {
        return shownStruct != null && shownStruct.getPlaceID() == placeStruct.getPlaceID();
    }

    private void markShown(PlaceStruct placeStruct) {
        if (isSame(placeStruct, placeSpotStruct.getStretch()))
            this.shownStretchPlaceStruct = placeStruct;
        else if (isSame(placeStruct, placeSpotStruct.getSurroundings()))
            this.shownSurroundingsPlaceStruct = placeStruct;
        else
            this.shownPlaceStruct = placeStruct;
    }

    private void forgetShown() {

        this.shownPlaceStruct = null;
        this.shownStretchPlaceStruct = null;
        this.shownSurroundingsPlaceStruct = null;
        this.shownKingdomName = MenuSetting.PLACE_TITLE_NONE;
    }
}
