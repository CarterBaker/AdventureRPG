package application.bootstrap.lorepipeline.lore;

import application.bootstrap.lorepipeline.LoreSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class LoreTellingStruct extends StructPackage {

    /*
     * What one being can tell of the thing it was asked about, gathered fact by fact into one text: beginFact() opens
     * the next fact under the aspect it answers and hands back the words to write it with. The fact kept as the answer
     * is the first under the aspect asked about, or the first of all when nothing was asked in particular. A telling
     * whose source holds every aspect it could answer is exact, and falls short when the one asked about is missing.
     * It is told for certain unless its source says how surely it is known, and may be kept back altogether.
     */

    // Asked
    private short askedAspectID;
    private boolean exact;

    // Knowing
    private LoreSureness loreSureness;
    private boolean keptBack;

    // Facts
    private final StringBuilder factsStringBuilder;
    private int factCount;

    // Answer
    private int answerStart;
    private int answerEnd;
    private boolean answered;
    private boolean answering;

    // Constructor \\

    public LoreTellingStruct() {

        // Facts
        this.factsStringBuilder = new StringBuilder();
    }

    // Management \\

    public void begin(short askedAspectID) {

        // Asked
        this.askedAspectID = askedAspectID;
        this.exact = false;

        // Knowing
        this.loreSureness = LoreSureness.SURE;
        this.keptBack = false;

        // Facts
        factsStringBuilder.setLength(0);
        this.factCount = 0;

        // Answer
        this.answered = false;
        this.answering = false;
    }

    public void requireAsked() {
        this.exact = true;
    }

    public void setSureness(LoreSureness loreSureness) {
        this.loreSureness = loreSureness;
    }

    public void keepBack() {
        this.keptBack = true;
    }

    public StringBuilder beginFact(short aspectID) {

        endFacts();

        if (factCount > 0)
            factsStringBuilder.append(LoreSetting.LORE_FACT_SEPARATOR);

        boolean asked = !answered && aspectID == askedAspectID;

        if (asked || factCount == 0) {
            this.answerStart = factsStringBuilder.length();
            this.answering = true;
        }

        this.answered |= asked;
        factCount++;

        return factsStringBuilder;
    }

    public void endFacts() {

        if (answering)
            this.answerEnd = factsStringBuilder.length();

        this.answering = false;
    }

    // Accessible \\

    public boolean hasFacts() {
        return factCount > 0;
    }

    public short getAskedAspectID() {
        return askedAspectID;
    }

    public LoreSureness getSureness() {
        return loreSureness;
    }

    public boolean isKeptBack() {
        return keptBack;
    }

    public boolean isShort() {
        return exact && !answered && loreSureness == LoreSureness.SURE
                && askedAspectID != EngineSetting.REGISTRY_RESERVED_ID;
    }

    public void appendFacts(StringBuilder stringBuilder) {
        stringBuilder.append(factsStringBuilder);
    }

    public void appendAnswer(StringBuilder stringBuilder) {
        stringBuilder.append(factsStringBuilder, answerStart, answerEnd);
    }
}
