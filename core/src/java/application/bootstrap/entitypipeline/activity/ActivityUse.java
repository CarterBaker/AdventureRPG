package application.bootstrap.entitypipeline.activity;

public enum ActivityUse {

    /*
     * How an activity uses the possession it asks for. ON has the being rest
     * on the thing, at the height the possession names, turned along its
     * length; BESIDE has it walk up to the thing and keep the activity there,
     * turned to it; HAND has it take the thing up into its hand and carry it
     * to wherever the activity is kept, setting it back where it stood once
     * done.
     */

    ON,
    BESIDE,
    HAND;

    // Values
    public static final ActivityUse[] VALUES = values();
}
