package editor.bootstrap.constructeditorpipeline.constructeditor;

import engine.root.StructPackage;
import engine.util.mathematics.extras.Direction3Vector;

public class ConstructEditorHitStruct extends StructPackage {

    /*
     * Where the pointer's ray meets the construct: the place struck in the
     * grid it was cast through (a cell, or an octant of one) and the face it
     * entered through, or, when it strikes nothing, the place just under the
     * ground plane it crosses with its top face, so the Brush builds on the
     * ground. Reused every frame.
     */

    // Hit
    private boolean hit;
    private int placeX;
    private int placeY;
    private int placeZ;
    private Direction3Vector face;

    // Management \\

    public void clear() {
        this.hit = false;
    }

    public void set(int x, int y, int z, Direction3Vector enteredFace) {

        this.hit = true;
        this.placeX = x;
        this.placeY = y;
        this.placeZ = z;
        this.face = enteredFace;
    }

    // Accessible \\

    public boolean hasHit() {
        return hit;
    }

    public int getPlaceX() {
        return placeX;
    }

    public int getPlaceY() {
        return placeY;
    }

    public int getPlaceZ() {
        return placeZ;
    }

    public Direction3Vector getFace() {
        return face;
    }
}
