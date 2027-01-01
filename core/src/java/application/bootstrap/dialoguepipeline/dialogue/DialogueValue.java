package application.bootstrap.dialoguepipeline.dialogue;

public enum DialogueValue {

    /*
     * What a line may take from the talk itself, written in angle brackets. PLAYER is what the one replying calls
     * whoever spoke — a nickname, a name they asked to be called by, or their own name — NAME the name of the one
     * replying, TITLE the title its profession gives it, SUBJECT the dictionary word that raised the topic, and GIVEN
     * the name whoever spoke gave for themselves, their own name when they gave none. The rest are said of the matters
     * between the two: BILL what the speaker owes for goods in hand, WARE the thing the speaker set down for sale,
     * OFFER what the keeper gives for it, COUNTER the price the keeper would come to if haggled now, CHARGE what the
     * speaker is known to have done and FINE what making it good costs, WANT what the one replying is in need of, WHOM
     * the one it is about, WAY the way to them and REWARD what is given for it, and PLACE what the speaker asked the
     * way to and ROUTE the way there. RANK is the rank talked of and WANTING what the speaker lacks for it, RULER
     * whoever rules here, SEAT the way to where they rule from, REALM the kingdom that holds the land and CROWN who
     * rules all of it, RULE who decides things there, SUCCESSION how power passes on, TAX the share taken of what
     * people earn and LIVING what most of them live by. CALLING is how one of the speaker's class is spoken to. ASKING
     * is what the keeper would sell its shop for and TAKINGS what is waiting for its owner. HUSH is what a witness
     * would take to hold its tongue. HOUR is the part of the day it is, DATE the day itself, SEASON the season, LAND
     * the world they stand on and TOWN the town they stand in, DOING what the one replying is busy with, AGE how many
     * years old it is, and SAID what it said last. KNOWN is everything it knows of the thing it was asked about and
     * LORE the part of it that answers what was asked. OWN is the speaker's own name, whatever it is called here,
     * GUISE who it passes for, BOUNTY what is offered for it and DUE what it is owed for the outlaws it felled. COURSE
     * is what the one replying teaches, LESSONS the hours it does, TUITION what the rest of the term costs and TERM
     * the days left of it.
     */

    PLAYER,
    NAME,
    TITLE,
    SUBJECT,
    GIVEN,
    BILL,
    WARE,
    OFFER,
    COUNTER,
    CHARGE,
    FINE,
    WANT,
    WHOM,
    WAY,
    REWARD,
    PLACE,
    ROUTE,
    RANK,
    WANTING,
    RULER,
    SEAT,
    REALM,
    CROWN,
    RULE,
    SUCCESSION,
    TAX,
    LIVING,
    CALLING,
    ASKING,
    TAKINGS,
    HUSH,
    HOUR,
    DATE,
    SEASON,
    LAND,
    TOWN,
    DOING,
    AGE,
    SAID,
    KNOWN,
    LORE,
    OWN,
    GUISE,
    BOUNTY,
    DUE,
    COURSE,
    LESSONS,
    TUITION,
    TERM;

    // Values
    public static final DialogueValue[] VALUES = values();

    // Utility \\

    public static DialogueValue find(String text, int start, int end) {

        for (int i = 0; i < VALUES.length; i++) {

            String name = VALUES[i].name();

            if (name.length() == end - start && text.regionMatches(true, start, name, 0, name.length()))
                return VALUES[i];
        }

        return null;
    }
}
