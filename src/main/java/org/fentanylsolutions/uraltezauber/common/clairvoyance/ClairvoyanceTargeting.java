package org.fentanylsolutions.uraltezauber.common.clairvoyance;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;

/** Shared exact-stack interaction used by Clairvoyance wands and scrolls. */
public final class ClairvoyanceTargeting {

    public static boolean remember(EntityPlayer player, World world, int blockX, int blockY, int blockZ, int side) {
        ForgeDirection face = ForgeDirection.getOrientation(side);
        int x = blockX + face.offsetX;
        int y = blockY + face.offsetY;
        int z = blockZ + face.offsetZ;
        if (!ClairvoyanceTarget.isValid(x, y, z)) {
            if (!world.isRemote) {
                player.addChatMessage(new ChatComponentTranslation("spell.uraltezauber.clairvoyance.outofrange"));
            }
            return true;
        }
        if (!world.isRemote) {
            PlayerSpellData.getOrCreate(player)
                .setClairvoyanceTarget(new ClairvoyanceTarget(player.dimension, x, y, z));
            player.addChatMessage(
                new ChatComponentTranslation(
                    "spell.uraltezauber.clairvoyance.confirm",
                    new ChatComponentTranslation("spell.uraltezauber.clairvoyance")));
        }
        return true;
    }

    private ClairvoyanceTargeting() {}
}
