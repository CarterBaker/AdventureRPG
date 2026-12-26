package application.bootstrap.universepipeline.star;

import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3Double;

public class StarSkyStruct extends StructPackage {

    /*
     * The stars as they stand from one place in the universe: the place, in
     * light-years, the picture they are written into, how far the eye may move
     * from the place before the nearest of them would be seen to, and when it
     * was last looked at.
     */

    // Internal
    private final int texture;
    private final Vector3Double place;
    private double reach;
    private long lastUse;

    // Constructor \\

    public StarSkyStruct(int texture) {

        // Internal
        this.texture = texture;
        this.place = new Vector3Double();
        this.reach = -1.0;
    }

    // Accessible \\

    public int getTexture() {
        return texture;
    }

    public Vector3Double getPlace() {
        return place;
    }

    public double getReach() {
        return reach;
    }

    public void setReach(double reach) {
        this.reach = reach;
    }

    public long getLastUse() {
        return lastUse;
    }

    public void setLastUse(long lastUse) {
        this.lastUse = lastUse;
    }
}
