package application.bootstrap.lorepipeline.loremanager;

import application.bootstrap.entitypipeline.species.SpeciesTraceStruct;
import application.bootstrap.entitypipeline.speciesmanager.SpeciesManager;
import application.bootstrap.lorepipeline.LoreSetting;
import application.bootstrap.lorepipeline.aspectmanager.AspectManager;
import application.bootstrap.lorepipeline.lore.LoreHearerStruct;
import application.bootstrap.lorepipeline.lore.LoreTellingStruct;
import application.bootstrap.lorepipeline.util.LoreWordUtility;
import application.bootstrap.universepipeline.planet.PlanetAtmosphereStruct;
import application.bootstrap.universepipeline.planet.PlanetMoonStruct;
import application.bootstrap.universepipeline.universemanager.UniverseManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class LoreWorldBranch extends LoreSourceBranch {

    /*
     * Tells of the other worlds of the universe, for LoreManager: what each goes round and what moons it has, how warm
     * it is and whether a person could breathe there, and how heavy they would be, all read from the world itself. The
     * world people live on is no subject of its own. Only those who know what is written of space know of the rest.
     */

    // Internal
    private UniverseManager universeManager;
    private WorldManager worldManager;
    private SpeciesManager speciesManager;
    private LoreManager loreManager;
    private AspectManager aspectManager;

    // Aspects
    private short whatAspectID;
    private short dangerAspectID;
    private short howAspectID;

    // Air
    private SpeciesTraceStruct breathSpeciesTraceStruct;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.universeManager = get(UniverseManager.class);
        this.worldManager = get(WorldManager.class);
        this.speciesManager = get(SpeciesManager.class);
        this.loreManager = get(LoreManager.class);
        this.aspectManager = get(AspectManager.class);
    }

    // Gather \\

    @Override
    void gather(LoreIndexBranch loreIndexBranch) {

        ObjectArrayList<String> planetNames = universeManager.getPlanetNames();

        // Aspects
        this.whatAspectID = aspectManager.getAspectIDFromAspectName(LoreSetting.LORE_ASPECT_WHAT);
        this.dangerAspectID = aspectManager.getAspectIDFromAspectName(LoreSetting.LORE_ASPECT_DANGER);
        this.howAspectID = aspectManager.getAspectIDFromAspectName(LoreSetting.LORE_ASPECT_HOW);

        // Air
        this.breathSpeciesTraceStruct = speciesManager
                .getSpeciesHandleFromSpeciesID(
                        speciesManager.getSpeciesIDFromSpeciesName(LoreSetting.LORE_WORLD_BREATHER_SPECIES))
                .getBreathSpeciesTraceStruct();

        for (int i = 0; i < planetNames.size(); i++)
            loreIndexBranch.add(planetNames.get(i), LoreSetting.LORE_SOURCE_WORLDS, i);
    }

    // Tell \\

    @Override
    void tell(int subjectID, LoreHearerStruct loreHearerStruct, LoreTellingStruct loreTellingStruct) {

        String planetName = universeManager.getPlanetNames().get(subjectID);
        WorldHandle worldHandle = worldManager.getWorldHandleFromWorldName(planetName);

        if (worldHandle == worldManager.getActiveWorld()
                || !loreManager.isLoreKnownBy(LoreSetting.LORE_WORLD_KNOWN_AS, loreHearerStruct.getProfessionID()))
            return;

        tellPlace(worldHandle, planetName, loreTellingStruct);
        tellAir(worldHandle.getAtmosphere(), loreTellingStruct);
        loreTellingStruct.beginFact(howAspectID)
                .append(LoreSetting.LORE_WORLD_PULL)
                .append(Math.round(worldHandle.getGravityMultiplier()
                        / worldManager.getActiveWorld().getGravityMultiplier() * LoreSetting.LORE_WORLD_PULL_PARTS))
                .append(LoreSetting.LORE_WORLD_PULL_SHARE);
    }

    private void tellPlace(WorldHandle worldHandle, String planetName, LoreTellingStruct loreTellingStruct) {

        StringBuilder stringBuilder = loreTellingStruct.beginFact(whatAspectID).append(planetName);

        if (!worldHandle.isMoon())
            stringBuilder.append(LoreSetting.LORE_WORLD_ROUND)
                    .append(universeManager.getStarSystemFromPlanetName(planetName).getSystemName());
        else
            stringBuilder.append(LoreSetting.LORE_WORLD_MOON)
                    .append(worldHandle.getParent() == worldManager.getActiveWorld()
                            ? LoreSetting.LORE_WORLD_MOON_HERE
                            : worldHandle.getParent().getWorldName());

        if (!worldHandle.isMoon())
            appendMoons(worldHandle.getMoons(), stringBuilder);

        stringBuilder.append(LoreSetting.LORE_FACT_CLOSE);
    }

    private void appendMoons(PlanetMoonStruct[] planetMoonStructs, StringBuilder stringBuilder) {

        int listed = Math.min(planetMoonStructs.length, LoreSetting.LORE_WORLD_MOONS_LISTED_MAX);

        if (listed == 0)
            return;

        stringBuilder.append(LoreSetting.LORE_WORLD_HAS).append(planetMoonStructs.length)
                .append(LoreSetting.LORE_WORLD_MOONS);

        if (planetMoonStructs.length > 1)
            stringBuilder.append(LoreSetting.LORE_PLURAL_ENDING);

        stringBuilder.append(LoreSetting.LORE_LIST_SEPARATOR);

        for (int i = 0; i < listed; i++) {
            LoreWordUtility.appendSeparator(stringBuilder, i, listed);
            stringBuilder.append(planetMoonStructs[i].getMoonName());
        }

        if (planetMoonStructs.length > listed)
            stringBuilder.append(LoreSetting.LORE_WORLD_MOONS_MORE);
    }

    private void tellAir(PlanetAtmosphereStruct planetAtmosphereStruct, LoreTellingStruct loreTellingStruct) {

        StringBuilder stringBuilder = loreTellingStruct.beginFact(dangerAspectID);
        float temperature = planetAtmosphereStruct.getTemperature();
        int warmth = 0;

        if (planetAtmosphereStruct.getPressure() <= 0f) {
            stringBuilder.append(LoreSetting.LORE_WORLD_AIRLESS);
            return;
        }

        while (warmth < LoreSetting.LORE_WORLD_WARMTH_KELVIN.length
                && temperature >= LoreSetting.LORE_WORLD_WARMTH_KELVIN[warmth])
            warmth++;

        stringBuilder.append(LoreSetting.LORE_WORLD_WARMTH).append(LoreSetting.LORE_WORLD_WARMTH_NAMES[warmth])
                .append(planetAtmosphereStruct.resolvePartialPressure(breathSpeciesTraceStruct.getParticleID(), 0f)
                        >= breathSpeciesTraceStruct.getPartialPressure()
                                ? LoreSetting.LORE_WORLD_BREATHABLE
                                : LoreSetting.LORE_WORLD_CHOKING);
    }
}
