package org.fentanylsolutions.uraltezauber.common.minion;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;

/** What a summoner's charms do to the zombies and skeletons they summon. */
public final class MinionCharms {

    /** Talisman of Transformation: zombies rise as husks, skeletons as strays. */
    public static boolean transforms(Entity summoner) {
        return summoner instanceof EntityPlayer player
            && ArtefactAccess.isActive(player, ModItems.CHARM_MINION_VARIANTS);
    }

    /** Cursed Helm: undead minions that would burn in daylight get a leather cap. */
    public static boolean caps(Entity summoner) {
        return summoner instanceof EntityPlayer player
            && ArtefactAccess.isActive(player, ModItems.CHARM_UNDEAD_HELMETS);
    }

    /**
     * Puts a leather cap on a minion with nothing on its head yet. It never drops, and it can't break: sunlight wears a
     * zombie's or skeleton's helmet down, and a plain leather cap would be gone in seconds.
     */
    public static void cap(EntityLiving minion) {
        if (minion.getEquipmentInSlot(4) != null) return;
        ItemStack cap = new ItemStack(Items.leather_helmet);
        cap.setTagCompound(new NBTTagCompound());
        cap.getTagCompound()
            .setBoolean("Unbreakable", true);
        minion.setCurrentItemOrArmor(4, cap);
        minion.setEquipmentDropChance(4, 0);
    }

    private MinionCharms() {}
}
