package org.fentanylsolutions.uraltezauber.common.spell;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.entity.EntityDarknessOrb;
import org.fentanylsolutions.uraltezauber.common.entity.EntityIceShard;
import org.fentanylsolutions.uraltezauber.common.entity.EntityIceWraith;
import org.fentanylsolutions.uraltezauber.common.entity.EntityLargeMagicFireball;
import org.fentanylsolutions.uraltezauber.common.entity.EntityLightningDisc;
import org.fentanylsolutions.uraltezauber.common.entity.EntityLightningWraith;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicFireball;
import org.fentanylsolutions.uraltezauber.common.entity.EntityPossessionArrow;
import org.fentanylsolutions.uraltezauber.common.entity.EntityPossessionPotion;
import org.fentanylsolutions.uraltezauber.common.entity.EntityShadowWraith;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpellSnowball;
import org.fentanylsolutions.uraltezauber.common.entity.EntityStormElemental;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockBreaking;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockPlacement;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;

final class PossessionAbilities {

    static void primary(EntityPlayerMP player, EntityLiving body) {
        aim(player, body);
        if (!(body instanceof EntityCreeper)) body.swingItem();
        var trace = RayCasting.trace(body, 3);
        var hit = trace.getHit();
        if (hit == null) return;
        if (body instanceof EntityEnderman enderman && enderman.func_146080_bZ() == Blocks.air
            && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            var world = body.worldObj;
            int x = hit.blockX, y = hit.blockY, z = hit.blockZ;
            var block = world.getBlock(x, y, z);
            int meta = world.getBlockMetadata(x, y, z);
            if (!block.hasTileEntity(meta) && world.getTileEntity(x, y, z) == null
                && EntityEnderman.getCarriable(block)
                && SpellBlockBreaking.canBreak(OwnerIdentity.of(player), world, x, y, z)
                && world.getBlock(x, y, z) == block
                && world.getBlockMetadata(x, y, z) == meta
                && world.setBlockToAir(x, y, z)) {
                enderman.func_146081_a(block);
                enderman.setCarryingData(meta);
            }
            return;
        }
        if (!(body instanceof EntityCreeper) && hit.entityHit != null
            && hit.entityHit != player
            && SpellDamage.canAffect(player, hit.entityHit)) {
            body.attackEntityAsMob(hit.entityHit);
        }
    }

    static void secondary(EntityPlayerMP player, EntityLiving body) {
        aim(player, body);
        var world = body.worldObj;
        var owner = OwnerIdentity.of(player);
        if (body instanceof EntityEnderman enderman) {
            var trace = RayCasting.traceBlocks(SpellCastOrigin.entity(body, owner), 4, false, true);
            var hit = trace.getHit();
            var carried = enderman.func_146080_bZ();
            if (hit == null || carried == Blocks.air) return;
            var side = net.minecraftforge.common.util.ForgeDirection.getOrientation(hit.sideHit);
            int x = hit.blockX + side.offsetX, y = hit.blockY + side.offsetY, z = hit.blockZ + side.offsetZ;
            if (world.getBlock(x, y, z)
                .isReplaceable(world, x, y, z) && world.getTileEntity(x, y, z) == null
                && SpellBlockPlacement.place(player, world, x, y, z, hit.sideHit, carried, enderman.getCarryingData()))
                enderman.func_146081_a(Blocks.air);
            return;
        }
        if (body instanceof EntityCreeper creeper) {
            // Once released this is a real creeper again. Never arm it where player terrain edits are forbidden.
            int r = creeper.getPowered() ? 7 : 4;
            if (!SpellBlockDamage.isAllowed(owner, world)) return;
            for (int x = (int) Math.floor(body.posX) - r; x <= (int) Math.floor(body.posX) + r; x++)
                for (int y = Math.max(0, (int) Math.floor(body.posY) - r); y
                    <= Math.min(world.getHeight() - 1, (int) Math.floor(body.posY) + r); y++)
                    for (int z = (int) Math.floor(body.posZ) - r; z <= (int) Math.floor(body.posZ) + r; z++)
                        if (!world.blockExists(x, y, z) || !SpellProtections.canEditBlock(owner, world, x, y, z))
                            return;
            creeper.func_146079_cb();
            return;
        }
        if (body instanceof EntityLightningWraith) {
            var trace = RayCasting.trace(body, 10);
            if (trace.getHit() != null && trace.getHit().entityHit != null) SpellDamage
                .attackDirect(SpellIds.POSSESSION, owner, trace.getHit().entityHit, 3, SpellDamageType.SHOCK);
            UralteZauberNetwork.sendSpellRayEffect(SpellIds.ARC, trace, body, player.dimension);
            world.playSoundAtEntity(body, "uraltezauber:spell.arc", .7F, 1);
            return;
        }
        var look = body.getLookVec();
        var eye = Vec3.createVectorHelper(body.posX, body.boundingBox.minY + body.getEyeHeight(), body.posZ);
        double distance = exitDistance(body.boundingBox, eye, look) + .35;
        var start = eye.addVector(look.xCoord * distance, look.yCoord * distance, look.zCoord * distance);
        if (world.rayTraceBlocks(
            Vec3.createVectorHelper(eye.xCoord, eye.yCoord, eye.zCoord),
            Vec3.createVectorHelper(start.xCoord, start.yCoord, start.zCoord)) != null) return;
        Entity projectile = null;
        float speed = 1.6F;
        if (body instanceof EntitySnowman) projectile = new EntitySpellSnowball(world, owner, 1);
        else if (body instanceof EntityBlaze)
            projectile = new EntityMagicFireball(world, owner, start.xCoord, start.yCoord, start.zCoord, 5, 5);
        else if (body instanceof EntityGhast) projectile = new EntityLargeMagicFireball(
            world,
            owner,
            start.xCoord,
            start.yCoord,
            start.zCoord,
            new GreaterFireballStats(40, 5, 5, 1, 1));
        else if (body instanceof EntityIceWraith) projectile = new EntityIceShard(world, owner, 3, 200, 0);
        else if (body instanceof EntityShadowWraith)
            projectile = new EntityDarknessOrb(world, owner, start.xCoord, start.yCoord, start.zCoord, 3, 160, 0);
        else if (body instanceof EntityStormElemental) projectile = new EntityLightningDisc(
            world,
            owner,
            start.xCoord,
            start.yCoord,
            start.zCoord,
            LightningDiscStats.resolve(
                ResolvedSpellProfile.resolve(
                    SpellDataManager.current()
                        .require(SpellIds.LIGHTNING_DISC),
                    SpellModifiers.empty())));
        else if (body instanceof EntityWitch) {
            projectile = new EntityPossessionPotion(world, owner);
            speed = .75F;
        }
        if (!(projectile instanceof IProjectile shot)) return;
        // Exit the expanded body, not its unexpanded surface plus a scalar gap (unsafe at diagonal angles).
        distance = exitDistance(
            body.boundingBox.expand(projectile.width / 2 + .35, projectile.height + .35, projectile.width / 2 + .35),
            eye,
            look) + .05;
        start = eye.addVector(look.xCoord * distance, look.yCoord * distance, look.zCoord * distance);
        if (world.rayTraceBlocks(eye, start) != null) return;
        projectile.setPosition(start.xCoord, start.yCoord, start.zCoord);
        if (!world.getCollidingBoundingBoxes(projectile, projectile.boundingBox)
            .isEmpty()) return;
        if (projectile instanceof org.fentanylsolutions.uraltezauber.common.entity.EntityMagicProjectile magic)
            magic.setLaunchBody(body);
        shot.setThrowableHeading(look.xCoord, look.yCoord, look.zCoord, speed, 0);
        if (projectile instanceof EntityMagicFireball fireball) fireball.setLifetime(80);
        if (world.spawnEntityInWorld(projectile)) world.playSoundAtEntity(
            body,
            projectile instanceof EntityMagicFireball ? "mob.ghast.fireball" : "random.bow",
            .8F,
            1);
    }

    static void shootBow(EntityPlayerMP player, EntityLiving body, float power) {
        if (!PossessionBow.supports(body)) return;
        var bow = body.getHeldItem();
        var arrow = new EntityPossessionArrow(body.worldObj, OwnerIdentity.of(player));
        // Physical shooter exclusion is separate from the protected player ownership on this arrow.
        arrow.shootingEntity = body;
        var eye = Vec3.createVectorHelper(body.posX, body.boundingBox.minY + body.getEyeHeight(), body.posZ);
        var look = body.getLookVec();
        double distance = exitDistance(
            body.boundingBox.expand(arrow.width / 2 + .35, arrow.height + .35, arrow.width / 2 + .35),
            eye,
            look) + .05;
        var start = eye.addVector(look.xCoord * distance, look.yCoord * distance, look.zCoord * distance);
        if (body.worldObj.rayTraceBlocks(eye, start) != null) return;
        arrow.setPosition(start.xCoord, start.yCoord, start.zCoord);
        if (!body.worldObj.getCollidingBoundingBoxes(arrow, arrow.boundingBox)
            .isEmpty()) return;
        arrow.setThrowableHeading(look.xCoord, look.yCoord, look.zCoord, power * 3, 0);
        arrow.setIsCritical(power >= 1);
        int damage = net.minecraft.enchantment.EnchantmentHelper
            .getEnchantmentLevel(net.minecraft.enchantment.Enchantment.power.effectId, bow);
        if (damage > 0) arrow.setDamage(arrow.getDamage() + damage * .5 + .5);
        int knockback = net.minecraft.enchantment.EnchantmentHelper
            .getEnchantmentLevel(net.minecraft.enchantment.Enchantment.punch.effectId, bow);
        if (knockback > 0) arrow.setKnockbackStrength(knockback);
        if (net.minecraft.enchantment.EnchantmentHelper
            .getEnchantmentLevel(net.minecraft.enchantment.Enchantment.flame.effectId, bow) > 0) arrow.setFire(100);
        if (body.worldObj.spawnEntityInWorld(arrow)) body.worldObj
            .playSoundAtEntity(body, "random.bow", 1, 1 / (body.worldObj.rand.nextFloat() * .4F + 1.2F) + power * .5F);
    }

    static double exitDistance(AxisAlignedBB box, Vec3 origin, Vec3 look) {
        double result = Double.POSITIVE_INFINITY;
        if (Math.abs(look.xCoord) > 1e-8)
            result = Math.min(result, ((look.xCoord > 0 ? box.maxX : box.minX) - origin.xCoord) / look.xCoord);
        if (Math.abs(look.yCoord) > 1e-8)
            result = Math.min(result, ((look.yCoord > 0 ? box.maxY : box.minY) - origin.yCoord) / look.yCoord);
        if (Math.abs(look.zCoord) > 1e-8)
            result = Math.min(result, ((look.zCoord > 0 ? box.maxZ : box.minZ) - origin.zCoord) / look.zCoord);
        return Double.isFinite(result) ? Math.max(0, result) : 0;
    }

    private static void aim(EntityPlayerMP player, EntityLiving body) {
        body.rotationYawHead = body.rotationYaw;
    }

    private PossessionAbilities() {}
}
