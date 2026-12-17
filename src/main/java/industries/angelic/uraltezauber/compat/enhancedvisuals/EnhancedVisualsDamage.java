package industries.angelic.uraltezauber.compat.enhancedvisuals;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;

import com.sonicjumper.enhancedvisuals.api.EnhancedVisualsAPI;

import cpw.mods.fml.common.Loader;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.damage.ISpellDamageSource;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.common.magic.MagicElement;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;

/**
 * Names spell hits for Enhanced Visuals by their spell, damage type and element, so that each element leaves its own
 * marks on the screen (see {@link EnhancedVisualsMarks}) and damage rules can match them. Its API came after its first
 * snapshot, so an older build is left alone.
 */
public final class EnhancedVisualsDamage {

    /** Whether the client styles spell hits and blessings; only then may it call {@link EnhancedVisualsMarks}. */
    public static boolean screenEffects;

    static final String DAMAGE = UralteZauber.MODID + ":damage/", ELEMENT = UralteZauber.MODID + ":element/";

    public static boolean available() {
        if (!Loader.isModLoaded("sonicvisuals")) return false;
        try {
            Class.forName(
                "com.sonicjumper.enhancedvisuals.api.DamageStyle",
                false,
                EnhancedVisualsDamage.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException error) {
            return false;
        }
    }

    public static void init() {
        EnhancedVisualsAPI.registerDamageTagger(EnhancedVisualsDamage::tags);
    }

    private static Collection<String> tags(EntityLivingBase target, DamageSource source) {
        if (!(source instanceof ISpellDamageSource spell)) return null;
        List<String> tags = new ArrayList<>(3);
        tags.add(
            spell.getSpellId()
                .toString());
        tags.add(
            DAMAGE + spell.getSpellDamageType()
                .name()
                .toLowerCase(Locale.ROOT));
        SpellDefinition definition = SpellDataManager.current()
            .get(spell.getSpellId());
        if (definition != null) tags.add(
            ELEMENT + MagicElement.of(definition.getElement())
                .getSerializedName());
        return tags;
    }

    private EnhancedVisualsDamage() {}
}
