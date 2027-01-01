package application.bootstrap.lorepipeline.aspectmanager;

import java.io.File;

import application.bootstrap.lorepipeline.LoreSetting;
import application.bootstrap.lorepipeline.aspect.AspectData;
import application.bootstrap.lorepipeline.aspect.AspectHandle;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class AspectBuilder extends BuilderPackage {

    /*
     * Parses aspect ARPG files and builds AspectHandle instances. Each file lists its aspects under an "aspects" array,
     * each named by its "name" with the words it is "raised_by", which are mapped to it here. Where a line holds words
     * of several, the aspect listed first is the one asked about. Bootstrap-only.
     */

    // Internal
    private AspectManager aspectManager;

    // Internal \\

    @Override
    protected void get() {
        this.aspectManager = get(AspectManager.class);
    }

    // Build \\

    ObjectArrayList<AspectHandle> build(File arpgFile) {

        ArpgArrayStruct aspectArray = ArpgUtility.validateArray(
                ArpgUtility.loadObject(arpgFile), LoreSetting.ASPECT_KEY_ASPECTS);
        ObjectArrayList<AspectHandle> aspects = new ObjectArrayList<>();

        for (int i = 0; i < aspectArray.size(); i++)
            aspects.add(parseAspect(aspectArray.get(i).getAsObject()));

        return aspects;
    }

    // Parse \\

    private AspectHandle parseAspect(ArpgObjectStruct aspectArpg) {

        String aspectName = ArpgUtility.validateString(aspectArpg, LoreSetting.ASPECT_KEY_NAME);
        ArpgArrayStruct raisedByArray = ArpgUtility.validateArray(aspectArpg, LoreSetting.ASPECT_KEY_RAISED_BY);
        short aspectID = aspectManager.registerAspectName(aspectName);
        AspectHandle aspectHandle = create(AspectHandle.class);

        aspectHandle.constructor(new AspectData(aspectName, aspectID));

        for (int i = 0; i < raisedByArray.size(); i++)
            aspectManager.mapPhrase(raisedByArray.get(i).getAsString(), aspectID);

        return aspectHandle;
    }
}
