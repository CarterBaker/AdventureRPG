package application.bootstrap.worldpipeline.construct;

public enum ConstructConnectorRole {

    /*
     * Which way a connector of a partial construct leads: a piece is joined
     * to the piece before it through one of its entrances, and the pieces
     * after it are joined on at its exits, so a dungeon grows from its start
     * outward. An exit joins only an entrance of the same socket.
     */

    ENTRANCE,
    EXIT;

    // Values
    public static final ConstructConnectorRole[] VALUES = values();
}
