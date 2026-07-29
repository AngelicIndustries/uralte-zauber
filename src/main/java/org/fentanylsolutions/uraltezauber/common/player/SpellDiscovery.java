package org.fentanylsolutions.uraltezauber.common.player;

import java.util.Objects;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.api.spell.event.SpellDiscoverEvent;
import org.fentanylsolutions.uraltezauber.common.spell.SpellTranslations;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

/**
 * Server-authoritative entry point for spell discovery and its user feedback.
 */
public final class SpellDiscovery {

    public static boolean discover(EntityPlayer player, ResourceLocation spellId, SpellDiscoverEvent.Source source) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(spellId, "spellId");
        Objects.requireNonNull(source, "source");
        if (player.worldObj == null || player.worldObj.isRemote) {
            return false;
        }

        PlayerSpellData data = PlayerSpellData.getOrCreate(player);
        if (data.isDiscovered(spellId)
            || MinecraftForge.EVENT_BUS.post(new SpellDiscoverEvent(player, spellId, source))) {
            return false;
        }
        if (!data.discover(spellId)) {
            return false;
        }

        if (GameplayConfig.enableSpellDiscovery && !player.capabilities.isCreativeMode
            && source != SpellDiscoverEvent.Source.COMMAND) {
            player.worldObj.playSoundAtEntity(player, "random.levelup", 1.25F, 1.0F);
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
