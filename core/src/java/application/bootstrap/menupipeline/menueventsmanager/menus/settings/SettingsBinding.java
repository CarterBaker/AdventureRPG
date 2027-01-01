package application.bootstrap.menupipeline.menueventsmanager.menus.settings;

import application.bootstrap.menupipeline.MenuSetting;
import engine.input.Binding;
import engine.settings.KeyBindings;

public enum SettingsBinding {

    /*
     * The game actions the Controls tab lets a player rebind, in the order
     * they are listed and grouped under their section. Primary stays fixed —
     * it is the button that clicks menus and attacks, so it can never be
     * rebound away. Block is the Secondary binding, and Activate also sets
     * down whatever is held. The cycle and level bindings step through a
     * list of choices and up and down a stack of levels wherever a menu
     * offers them, and the turn bindings turn what is about to be set down
     * either way, so a table can be worked without a pointer. The talk
     * bindings move through the quick replies a talk offers and say one, so a
     * talk can be held without typing, and the page bindings turn the pages
     * of an open book. Each binding names the scopes it is read in: the
     * world's while walking about, the talk's while the talk board is open,
     * the reading's while a book is, the music's while an instrument is played, Play
     * Instrument both, as it enters play mode and leaves it. Only bindings sharing a scope swap keys
     * when rebound, so a note key may be a movement key.
     * Editor bindings are not listed; they stay with the editor.
     */

    MOVE_FORWARD(MenuSetting.SETTINGS_SECTION_MOVEMENT, MenuSetting.SETTINGS_BINDING_MOVE_FORWARD,
            KeyBindings.MOVE_FORWARD, MenuSetting.SETTINGS_SCOPE_WORLD),
    MOVE_BACK(MenuSetting.SETTINGS_SECTION_MOVEMENT, MenuSetting.SETTINGS_BINDING_MOVE_BACK,
            KeyBindings.MOVE_BACK, MenuSetting.SETTINGS_SCOPE_WORLD),
    MOVE_LEFT(MenuSetting.SETTINGS_SECTION_MOVEMENT, MenuSetting.SETTINGS_BINDING_MOVE_LEFT,
            KeyBindings.MOVE_LEFT, MenuSetting.SETTINGS_SCOPE_WORLD),
    MOVE_RIGHT(MenuSetting.SETTINGS_SECTION_MOVEMENT, MenuSetting.SETTINGS_BINDING_MOVE_RIGHT,
            KeyBindings.MOVE_RIGHT, MenuSetting.SETTINGS_SCOPE_WORLD),
    JUMP(MenuSetting.SETTINGS_SECTION_MOVEMENT, MenuSetting.SETTINGS_BINDING_JUMP,
            KeyBindings.JUMP, MenuSetting.SETTINGS_SCOPE_WORLD),
    WALK(MenuSetting.SETTINGS_SECTION_MOVEMENT, MenuSetting.SETTINGS_BINDING_WALK,
            KeyBindings.WALK, MenuSetting.SETTINGS_SCOPE_WORLD),
    SPRINT(MenuSetting.SETTINGS_SECTION_MOVEMENT, MenuSetting.SETTINGS_BINDING_SPRINT,
            KeyBindings.SPRINT, MenuSetting.SETTINGS_SCOPE_WORLD),
    BLOCK(MenuSetting.SETTINGS_SECTION_ACTIONS, MenuSetting.SETTINGS_BINDING_BLOCK,
            KeyBindings.SECONDARY, MenuSetting.SETTINGS_SCOPE_WORLD),
    ACTIVATE(MenuSetting.SETTINGS_SECTION_ACTIONS, MenuSetting.SETTINGS_BINDING_ACTIVATE,
            KeyBindings.ACTIVATE, MenuSetting.SETTINGS_SCOPE_WORLD),
    DRAG(MenuSetting.SETTINGS_SECTION_ACTIONS, MenuSetting.SETTINGS_BINDING_DRAG,
            KeyBindings.DRAG, MenuSetting.SETTINGS_SCOPE_WORLD),
    INVENTORY(MenuSetting.SETTINGS_SECTION_ACTIONS, MenuSetting.SETTINGS_BINDING_INVENTORY,
            KeyBindings.INVENTORY, MenuSetting.SETTINGS_SCOPE_WORLD),
    NOTEBOOK(MenuSetting.SETTINGS_SECTION_ACTIONS, MenuSetting.SETTINGS_BINDING_NOTEBOOK,
            KeyBindings.NOTEBOOK, MenuSetting.SETTINGS_SCOPE_WORLD),
    SCREENSHOT(MenuSetting.SETTINGS_SECTION_ACTIONS, MenuSetting.SETTINGS_BINDING_SCREENSHOT,
            KeyBindings.SCREENSHOT, MenuSetting.SETTINGS_SCOPE_WORLD),
    PHOTO_PANEL(MenuSetting.SETTINGS_SECTION_ACTIONS, MenuSetting.SETTINGS_BINDING_PHOTO_PANEL,
            KeyBindings.PHOTO_PANEL, MenuSetting.SETTINGS_SCOPE_WORLD),
    ROTATE_ITEM(MenuSetting.SETTINGS_SECTION_ACTIONS, MenuSetting.SETTINGS_BINDING_ROTATE_ITEM,
            KeyBindings.ROTATE_ITEM, MenuSetting.SETTINGS_SCOPE_WORLD),
    TURN_LEFT(MenuSetting.SETTINGS_SECTION_ACTIONS, MenuSetting.SETTINGS_BINDING_TURN_LEFT,
            KeyBindings.TURN_LEFT, MenuSetting.SETTINGS_SCOPE_WORLD),
    TURN_RIGHT(MenuSetting.SETTINGS_SECTION_ACTIONS, MenuSetting.SETTINGS_BINDING_TURN_RIGHT,
            KeyBindings.TURN_RIGHT, MenuSetting.SETTINGS_SCOPE_WORLD),
    CYCLE_PREVIOUS(MenuSetting.SETTINGS_SECTION_ACTIONS, MenuSetting.SETTINGS_BINDING_CYCLE_PREVIOUS,
            KeyBindings.CYCLE_PREVIOUS, MenuSetting.SETTINGS_SCOPE_WORLD),
    CYCLE_NEXT(MenuSetting.SETTINGS_SECTION_ACTIONS, MenuSetting.SETTINGS_BINDING_CYCLE_NEXT,
            KeyBindings.CYCLE_NEXT, MenuSetting.SETTINGS_SCOPE_WORLD),
    LEVEL_UP(MenuSetting.SETTINGS_SECTION_ACTIONS, MenuSetting.SETTINGS_BINDING_LEVEL_UP,
            KeyBindings.LEVEL_UP, MenuSetting.SETTINGS_SCOPE_WORLD),
    LEVEL_DOWN(MenuSetting.SETTINGS_SECTION_ACTIONS, MenuSetting.SETTINGS_BINDING_LEVEL_DOWN,
            KeyBindings.LEVEL_DOWN, MenuSetting.SETTINGS_SCOPE_WORLD),
    TALK_UP(MenuSetting.SETTINGS_SECTION_TALK, MenuSetting.SETTINGS_BINDING_TALK_UP,
            KeyBindings.TALK_UP, MenuSetting.SETTINGS_SCOPE_TALK),
    TALK_DOWN(MenuSetting.SETTINGS_SECTION_TALK, MenuSetting.SETTINGS_BINDING_TALK_DOWN,
            KeyBindings.TALK_DOWN, MenuSetting.SETTINGS_SCOPE_TALK),
    TALK_LEFT(MenuSetting.SETTINGS_SECTION_TALK, MenuSetting.SETTINGS_BINDING_TALK_LEFT,
            KeyBindings.TALK_LEFT, MenuSetting.SETTINGS_SCOPE_TALK),
    TALK_RIGHT(MenuSetting.SETTINGS_SECTION_TALK, MenuSetting.SETTINGS_BINDING_TALK_RIGHT,
            KeyBindings.TALK_RIGHT, MenuSetting.SETTINGS_SCOPE_TALK),
    TALK_SAY(MenuSetting.SETTINGS_SECTION_TALK, MenuSetting.SETTINGS_BINDING_TALK_SAY,
            KeyBindings.TALK_SAY, MenuSetting.SETTINGS_SCOPE_TALK),
    PAGE_BACK(MenuSetting.SETTINGS_SECTION_READING, MenuSetting.SETTINGS_BINDING_PAGE_BACK,
            KeyBindings.PAGE_BACK, MenuSetting.SETTINGS_SCOPE_READING),
    PAGE_FORWARD(MenuSetting.SETTINGS_SECTION_READING, MenuSetting.SETTINGS_BINDING_PAGE_FORWARD,
            KeyBindings.PAGE_FORWARD, MenuSetting.SETTINGS_SCOPE_READING),
    PLAY_INSTRUMENT(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_PLAY_INSTRUMENT,
            KeyBindings.PLAY_INSTRUMENT, MenuSetting.SETTINGS_SCOPE_WORLD | MenuSetting.SETTINGS_SCOPE_MUSIC),
    SONGBOOK(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_SONGBOOK,
            KeyBindings.SONGBOOK, MenuSetting.SETTINGS_SCOPE_MUSIC),
    LEAVE_INSTRUMENT(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_LEAVE_INSTRUMENT,
            KeyBindings.LEAVE_INSTRUMENT, MenuSetting.SETTINGS_SCOPE_MUSIC),
    NOTE_C(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_NOTE_C,
            KeyBindings.NOTE_C, MenuSetting.SETTINGS_SCOPE_MUSIC),
    NOTE_C_SHARP(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_NOTE_C_SHARP,
            KeyBindings.NOTE_C_SHARP, MenuSetting.SETTINGS_SCOPE_MUSIC),
    NOTE_D(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_NOTE_D,
            KeyBindings.NOTE_D, MenuSetting.SETTINGS_SCOPE_MUSIC),
    NOTE_D_SHARP(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_NOTE_D_SHARP,
            KeyBindings.NOTE_D_SHARP, MenuSetting.SETTINGS_SCOPE_MUSIC),
    NOTE_E(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_NOTE_E,
            KeyBindings.NOTE_E, MenuSetting.SETTINGS_SCOPE_MUSIC),
    NOTE_F(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_NOTE_F,
            KeyBindings.NOTE_F, MenuSetting.SETTINGS_SCOPE_MUSIC),
    NOTE_F_SHARP(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_NOTE_F_SHARP,
            KeyBindings.NOTE_F_SHARP, MenuSetting.SETTINGS_SCOPE_MUSIC),
    NOTE_G(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_NOTE_G,
            KeyBindings.NOTE_G, MenuSetting.SETTINGS_SCOPE_MUSIC),
    NOTE_G_SHARP(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_NOTE_G_SHARP,
            KeyBindings.NOTE_G_SHARP, MenuSetting.SETTINGS_SCOPE_MUSIC),
    NOTE_A(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_NOTE_A,
            KeyBindings.NOTE_A, MenuSetting.SETTINGS_SCOPE_MUSIC),
    NOTE_A_SHARP(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_NOTE_A_SHARP,
            KeyBindings.NOTE_A_SHARP, MenuSetting.SETTINGS_SCOPE_MUSIC),
    NOTE_B(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_NOTE_B,
            KeyBindings.NOTE_B, MenuSetting.SETTINGS_SCOPE_MUSIC),
    NOTE_HIGH_C(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_NOTE_HIGH_C,
            KeyBindings.NOTE_HIGH_C, MenuSetting.SETTINGS_SCOPE_MUSIC),
    OCTAVE_DOWN(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_OCTAVE_DOWN,
            KeyBindings.OCTAVE_DOWN, MenuSetting.SETTINGS_SCOPE_MUSIC),
    OCTAVE_UP(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_OCTAVE_UP,
            KeyBindings.OCTAVE_UP, MenuSetting.SETTINGS_SCOPE_MUSIC),
    SOFTER(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_SOFTER,
            KeyBindings.SOFTER, MenuSetting.SETTINGS_SCOPE_MUSIC),
    LOUDER(MenuSetting.SETTINGS_SECTION_MUSIC, MenuSetting.SETTINGS_BINDING_LOUDER,
            KeyBindings.LOUDER, MenuSetting.SETTINGS_SCOPE_MUSIC);

    // Values
    public static final SettingsBinding[] VALUES = values();

    // Internal
    private final String section;
    private final String label;
    private final Binding binding;
    private final int scopes;

    // Constructor \\

    SettingsBinding(String section, String label, Binding binding, int scopes) {

        this.section = section;
        this.label = label;
        this.binding = binding;
        this.scopes = scopes;
    }

    // Accessible \\

    public String getSection() {
        return section;
    }

    public String getLabel() {
        return label;
    }

    public Binding getBinding() {
        return binding;
    }

    public boolean sharesScope(SettingsBinding settingsBinding) {
        return (scopes & settingsBinding.scopes) != 0;
    }
}
