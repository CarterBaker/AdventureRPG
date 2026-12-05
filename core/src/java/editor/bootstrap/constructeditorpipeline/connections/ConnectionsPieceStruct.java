package editor.bootstrap.constructeditorpipeline.connections;

import engine.root.StructPackage;

public class ConnectionsPieceStruct extends StructPackage {

    /*
     * One partial construct of the Connections tab's assembly: the construct
     * it stands, the piece and exit it is joined to with the entrance it
     * joins by (none for the first piece, which stands at the origin
     * unturned), and where its connectors put it, settled again whenever a
     * construct changes. The serial names it for as long as it stands, so
     * its layer keeps its key while pieces come and go around it.
     */

    // Identity
    private final int serial;
    private final String constructName;
    private final int parentSerial;
    private final String parentExit;
    private String entrance;

    // Placement
    private long x;
    private int y;
    private long z;
    private int quarterTurns;

    // Constructor \\

    public ConnectionsPieceStruct(
            int serial,
            String constructName,
            int parentSerial,
            String parentExit,
            String entrance) {

        // Identity
        this.serial = serial;
        this.constructName = constructName;
        this.parentSerial = parentSerial;
        this.parentExit = parentExit;
        this.entrance = entrance;
    }

    // Placement \\

    public void place(long x, int y, long z, int quarterTurns) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.quarterTurns = quarterTurns;
    }

    public void setEntrance(String entrance) {
        this.entrance = entrance;
    }

    // Accessible \\

    public int getSerial() {
        return serial;
    }

    public String getConstructName() {
        return constructName;
    }

    // The serial of the piece it is joined to, INDEX_NOT_FOUND for the first piece
    public int getParentSerial() {
        return parentSerial;
    }

    public String getParentExit() {
        return parentExit;
    }

    public String getEntrance() {
        return entrance;
    }

    public long getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public long getZ() {
        return z;
    }

    public int getQuarterTurns() {
        return quarterTurns;
    }
}
