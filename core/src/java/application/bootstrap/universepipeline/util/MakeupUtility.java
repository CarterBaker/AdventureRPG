package application.bootstrap.universepipeline.util;

import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import application.bootstrap.universepipeline.UniverseSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.shorts.Short2FloatLinkedOpenHashMap;

public class MakeupUtility extends EngineUtility {

    /*
     * What a thing is made of, a makeup: names to their shares of its weight,
     * which together make the whole. parseMakeup() reads one from data, the
     * particles of a substance and the substances of an item, a block or an
     * ore alike, and refuses one that is missing or does not add up. mix()
     * opens a makeup into what its own parts are made of, so substances become
     * atoms, the heaviest share first.
     */

    // Parse \\

    public static ValueMapStruct parseMakeup(
            ArpgObjectStruct ownerArpg,
            String key,
            ToIntFunction<String> resolver,
            String owner) {

        ValueMapStruct makeupValueMapStruct = ProgressionArpgUtility.parseValueMap(ownerArpg, key, resolver, owner);

        for (int i = 0; i < makeupValueMapStruct.size(); i++)
            if (makeupValueMapStruct.getValue(i) <= 0f)
                throwException(owner + " lists a share of " + makeupValueMapStruct.getValue(i) + " under \"" + key
                        + "\" — every share must be greater than 0.");

        if (Math.abs(makeupValueMapStruct.getTotal() - 1f) > UniverseSetting.MAKEUP_TOTAL_TOLERANCE)
            throwException(owner + " must list its shares under \"" + key + "\", and they must add up to 1; they come "
                    + "to " + makeupValueMapStruct.getTotal() + ".");

        return makeupValueMapStruct;
    }

    // Mix \\

    public static ValueMapStruct mix(ValueMapStruct makeupValueMapStruct, IntFunction<ValueMapStruct> partResolver) {

        Short2FloatLinkedOpenHashMap id2Share = new Short2FloatLinkedOpenHashMap();

        for (int i = 0; i < makeupValueMapStruct.size(); i++) {

            ValueMapStruct partValueMapStruct = partResolver.apply(makeupValueMapStruct.getID(i));

            for (int j = 0; j < partValueMapStruct.size(); j++)
                id2Share.addTo(partValueMapStruct.getID(j),
                        partValueMapStruct.getValue(j) * makeupValueMapStruct.getValue(i));
        }

        short[] ids = new short[id2Share.size()];
        float[] shares = new float[ids.length];

        for (int i = 0; i < ids.length; i++)
            takeHeaviest(id2Share, ids, shares, i);

        return new ValueMapStruct(ids, shares);
    }

    private static void takeHeaviest(
            Short2FloatLinkedOpenHashMap id2Share,
            short[] ids,
            float[] shares,
            int index) {

        short heaviestID = EngineSetting.INDEX_NOT_FOUND;
        float heaviestShare = 0f;

        for (short id : id2Share.keySet())
            if (id2Share.get(id) > heaviestShare) {
                heaviestID = id;
                heaviestShare = id2Share.get(id);
            }

        ids[index] = heaviestID;
        shares[index] = heaviestShare;
        id2Share.remove(heaviestID);
    }
}
