package application.bootstrap.questpipeline.quest;

import application.bootstrap.itempipeline.ItemSetting;
import engine.root.StructPackage;

public class QuestRecordStruct extends StructPackage {

    /*
     * One thing somebody asks for, as a player's notebook and its save keep it: the need it is and the key it is known
     * by, which the same need of the same being at the same time always has; who asks, by name and by profession, and
     * where they live; what is wanted; whom it is about, a being or a home elsewhere, and where they were last known to
     * be; what is given for it and until which day it is wanted; and, once written down, the words it was asked in, the
     * day, and how far it has come. Worked out afresh by whoever speaks to the one who asks until it is written down,
     * and kept from then on.
     */

    // Identity
    private final String needName;
    private final long key;
    private final String worldName;

    // Asker
    private long askerIdentity;
    private long askerHome;
    private String askerName;
    private String askerTitle;
    private double askerX;
    private double askerZ;

    // Wanted
    private String called;
    private String itemName;
    private String furnishingName;

    // Subject
    private long subjectIdentity;
    private long subjectHome;
    private String subjectName;
    private double subjectX;
    private double subjectZ;

    // Reward
    private int pay;
    private double dueDay;

    // Written
    private String said;
    private double saidDay;
    private QuestState state;
    private long journalIdentity;

    // Constructor \\

    public QuestRecordStruct(String needName, long key, String worldName) {

        // Identity
        this.needName = needName;
        this.key = key;
        this.worldName = worldName;

        // Asker
        this.askerName = "";
        this.askerTitle = "";

        // Wanted
        this.called = "";
        this.itemName = "";
        this.furnishingName = "";

        // Subject
        this.subjectName = "";

        // Written
        this.said = "";
        this.state = QuestState.OPEN;
    }

    // Management \\

    public void ask(
            long askerIdentity,
            long askerHome,
            String askerName,
            String askerTitle,
            double askerX,
            double askerZ) {

        this.askerIdentity = askerIdentity;
        this.askerHome = askerHome;
        this.askerName = askerName;
        this.askerTitle = askerTitle;
        this.askerX = askerX;
        this.askerZ = askerZ;
    }

    public void want(String called, String itemName, String furnishingName) {

        this.called = called;
        this.itemName = itemName;
        this.furnishingName = furnishingName;
    }

    public void concern(long subjectIdentity, long subjectHome, String subjectName) {

        this.subjectIdentity = subjectIdentity;
        this.subjectHome = subjectHome;
        this.subjectName = subjectName;
    }

    public void locate(double subjectX, double subjectZ) {

        this.subjectX = subjectX;
        this.subjectZ = subjectZ;
    }

    public void promise(int pay, double dueDay) {

        this.pay = pay;
        this.dueDay = dueDay;
    }

    public void write(String said, double saidDay) {

        this.said = said;
        this.saidDay = saidDay;
    }

    public void enter(long journalIdentity) {
        this.journalIdentity = journalIdentity;
    }

    public void setState(QuestState state) {
        this.state = state;
    }

    // Accessible \\

    public String getNeedName() {
        return needName;
    }

    public long getKey() {
        return key;
    }

    public String getWorldName() {
        return worldName;
    }

    public long getAskerIdentity() {
        return askerIdentity;
    }

    public long getAskerHome() {
        return askerHome;
    }

    public String getAskerName() {
        return askerName;
    }

    public String getAskerTitle() {
        return askerTitle;
    }

    public double getAskerX() {
        return askerX;
    }

    public double getAskerZ() {
        return askerZ;
    }

    public String getCalled() {
        return called;
    }

    public String getItemName() {
        return itemName;
    }

    public String getFurnishingName() {
        return furnishingName;
    }

    public long getSubjectIdentity() {
        return subjectIdentity;
    }

    public long getSubjectHome() {
        return subjectHome;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public double getSubjectX() {
        return subjectX;
    }

    public double getSubjectZ() {
        return subjectZ;
    }

    public int getPay() {
        return pay;
    }

    public double getDueDay() {
        return dueDay;
    }

    public String getSaid() {
        return said;
    }

    public double getSaidDay() {
        return saidDay;
    }

    public QuestState getState() {
        return state;
    }

    public long getJournalIdentity() {
        return journalIdentity;
    }

    public boolean isWrittenDown() {
        return journalIdentity != ItemSetting.ITEM_JOURNAL_NONE;
    }
}
