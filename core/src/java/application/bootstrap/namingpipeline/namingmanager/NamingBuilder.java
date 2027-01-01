package application.bootstrap.namingpipeline.namingmanager;

import java.io.File;

import application.bootstrap.namingpipeline.NamingSetting;
import application.bootstrap.namingpipeline.naming.NamingData;
import application.bootstrap.namingpipeline.naming.NamingFormStruct;
import application.bootstrap.namingpipeline.naming.NamingHandle;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

class NamingBuilder extends BuilderPackage {

    /*
     * Parses naming ARPG files and builds NamingHandle instances. Each file holds its "rules", a list of forms under
     * every word it explains, and a form names another word by writing it between angle brackets. A form is cut into
     * its plain texts and its words here, once, so drawing a name reads no text. Bootstrap-only.
     */

    // Internal
    private NamingManager namingManager;

    // Internal \\

    @Override
    protected void get() {
        this.namingManager = get(NamingManager.class);
    }

    // Build \\

    NamingHandle build(File file, File root) {

        String namingName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        ArpgObjectStruct rulesArpg = ArpgUtility.validateObject(
                ArpgUtility.loadObject(file), NamingSetting.NAMING_KEY_RULES);
        Short2ObjectOpenHashMap<NamingFormStruct[]> wordID2Forms = new Short2ObjectOpenHashMap<>();

        for (String word : rulesArpg.keySet())
            wordID2Forms.put(
                    namingManager.registerWord(word),
                    parseForms(ArpgUtility.validateArray(rulesArpg, word), word, namingName));

        NamingHandle namingHandle = create(NamingHandle.class);

        namingHandle.constructor(
                new NamingData(namingName, namingManager.registerNamingName(namingName), wordID2Forms));

        return namingHandle;
    }

    // Parse \\

    private NamingFormStruct[] parseForms(ArpgArrayStruct formArray, String word, String namingName) {

        if (formArray.size() == 0)
            throwException("Naming \"" + namingName + "\" explains \"" + word + "\" with no form at all.");

        NamingFormStruct[] forms = new NamingFormStruct[formArray.size()];

        for (int i = 0; i < forms.length; i++)
            forms[i] = parseForm(formArray.get(i).getAsString(), namingName);

        return forms;
    }

    private NamingFormStruct parseForm(String form, String namingName) {

        ObjectArrayList<String> texts = new ObjectArrayList<>();
        ShortArrayList wordIDs = new ShortArrayList();
        int start = 0;
        int open = form.indexOf(NamingSetting.NAMING_WORD_OPEN);

        while (open != EngineSetting.INDEX_NOT_FOUND) {

            int close = form.indexOf(NamingSetting.NAMING_WORD_CLOSE, open);

            if (close == EngineSetting.INDEX_NOT_FOUND)
                throwException("Naming \"" + namingName + "\" opens a word and never closes it in \"" + form + "\".");

            texts.add(form.substring(start, open));
            wordIDs.add(namingManager.registerWord(form.substring(open + 1, close)));

            start = close + 1;
            open = form.indexOf(NamingSetting.NAMING_WORD_OPEN, start);
        }

        texts.add(form.substring(start));

        return new NamingFormStruct(texts.toArray(new String[0]), wordIDs.toShortArray());
    }
}
