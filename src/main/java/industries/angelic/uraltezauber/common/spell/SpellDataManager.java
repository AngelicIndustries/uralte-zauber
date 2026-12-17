package industries.angelic.uraltezauber.common.spell;

import java.io.File;
import java.util.LinkedHashSet;
import java.util.Set;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.SpellSnapshot;
import industries.angelic.uraltezauber.api.spell.property.SpellPropertyRegistry;

public final class SpellDataManager {

    private static final SpellPropertyRegistry PROPERTY_REGISTRY = BuiltInSpellProperties.createRegistry();

    private static final Set<String> EXTRA_DOMAINS = new LinkedHashSet<>();

    private static File overrideDirectory;
    private static volatile SpellSnapshot current;

    /** Loads the spells listed in {@code assets/<domain>/spells/index.json} too; call it before initialization. */
    public static synchronized void registerDomain(String domain) {
        if (current != null) {
            throw new IllegalStateException("Spell data is already loaded");
        }
        if (domain == null || domain.isEmpty() || domain.equals(UralteZauber.MODID)) {
            throw new IllegalArgumentException("Invalid spell domain: " + domain);
        }
        EXTRA_DOMAINS.add(domain);
    }

    public static void prepare(File configDirectory) {
        if (overrideDirectory != null) {
            throw new IllegalStateException("Spell data manager is already prepared");
        }
        overrideDirectory = new File(configDirectory, UralteZauber.MODID + File.separator + "spells");
    }

    public static void loadInitialSnapshot() {
        if (overrideDirectory == null) {
            throw new IllegalStateException("Spell data manager is not prepared");
        }
        if (current != null) {
            throw new IllegalStateException("Initial spell snapshot is already loaded");
        }
        PROPERTY_REGISTRY.freeze();
        current = load();
        UralteZauber.LOG.info("Loaded {} spell definitions with data hash {}", current.size(), current.getHash());
    }

    public static SpellSnapshot reload() {
        SpellSnapshot replacement = load();
        current = replacement;
        return replacement;
    }

    public static SpellSnapshot current() {
        SpellSnapshot snapshot = current;
        if (snapshot == null) {
            throw new IllegalStateException("Spell data has not been loaded");
        }
        return snapshot;
    }

    /** Whether spell data has been loaded, as it is in a running game. */
    public static boolean loaded() {
        return current != null;
    }

    public static SpellPropertyRegistry properties() {
        return PROPERTY_REGISTRY;
    }

    private static SpellSnapshot load() {
        return new SpellDataLoader(
            SpellDataManager.class.getClassLoader(),
            PROPERTY_REGISTRY,
            cpw.mods.fml.common.Loader::isModLoaded,
            EXTRA_DOMAINS).load(overrideDirectory);
    }

    private SpellDataManager() {}
}
