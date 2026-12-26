package application.bootstrap.lawpipeline.crime;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.lawpipeline.LawSetting;
import engine.root.StructPackage;

public class CrimeVisitStruct extends StructPackage {

    /*
     * One player's stay in somebody else's place while it lasts: whose place it is, whether anybody there has noticed
     * the player at all, and whether anybody has noticed it with something of theirs in hand. What the player carries
     * out is judged by it, and it is begun anew at every place.
     */

    // Identity
    private final EntityInstance visitorEntityInstance;

    // State
    private long placeIdentity;
    private boolean noticed;
    private boolean seen;

    // Constructor \\

    public CrimeVisitStruct(EntityInstance visitorEntityInstance) {

        // Identity
        this.visitorEntityInstance = visitorEntityInstance;

        // State
        this.placeIdentity = LawSetting.LAW_PLACE_NONE;
    }

    // Management \\

    public void begin(long placeIdentity) {

        this.placeIdentity = placeIdentity;
        this.noticed = false;
        this.seen = false;
    }

    public void notice(boolean seen) {

        this.noticed = true;
        this.seen |= seen;
    }

    // Accessible \\

    public EntityInstance getVisitor() {
        return visitorEntityInstance;
    }

    public long getPlaceIdentity() {
        return placeIdentity;
    }

    public boolean isNoticed() {
        return noticed;
    }

    public boolean isSeen() {
        return seen;
    }
}
