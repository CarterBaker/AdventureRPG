package application.bootstrap.soundpipeline.sound;

import application.bootstrap.soundpipeline.SoundSetting;

public enum AmbienceLayer {

    /*
     * The loops a window hears around its player, each held by
     * AmbienceSoundSystem at its own intensity every frame: the open wind and
     * its gale, trees stirring calm, windy or in a storm, rain light and
     * heavy, the open sea and a shore, birds by day and crickets by night,
     * and the hush under water.
     */

    WIND(SoundSetting.SOUND_CUE_WIND),
    WIND_STRONG(SoundSetting.SOUND_CUE_WIND_STRONG),
    TREES_CALM(SoundSetting.SOUND_CUE_TREES_CALM),
    TREES_WINDY(SoundSetting.SOUND_CUE_TREES_WINDY),
    TREES_STORMY(SoundSetting.SOUND_CUE_TREES_STORMY),
    RAIN(SoundSetting.SOUND_CUE_RAIN),
    RAIN_HEAVY(SoundSetting.SOUND_CUE_RAIN_HEAVY),
    OCEAN(SoundSetting.SOUND_CUE_OCEAN),
    SHORE(SoundSetting.SOUND_CUE_SHORE),
    BIRDS(SoundSetting.SOUND_CUE_BIRDS),
    CRICKETS(SoundSetting.SOUND_CUE_CRICKETS),
    UNDERWATER(SoundSetting.SOUND_CUE_UNDERWATER);

    // Values
    public static final AmbienceLayer[] VALUES = values();

    // Internal
    private final String cueName;

    // Constructor \\

    AmbienceLayer(String cueName) {
        this.cueName = cueName;
    }

    // Accessible \\

    public String getCueName() {
        return cueName;
    }
}
