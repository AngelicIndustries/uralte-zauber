package industries.angelic.uraltezauber.common.player;

/** The key persists across renames and translations. Declaration order is the order in the journal. */
public enum GuideEntry {

    WAND("wand"),
    CASTING("casting"),
    LECTERN("lectern");

    public final String key;

    GuideEntry(String key) {
        this.key = key;
    }
}
