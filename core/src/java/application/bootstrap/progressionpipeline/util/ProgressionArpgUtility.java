package application.bootstrap.progressionpipeline.util;

import java.util.function.ToIntFunction;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.profession.RequirementGroupStruct;
import application.bootstrap.progressionpipeline.profession.RequirementKind;
import application.bootstrap.progressionpipeline.profession.RequirementStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

public class ProgressionArpgUtility extends EngineUtility {

    /*
     * Shared parsing for the progression data files. parseValueMap() reads an
     * optional object of names to numbers into a ValueMapStruct, resolving
     * every name to its registry ID through the owning manager, so an unknown
     * name fails at load with the file and key that named it. parseNames()
     * reads an optional array of names the same way. parseRequirementGroups()
     * reads the "requirements" a profession or a recipe is unlocked by: groups
     * whose "all" list must hold at once, each requirement naming its "kind",
     * the "name" it reads when it reads one, and its "min" and "max", a deed's
     * or a discovery's "count" standing for its min. A discovery's name is a
     * path kept as written, never resolved, so anything the world may yet
     * record can be asked for. Bootstrap-only.
     */

    // Parse \\

    public static ValueMapStruct parseValueMap(
            ArpgObjectStruct ownerArpg,
            String key,
            ToIntFunction<String> resolver,
            String owner) {

        if (!ArpgUtility.hasObject(ownerArpg, key))
            return ValueMapStruct.EMPTY;

        ArpgObjectStruct mapArpg = ownerArpg.getAsObject(key);
        short[] ids = new short[mapArpg.size()];
        float[] values = new float[mapArpg.size()];
        int index = 0;

        for (String name : mapArpg.keySet()) {

            if (!mapArpg.get(name).isValue() || !mapArpg.get(name).getAsValue().isNumber())
                throwException(owner + " lists \"" + name + "\" under \"" + key + "\" without a number.");

            ids[index] = (short) resolver.applyAsInt(name);
            values[index] = mapArpg.get(name).getAsFloat();
            index++;
        }

        return new ValueMapStruct(ids, values);
    }

    public static short[] parseNames(
            ArpgObjectStruct ownerArpg,
            String key,
            ToIntFunction<String> resolver) {

        if (!ArpgUtility.hasArray(ownerArpg, key))
            return new short[0];

        ArpgArrayStruct namesArpg = ownerArpg.getAsArray(key);
        short[] ids = new short[namesArpg.size()];

        for (int i = 0; i < ids.length; i++)
            ids[i] = (short) resolver.applyAsInt(namesArpg.get(i).getAsString());

        return ids;
    }

    // Requirements \\

    public static RequirementGroupStruct[] parseRequirementGroups(
            ArpgObjectStruct ownerArpg,
            String owner,
            ToIntFunction<String> tradeResolver,
            ToIntFunction<String> skillResolver,
            ToIntFunction<String> deedResolver,
            ToIntFunction<String> professionResolver) {

        if (!ArpgUtility.hasArray(ownerArpg, ProgressionSetting.PROGRESSION_ARPG_KEY_REQUIREMENTS))
            return new RequirementGroupStruct[0];

        ArpgArrayStruct groupArray = ownerArpg.getAsArray(ProgressionSetting.PROGRESSION_ARPG_KEY_REQUIREMENTS);
        RequirementGroupStruct[] groups = new RequirementGroupStruct[groupArray.size()];

        for (int i = 0; i < groups.length; i++) {

            ArpgArrayStruct requirementArray = ArpgUtility.validateArray(groupArray.get(i).getAsObject(),
                    ProgressionSetting.PROGRESSION_ARPG_KEY_ALL);
            RequirementStruct[] requirements = new RequirementStruct[requirementArray.size()];

            if (requirements.length == 0)
                throwException(owner + " has a requirement group with nothing in its \"all\" list.");

            for (int j = 0; j < requirements.length; j++)
                requirements[j] = parseRequirement(requirementArray.get(j).getAsObject(), owner, tradeResolver,
                        skillResolver, deedResolver, professionResolver);

            groups[i] = new RequirementGroupStruct(requirements);
        }

        return groups;
    }

    private static RequirementStruct parseRequirement(
            ArpgObjectStruct requirementArpg,
            String owner,
            ToIntFunction<String> tradeResolver,
            ToIntFunction<String> skillResolver,
            ToIntFunction<String> deedResolver,
            ToIntFunction<String> professionResolver) {

        RequirementKind kind = ArpgUtility.toEnum(
                ArpgUtility.validateString(requirementArpg, ProgressionSetting.PROGRESSION_ARPG_KEY_KIND),
                RequirementKind.class);
        float min = ArpgUtility.getFloat(requirementArpg, ProgressionSetting.PROGRESSION_ARPG_KEY_MIN,
                ProgressionSetting.STAT_DEFAULT_MIN);
        float max = ArpgUtility.getFloat(requirementArpg, ProgressionSetting.PROGRESSION_ARPG_KEY_MAX,
                ProgressionSetting.STAT_DEFAULT_MAX);

        short targetID = switch (kind) {
            case TRADE -> (short) tradeResolver.applyAsInt(validateTarget(requirementArpg, owner));
            case SKILL -> (short) skillResolver.applyAsInt(validateTarget(requirementArpg, owner));
            case DEED -> (short) deedResolver.applyAsInt(validateTarget(requirementArpg, owner));
            case PROFESSION -> (short) professionResolver.applyAsInt(validateTarget(requirementArpg, owner));
            default -> EngineSetting.REGISTRY_RESERVED_ID;
        };

        String targetName = kind == RequirementKind.DISCOVERED ? validateTarget(requirementArpg, owner) : null;

        if (kind == RequirementKind.DEED)
            min = ArpgUtility.getInt(requirementArpg, ProgressionSetting.PROGRESSION_ARPG_KEY_COUNT,
                    ProgressionSetting.PROFESSION_DEFAULT_DEED_COUNT);

        if (kind == RequirementKind.DISCOVERED)
            min = ArpgUtility.getInt(requirementArpg, ProgressionSetting.PROGRESSION_ARPG_KEY_COUNT,
                    CraftingSetting.DISCOVERY_DEFAULT_COUNT);

        if (min > max)
            throwException(owner + " has a " + ArpgUtility.toEnumName(kind)
                    + " requirement whose \"min\" is above its \"max\".");

        return new RequirementStruct(kind, targetID, targetName, min, max);
    }

    private static String validateTarget(ArpgObjectStruct requirementArpg, String owner) {

        if (!ArpgUtility.hasString(requirementArpg, ProgressionSetting.PROGRESSION_ARPG_KEY_NAME))
            throwException(owner + " has a requirement that needs the \"name\" of what it reads.");

        return requirementArpg.get(ProgressionSetting.PROGRESSION_ARPG_KEY_NAME).getAsString();
    }
}
