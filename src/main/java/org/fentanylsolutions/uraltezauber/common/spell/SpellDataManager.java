package org.fentanylsolutions.uraltezauber.common.spell;

import java.io.File;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.SpellSnapshot;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellPropertyRegistry;

public final class SpellDataManager {

    private static final SpellPropertyRegistry PROPERTY_REGISTRY = BuiltInSpellProperties.createRegistry();

    private static File overrideDirectory;
    private static volatile SpellSnapshot current;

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
            cpw.mods.fml.common.Loader::isModLoaded).load(overrideDirectory);
    }

    private SpellDataManager() {}
}
