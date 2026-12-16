package industries.angelic.uraltezauber.common.player;

import java.util.Objects;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.stats.Achievement;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.AchievementPage;
import net.minecraftforge.common.MinecraftForge;

import industries.angelic.uraltezauber.api.spell.event.SpellDiscoverEvent;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.spell.SpellTranslations;
import industries.angelic.uraltezauber.config.GameplayConfig;

/**
 * Server-authoritative entry point for spell discovery and its user feedback.
 */
public final class SpellDiscovery {

    public static final Achievement AWAKENING = new Achievement(
        "achievement.uraltezauber.awakening",
        "uraltezauber.awakening",
        0,
        0,
        ModItems.NOVICE_WAND,
        null);

    public static void registerAchievements() {
        AWAKENING.registerStat();
        AchievementPage.registerAchievementPage(new AchievementPage("Uralte Zauber", AWAKENING));
    }

    public static boolean discover(EntityPlayer player, ResourceLocation spellId, SpellDiscoverEvent.Source source) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(spellId, "spellId");
        Objects.requireNonNull(source, "source");
        if (player.worldObj == null || player.worldObj.isRemote) {
            return false;
        }

        PlayerSpellData data = PlayerSpellData.getOrCreate(player);
        // The cast already succeeded, even if the spell is known or discovery is vetoed.
        boolean firstCast = source == SpellDiscoverEvent.Source.CASTING && data.awaken();
        if (firstCast) player.triggerAchievement(AWAKENING);
        boolean known = data.isDiscovered(spellId);
        if (!known && (MinecraftForge.EVENT_BUS.post(new SpellDiscoverEvent(player, spellId, source))
            || !data.discover(spellId))) return false;
        // Identification can precede casting. It never supplies a journal entry on its own.
        if (source == SpellDiscoverEvent.Source.CASTING) data.addJournalSpell(spellId);
        if (known) return false;

        if (GameplayConfig.enableSpellDiscovery && !player.capabilities.isCreativeMode
            && source != SpellDiscoverEvent.Source.COMMAND) {
            if (!firstCast) player.worldObj.playSoundAtEntity(player, "random.levelup", 1.25F, 1.0F);
            player.addChatMessage(
                new ChatComponentTranslation(
                    "message.uraltezauber.spell.discovered",
                    SpellTranslations.displayName(spellId)));
        }
        return true;
    }

    public static boolean isVisibleTo(EntityPlayer player, ResourceLocation spellId) {
        if (!GameplayConfig.enableSpellDiscovery || player == null || player.capabilities.isCreativeMode) {
            return true;
        }
        PlayerSpellData data = PlayerSpellData.get(player);
        return data != null && data.isDiscovered(spellId);
    }

    private SpellDiscovery() {}
}
