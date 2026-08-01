package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemDye;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

import com.mojang.authlib.GameProfile;

/** Official Growth Aura, extended to honour its advertised dispenser availability. */
public final class GrowthAuraBehavior implements SpellBehavior {

    static final double MAX_EFFECT_RADIUS = 16;

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.growth_aura";
    private static final float CAST_SOUND_VOLUME = 0.7F;
    private static final float CAST_SOUND_PITCH = 1.2F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.2F;
    private static final int BONEMEAL_PARTICLE_EFFECT = 2005;

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return !origin.hasCaster() || origin.getCaster() instanceof EntityPlayer;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return source != SpellCastSource.NPC && supportsOrigin(origin);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        EntityPlayer actor = resolveActor(context);
        if (actor == null) {
            return false;
        }
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        int centerX;
        int centerY;
        int centerZ;
        if (context.getCaster() instanceof EntityPlayer player) {
            centerX = MathHelper.floor_double(player.posX);
            centerY = MathHelper.floor_double(player.posY);
            centerZ = MathHelper.floor_double(player.posZ);
        } else {
            centerX = MathHelper.floor_double(context.getX());
            centerY = MathHelper.floor_double(context.getY());
            centerZ = MathHelper.floor_double(context.getZ());
        }
        int grown = growInSphere(context.getWorld(), actor, context.getOwner(), centerX, centerY, centerZ, radius);
        if (grown <= 0) {
            return false;
        }

        float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, CAST_SOUND_VOLUME, pitch);
        return true;
    }

    private static EntityPlayer resolveActor(SpellCastContext context) {
        if (!(context.getWorld() instanceof WorldServer serverWorld)) {
            return null;
        }
        if (context.getCaster() instanceof EntityPlayer player) {
            return player;
        }
        Entity ownerEntity = context.getOwner()
            .getEntity();
        if (ownerEntity instanceof EntityPlayer player && player.worldObj == serverWorld) {
            return player;
        }
        return FakePlayerFactory.get(
            serverWorld,
            new GameProfile(
                context.getOwner()
                    .getId(),
                "[UralteZauber]"));
    }

    static int growInSphere(World world, EntityPlayer actor, OwnerIdentity owner, int centerX, int centerY, int centerZ,
        double radius) {
        if (world == null || actor == null
            || owner == null
            || actor.worldObj != world
            || world.isRemote
            || !Double.isFinite(radius)
            || radius < 0
            || radius > MAX_EFFECT_RADIUS
            || !SpellBlockDamage.isAllowed(owner, world)) {
            return 0;
        }

        return visitSphere(centerX, centerY, centerZ, radius, (x, y, z) -> growAt(world, actor, owner, x, y, z));
    }

    static int visitSphere(int centerX, int centerY, int centerZ, double radius, BlockVisitor visitor) {
        if (visitor == null || !Double.isFinite(radius) || radius < 0 || radius > MAX_EFFECT_RADIUS) {
            return 0;
        }
        int bound = (int) radius;
        double radiusSquared = radius * radius;
        int affected = 0;

        for (int xOffset = -bound; xOffset <= bound; xOffset++) {
            for (int yOffset = -bound; yOffset <= bound; yOffset++) {
                for (int zOffset = -bound; zOffset <= bound; zOffset++) {
                    if (xOffset * xOffset + yOffset * yOffset + zOffset * zOffset > radiusSquared) {
                        continue;
                    }
                    if (visitor.visit(centerX + xOffset, centerY + yOffset, centerZ + zOffset)) {
                        affected++;
                    }
                }
            }
        }
        return affected;
    }

    static boolean growAt(World world, EntityPlayer actor, OwnerIdentity owner, int x, int y, int z) {
        if (y < 0 || y >= world.getHeight() || !world.blockExists(x, y, z)) {
            return false;
        }
        Block block = world.getBlock(x, y, z);
        if (!(block instanceof IGrowable growable) || !growable.func_149851_a(world, x, y, z, false)
            || !SpellProtections.canEditBlock(owner, world, x, y, z)
            || !world.canMineBlock(actor, x, y, z)
            || !actor.canPlayerEdit(x, y, z, 1, actor.getHeldItem())) {
            return false;
        }

        ItemStack bonemeal = new ItemStack(Items.dye, 1, 15);
        if (!ItemDye.applyBonemeal(bonemeal, world, x, y, z, actor)) {
            return false;
        }
        world.playAuxSFX(BONEMEAL_PARTICLE_EFFECT, x, y, z, 0);
        return true;
    }

    @FunctionalInterface
    interface BlockVisitor {

        boolean visit(int x, int y, int z);
    }
}
