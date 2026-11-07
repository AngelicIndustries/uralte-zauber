package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.entity.EntityConfigMatcher;
import org.fentanylsolutions.uraltezauber.common.protection.BlockInteractions;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.fentanylsolutions.uraltezauber.mixininterfaces.ITelekineticIronGolem;

public final class TelekinesisBehavior extends RaySpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.telekinesis";
    private static final float CAST_SOUND_VOLUME = 1;
    private static final float CAST_SOUND_PITCH = 1;
    private static final float AIM_ASSIST = 0.4F;
    private static final double ITEM_PULL_DIVISOR = 6;
    private static final double DISARM_PULL_DIVISOR = 20;

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        Vec3 origin = RayCasting.visualTrace(context.getOrigin(), trace)
            .getOrigin();
        if (target instanceof EntityItem item) {
            applyVelocity(item, calculatePullVelocity(origin, item.posX, item.posY, item.posZ, ITEM_PULL_DIVISOR));
            return true;
        }
        if (!(target instanceof EntityLivingBase living) || !SpellDamage.canAffect(context.getOwner(), living)) {
            return false;
        }
        boolean provoked = provoke(context, living);
        return disarm(context, living, origin) || provoked;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        if (!(context.getCaster() instanceof EntityPlayer player)
            || !BlockInteractions.canInteract(player, context.getWorld(), hit.blockX, hit.blockY, hit.blockZ)) {
            return false;
        }
        Block block = context.getWorld()
            .getBlock(hit.blockX, hit.blockY, hit.blockZ);
        return block
            .onBlockActivated(context.getWorld(), hit.blockX, hit.blockY, hit.blockZ, player, hit.sideHit, 0, 0, 0);
    }

    @Override
    protected float aimAssist() {
        return AIM_ASSIST;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        SpellBehaviorEffects.playSound(context, CAST_SOUND, CAST_SOUND_VOLUME, CAST_SOUND_PITCH);
    }

    private static boolean disarm(SpellCastContext context, EntityLivingBase target, Vec3 origin) {
        if (org.fentanylsolutions.uraltezauber.common.item.AmuletEffects.isAnchored(target)) return false;
        if (!GameplayConfig.allowTelekineticDisarmament
            || !EntityConfigMatcher.matches(target, GameplayConfig.telekinesisDisarmWhitelist)) {
            return false;
        }
        if (target instanceof EntityPlayer targetPlayer && context.getOwner()
            .getEntity() instanceof EntityPlayer casterPlayer && !casterPlayer.canAttackPlayer(targetPlayer)) {
            return false;
        }

        ItemStack held = getHeldObject(target);
        if (held == null) {
            return false;
        }
        EntityItem dropped = target.entityDropItem(held, 0);
        if (dropped == null) {
            return false;
        }
        clearHeldObject(target);
        if (target instanceof EntityPlayer player) {
            player.inventory.markDirty();
            player.inventoryContainer.detectAndSendChanges();
        }

        Vec3 velocity = calculatePullVelocity(origin, target.posX, target.posY, target.posZ, DISARM_PULL_DIVISOR);
        dropped.motionX = velocity.xCoord;
        dropped.motionZ = velocity.zCoord;
        dropped.velocityChanged = true;
        return true;
    }

    private static boolean provoke(SpellCastContext context, EntityLivingBase target) {
        if (!(target instanceof EntityLiving living)) {
            return false;
        }
        if (!(context.getOwner()
            .getEntity() instanceof EntityLivingBase caster)) {
            return false;
        }
        living.setAttackTarget(caster);
        if (living instanceof EntityCreature creature) {
            creature.setTarget(caster);
        }
        if (living instanceof EntityEnderman enderman) {
            enderman.setScreaming(true);
        }
        return true;
    }

    private static ItemStack getHeldObject(EntityLivingBase target) {
        if (target instanceof EntityEnderman enderman) {
            Block carried = enderman.func_146080_bZ();
            if (carried != null && carried != Blocks.air) {
                Item item = Item.getItemFromBlock(carried);
                return item == null ? null : new ItemStack(item, 1, enderman.getCarryingData());
            }
        }
        if (target instanceof EntityIronGolem golem && golem.getHoldRoseTick() > 0) {
            return new ItemStack(Blocks.red_flower, 1, 0);
        }
        return target.getEquipmentInSlot(0);
    }

    private static void clearHeldObject(EntityLivingBase target) {
        if (target instanceof EntityEnderman enderman && enderman.func_146080_bZ() != Blocks.air) {
            enderman.func_146081_a(Blocks.air);
            enderman.setCarryingData(0);
        } else if (target instanceof EntityIronGolem golem && golem.getHoldRoseTick() > 0) {
            ((ITelekineticIronGolem) golem).uraltezauber$dropHeldPoppy();
        } else {
            target.setCurrentItemOrArmor(0, null);
        }
    }

    static Vec3 calculatePullVelocity(Vec3 origin, double targetX, double targetY, double targetZ, double divisor) {
        return Vec3.createVectorHelper(
            (origin.xCoord - targetX) / divisor,
            (origin.yCoord - targetY) / divisor,
            (origin.zCoord - targetZ) / divisor);
    }

    private static void applyVelocity(Entity entity, Vec3 velocity) {
        entity.motionX = velocity.xCoord;
        entity.motionY = velocity.yCoord;
        entity.motionZ = velocity.zCoord;
        entity.velocityChanged = true;
    }
}
