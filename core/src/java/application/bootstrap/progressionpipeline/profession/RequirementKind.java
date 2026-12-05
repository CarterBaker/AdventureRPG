package application.bootstrap.progressionpipeline.profession;

public enum RequirementKind {

    /*
     * What a profession requirement reads, named in lower case by profession
     * data. LEVEL, MORALITY, TRADE and SKILL compare a value with the
     * requirement's min and max; DEED compares how many times a counted deed
     * was done; PROFESSION asks that another profession be unlocked; GRANTED
     * asks that the profession itself was granted by an event in the world;
     * DISCOVERED counts what a being has found at or under a name
     * (layout/Castle counts every room of the castle found), compared with
     * the requirement's min and max as a deed's count is.
     */

    LEVEL,
    MORALITY,
    TRADE,
    SKILL,
    DEED,
    PROFESSION,
    GRANTED,
    DISCOVERED
}
