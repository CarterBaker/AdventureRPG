package application.bootstrap.worldpipeline.construct;

import engine.root.StructPackage;
import engine.util.mathematics.extras.Direction3Vector;

public class ConstructConnectorStruct extends StructPackage {

    /*
     * One doorway a partial construct is joined to another through, as a
     * modular level kit's sockets are: its name, unique within the piece, its
     * role, the socket naming what it fits, so only pieces cut to meet
     * through it join there, the block of the doorway measured from the
     * construct's origin, and the side it opens out of as authored. Two
     * pieces join when an exit and an entrance of the same socket face each
     * other from neighbouring blocks.
     */

    // Identity
    private final String name;
    private final ConstructConnectorRole role;
    private final String socket;

    // Placement
    private final int offsetX;
    private final int offsetY;
    private final int offsetZ;
    private final Direction3Vector facing;

    // Constructor \\

    public ConstructConnectorStruct(
            String name,
            ConstructConnectorRole role,
            String socket,
            int offsetX,
            int offsetY,
            int offsetZ,
            Direction3Vector facing) {

        // Identity
        this.name = name;
        this.role = role;
        this.socket = socket;

        // Placement
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.offsetZ = offsetZ;
        this.facing = facing;
    }

    // Accessible \\

    public String getName() {
        return name;
    }

    public ConstructConnectorRole getRole() {
        return role;
    }

    public String getSocket() {
        return socket;
    }

    public int getOffsetX() {
        return offsetX;
    }

    public int getOffsetY() {
        return offsetY;
    }

    public int getOffsetZ() {
        return offsetZ;
    }

    public Direction3Vector getFacing() {
        return facing;
    }

    // True when this exit takes that entrance: an exit and an entrance cut for the same socket
    public boolean joins(ConstructConnectorStruct entrance) {
        return role == ConstructConnectorRole.EXIT
                && entrance.role == ConstructConnectorRole.ENTRANCE
                && socket.equals(entrance.socket);
    }
}
