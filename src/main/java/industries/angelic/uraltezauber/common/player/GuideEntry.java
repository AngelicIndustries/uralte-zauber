package industries.angelic.uraltezauber.common.player;

/** The key persists across renames and translations. Declaration order is the order in the journal. */
public enum GuideEntry {

    WAND("wand"),
    CASTING("casting"),
    LECTERN("lectern"),
    CRYSTALS("crystals"),
    FUSION("fusion"),
    WAND_LIMIT("wand_limit");

    public final String key;

    GuideEntry(String key) {
        this.key = key;
    }
}
