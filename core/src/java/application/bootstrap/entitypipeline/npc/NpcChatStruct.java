package application.bootstrap.entitypipeline.npc;

import application.bootstrap.dialoguepipeline.util.DialogueExchangeStruct;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class NpcChatStruct extends StructPackage {

    /*
     * One talk between two residents, held by NpcManager's chat branch: the
     * two who talk, the exchange their turns are held on, the topic it is on,
     * how many lines it has run, how long until the next, and whether a
     * listener has been caught at it. Only the line last said and the line it
     * answered are kept, each with who said it, and a count moves with every
     * line so a view of the talk rewrites only then. The struct is reused for
     * every chat its slot holds; a resident points at the chat it is in, and
     * the chat names its two, and who said each line, by their slots in the
     * resident table, which stay theirs while they live.
     */

    // Speakers
    private int first;
    private int second;

    // Talk
    private final DialogueExchangeStruct exchange;
    private short topicID;
    private int turns;
    private float lineSeconds;
    private boolean noticed;

    // Lines
    private final StringBuilder said;
    private int saidBy;
    private final StringBuilder answered;
    private int answeredBy;
    private int revision;

    // Constructor \\

    public NpcChatStruct(DialogueExchangeStruct exchange) {
        this.first = NpcTableStruct.NONE;
        this.second = NpcTableStruct.NONE;
        this.exchange = exchange;
        this.said = new StringBuilder();
        this.answered = new StringBuilder();
    }

    // Management \\

    public void begin(int first, int second, long seed) {

        this.first = first;
        this.second = second;
        this.topicID = EngineSetting.REGISTRY_RESERVED_ID;
        this.turns = 0;
        this.lineSeconds = 0f;
        this.noticed = false;
        this.saidBy = NpcTableStruct.NONE;
        this.answeredBy = NpcTableStruct.NONE;

        said.setLength(0);
        answered.setLength(0);
        exchange.begin(seed);
    }

    public void end() {
        this.first = NpcTableStruct.NONE;
        this.second = NpcTableStruct.NONE;
    }

    // A line said: what was last said becomes what it answered
    public void record(int speaker, CharSequence line, float seconds) {

        answered.setLength(0);
        answered.append(said);
        said.setLength(0);
        said.append(line);

        this.answeredBy = saidBy;
        this.saidBy = speaker;
        this.lineSeconds = seconds;
        this.turns++;
        this.revision++;
    }

    public void advance(float deltaTime) {
        this.lineSeconds -= deltaTime;
    }

    public void setTopicID(short topicID) {
        this.topicID = topicID;
    }

    public void setNoticed() {
        this.noticed = true;
    }

    // Accessible \\

    public boolean isActive() {
        return first != NpcTableStruct.NONE;
    }

    public int getFirst() {
        return first;
    }

    public int getSecond() {
        return second;
    }

    // The one of the two who did not say the last line
    public int getNextSpeaker() {
        return saidBy == first ? second : first;
    }

    public DialogueExchangeStruct getExchange() {
        return exchange;
    }

    public short getTopicID() {
        return topicID;
    }

    public int getTurns() {
        return turns;
    }

    public boolean isLineDue() {
        return lineSeconds <= 0f;
    }

    public boolean isNoticed() {
        return noticed;
    }

    public CharSequence getSaid() {
        return said;
    }

    public int getSaidBy() {
        return saidBy;
    }

    public CharSequence getAnswered() {
        return answered;
    }

    public int getAnsweredBy() {
        return answeredBy;
    }

    public int getRevision() {
        return revision;
    }
}
