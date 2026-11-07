package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.casting.ArtefactWandCasting;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.Resurrection;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;

/** One serialized escrow wand, never a copy of the player's death inventory. */
public final class AmuletResurrection {

    public static final AmuletResurrection INSTANCE = new AmuletResurrection();
    private static final String KEY = "uraltezauberImmortal";

    public static void recordDeath(EntityPlayerMP player) {
        if (!ArtefactAccess.isActive(player, ModItems.AMULET_RESURRECTION) || player.worldObj.getWorldInfo()
            .isHardcoreModeEnabled()) return;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("eligible", true);
        player.getEntityData()
            .setTag(KEY, tag);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void drops(PlayerDropsEvent event) {
        if (!(event.entityPlayer instanceof EntityPlayerMP player) || !eligible(player)) return;
        NBTTagCompound tag = player.getEntityData()
            .getCompoundTag(KEY);
        if (tag.hasKey("wand")) return;
        var iterator = event.drops.iterator();
        while (iterator.hasNext()) {
            EntityItem drop = iterator.next();
            if (ArtefactWandCasting.inspect(player, drop.getEntityItem(), SpellIds.RESURRECTION) == null) continue;
            tag.setTag(
                "wand",
                drop.getEntityItem()
                    .writeToNBT(new NBTTagCompound()));
            // Released wands go back where the rest of the drops are.
            tag.setInteger("dimension", player.dimension);
            tag.setDouble("x", drop.posX);
            tag.setDouble("y", drop.posY);
            tag.setDouble("z", drop.posZ);
            iterator.remove();
            break;
        }
    }

    private static boolean eligible(EntityPlayerMP player) {
        return GameplayConfig.enableAmuletOfTheImmortal && !player.worldObj.getWorldInfo()
            .isHardcoreModeEnabled()
            && player.getEntityData()
                .getCompoundTag(KEY)
                .getBoolean("eligible");
    }

    private static ArtefactWandCasting.Prepared availableWand(EntityPlayerMP player) {
        NBTTagCompound tag = player.getEntityData()
            .getCompoundTag(KEY);
        return tag.hasKey("wand")
            ? ArtefactWandCasting
                .inspect(player, ItemStack.loadItemStackFromNBT(tag.getCompoundTag("wand")), SpellIds.RESURRECTION)
            : ArtefactWandCasting.find(player, SpellIds.RESURRECTION);
    }

    public static int remainingTicks(EntityPlayerMP player, ArtefactWandCasting.Prepared wand) {
        var death = Resurrection.deathOf(player);
        if (death == null || wand == null || player.isEntityAlive() || !eligible(player)) return -1;
        int wait = Resurrection.waitTicks(
            wand.profile()
                .getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.WAIT_TIME),
            wand.profile()
                .getModifiers()
                .get(BuiltInSpellModifiers.POTENCY));
        long remaining = (long) wait + 1 - (player.worldObj.getTotalWorldTime() - death.time());
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, remaining));
    }

    public static void sendStatus(EntityPlayerMP player) {
        UralteZauberNetwork.sendResurrectionStatus(player, remainingTicks(player, availableWand(player)));
    }

    public static void request(EntityPlayerMP player) {
        if (player.worldObj == null || player.worldObj.isRemote || player.isEntityAlive() || !eligible(player)) return;
        var candidate = availableWand(player);
        if (remainingTicks(player, candidate) != 0) return;
        NBTTagCompound tag = player.getEntityData()
            .getCompoundTag(KEY);
        long now = player.worldObj.getTotalWorldTime();
        if (tag.hasKey("attempt") && now - tag.getLong("attempt") < 20) return;
        tag.setLong("attempt", now);
        var cast = ArtefactWandCasting.prepare(player, candidate);
        if (cast == null || remainingTicks(player, cast) != 0) return;
        Resurrection.revive(player, player, () -> {
            if (!cast.pay(
                player,
                cast.profile()
                    .getManaCost()))
                return false;
            cast.complete(player, false);
            if (tag.hasKey("wand")) tag.setTag(
                "wand",
                cast.stack()
                    .writeToNBT(new NBTTagCompound()));
            return true;
        });
    }

    /**
     * Whether a dying player will be offered self-resurrection, for a mod that would otherwise divert the death, such
     * as Dimensional Doors' Limbo: the death screen button needs a usable Resurrection wand, held back from the drops
     * or, with keepInventory, still carried.
     */
    public static boolean canResurrectSelf(EntityPlayerMP player) {
        if (!GameplayConfig.enableAmuletOfTheImmortal || player.worldObj.getWorldInfo()
            .isHardcoreModeEnabled() || !ArtefactAccess.isActive(player, ModItems.AMULET_RESURRECTION)) return false;
        if (ArtefactWandCasting.find(player, SpellIds.RESURRECTION) != null) return true;
        if (player.worldObj.getGameRules()
            .getGameRuleBooleanValue("keepInventory")) return false;
        for (ItemStack stack : player.inventory.mainInventory)
            if (ArtefactWandCasting.inspect(player, stack, SpellIds.RESURRECTION) != null) return true;
        return false;
    }

    /** Drops the Immortal's claim on a player who turned out not to die, releasing any wand it held back. */
    public static void forget(EntityPlayerMP player) {
        if (player.getEntityData()
            .hasKey(KEY)) release(player, player);
    }

    public static void beginRevival(EntityPlayerMP player) {
        player.getEntityData()
            .getCompoundTag(KEY)
            .setBoolean("reviving", true);
    }

    public static void endRevival(EntityPlayerMP player) {
        player.getEntityData()
            .getCompoundTag(KEY)
            .removeTag("reviving");
    }

    public static void finishRevival(EntityPlayerMP oldPlayer, EntityPlayerMP revived) {
        ItemStack wand = takeWand(oldPlayer);
        if (wand != null && !revived.inventory.addItemStackToInventory(wand)) revived.entityDropItem(wand, 0);
        oldPlayer.getEntityData()
            .removeTag(KEY);
        revived.inventory.markDirty();
    }

    static ItemStack takeWand(EntityPlayer player) {
        return takeWand(
            player.getEntityData()
                .getCompoundTag(KEY));
    }

    static ItemStack takeWand(NBTTagCompound tag) {
        ItemStack stack = tag.hasKey("wand") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("wand")) : null;
        tag.removeTag("wand");
        return stack;
    }

    @SubscribeEvent
    public void clone(net.minecraftforge.event.entity.player.PlayerEvent.Clone event) {
        if (event.original.worldObj.isRemote || !event.wasDeath
            || event.original.getEntityData()
                .getCompoundTag(KEY)
                .getBoolean("reviving"))
            return;
        release(event.original, event.entityPlayer);
    }

    private static void release(EntityPlayer original, EntityPlayer fallback) {
        NBTTagCompound held = original.getEntityData()
            .getCompoundTag(KEY);
        World world = held.hasKey("dimension") ? DimensionManager.getWorld(held.getInteger("dimension")) : null;
        ItemStack wand = takeWand(original);
        if (wand != null) {
            EntityItem drop = world == null
                ? new EntityItem(original.worldObj, original.posX, original.boundingBox.minY, original.posZ, wand)
                : new EntityItem(world, held.getDouble("x"), held.getDouble("y"), held.getDouble("z"), wand);
            // Like the death drops it was held back from.
            drop.delayBeforeCanPickup = 40;
            if (!drop.worldObj.spawnEntityInWorld(drop) && !fallback.inventory.addItemStackToInventory(wand)) {
                // Keep escrow serialized if a world veto prevents dropping and there is no inventory room.
                NBTTagCompound tag = new NBTTagCompound();
                tag.setTag("wand", wand.writeToNBT(new NBTTagCompound()));
                fallback.getEntityData()
                    .setTag(KEY, tag);
                return;
            }
        }
        original.getEntityData()
            .removeTag(KEY);
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!event.player.worldObj.isRemote) release(event.player, event.player);
    }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent event) {
        // A serialized escrow left by an interrupted server session must never silently disappear.
        if (!event.player.worldObj.isRemote) release(event.player, event.player);
    }

    private AmuletResurrection() {}
}
