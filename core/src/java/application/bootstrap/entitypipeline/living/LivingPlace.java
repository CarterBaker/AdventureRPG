package application.bootstrap.entitypipeline.living;

import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;

public enum LivingPlace {

    /*
     * Where a living takes one who has left the home it was born in, and the
     * place it then holds there. LODGE lives with another family in its home,
     * INN takes a room an inn lets, COMMONS sleeps rough where those without
     * a roof gather, SQUAT moves into a home standing empty, and ROAD is out
     * on the roads, travelling or adventuring, found in no town. Each names
     * the kind of place it takes a being to, none for the road.
     */

    LODGE(NpcHouseholdRole.LODGER, NpcPlaceKind.HOME),
    INN(NpcHouseholdRole.GUEST, NpcPlaceKind.INN),
    COMMONS(NpcHouseholdRole.VAGRANT, NpcPlaceKind.COMMONS),
    SQUAT(NpcHouseholdRole.SQUATTER, NpcPlaceKind.HOME),
    ROAD(null, null);

    // Values
    public static final LivingPlace[] VALUES = values();

    // Role
    private final NpcHouseholdRole role;
    private final NpcPlaceKind kind;

    // Constructor \\

    LivingPlace(NpcHouseholdRole role, NpcPlaceKind kind) {
        this.role = role;
        this.kind = kind;
    }

    // Accessible \\

    // The place held where it lives, none on the road
    public NpcHouseholdRole getRole() {
        return role;
    }

    // The kind of place it takes a being to, none on the road
    public NpcPlaceKind getKind() {
        return kind;
    }

    public boolean isInTown() {
        return role != null;
    }
}
