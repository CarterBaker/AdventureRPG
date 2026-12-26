package application.bootstrap.universepipeline.starmanager;

import java.nio.FloatBuffer;

import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.star.StarSkyStruct;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.vectors.Vector3Double;
import engine.util.memory.BufferUtility;

public class StarManager extends ManagerPackage {

    /*
     * Keeps the stars as they are seen from wherever anyone looks. Every star
     * has one place in the universe, so a sky is dealt afresh by
     * StarDealBranch only when the eye has moved far enough for the nearest of
     * them to be seen to shift, which a planet's whole orbit never does and a
     * flight between star systems does all the way. A few skies are kept at
     * once, one to each place looked from, and the one longest unseen gives
     * way to a new one. The sky, the editor's globes and its map of the star
     * system all read the same picture.
     */

    // Internal
    private TextureManager textureManager;

    // Branches
    private StarDealBranch starDealBranch;

    // Skies
    private StarSkyStruct[] starSkyStructs;
    private FloatBuffer pixels;
    private long useCount;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.starDealBranch = create(StarDealBranch.class);

        // Skies
        this.starSkyStructs = new StarSkyStruct[UniverseSetting.STAR_SKY_COUNT];
        this.pixels = BufferUtility.newFloatBuffer(UniverseSetting.STAR_SKY_FLOATS);
    }

    @Override
    protected void get() {
        this.textureManager = get(TextureManager.class);
    }

    @Override
    protected void awake() {
        for (int i = 0; i < starSkyStructs.length; i++)
            starSkyStructs[i] = new StarSkyStruct(textureManager.createHalfFloatTexture2D(
                    new float[UniverseSetting.STAR_SKY_FLOATS],
                    UniverseSetting.STAR_SKY_WIDTH, UniverseSetting.STAR_SKY_HEIGHT,
                    UniverseSetting.STAR_SKY_CHANNELS,
                    EngineSetting.GL_CLAMP_TO_EDGE, EngineSetting.GL_NEAREST));
    }

    // Skies \\

    public int resolveSkyTexture(Vector3Double place) {

        StarSkyStruct starSkyStruct = findSky(place);

        if (place.distance(starSkyStruct.getPlace()) > starSkyStruct.getReach())
            dealSky(starSkyStruct, place);

        starSkyStruct.setLastUse(++useCount);

        return starSkyStruct.getTexture();
    }

    private StarSkyStruct findSky(Vector3Double place) {

        StarSkyStruct longestUnseenStarSkyStruct = starSkyStructs[0];

        for (StarSkyStruct starSkyStruct : starSkyStructs) {

            if (place.distance(starSkyStruct.getPlace()) <= starSkyStruct.getReach())
                return starSkyStruct;

            if (starSkyStruct.getLastUse() < longestUnseenStarSkyStruct.getLastUse())
                longestUnseenStarSkyStruct = starSkyStruct;
        }

        return longestUnseenStarSkyStruct;
    }

    private void dealSky(StarSkyStruct starSkyStruct, Vector3Double place) {

        starSkyStruct.getPlace().set(place);
        starSkyStruct.setReach(starDealBranch.deal(place, pixels) * UniverseSetting.STAR_DRIFT_ANGLE);
        textureManager.updateFloatTexture2D(
                starSkyStruct.getTexture(), UniverseSetting.STAR_SKY_WIDTH, UniverseSetting.STAR_SKY_HEIGHT,
                UniverseSetting.STAR_SKY_CHANNELS, pixels);
    }
}
