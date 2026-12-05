package application.bootstrap.craftingpipeline.drafting;

public enum DraftStorage {

    /*
     * Where a drafting table, or the painter's easel, keeps what is drawn at
     * it. The editor's table writes into the game's assets for every player;
     * a table in the game writes into the player's own saves, shared by every
     * character on the machine.
     */

    ASSETS,
    SAVES
}
