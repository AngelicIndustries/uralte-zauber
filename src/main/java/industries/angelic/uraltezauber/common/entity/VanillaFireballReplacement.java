package industries.angelic.uraltezauber.common.entity;

import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.uraltezauber.config.GameplayConfig;

/** Replaces vanilla fireballs using the official 1.12 Wizardry conversion. */
public final class VanillaFireballReplacement {

    public static final VanillaFireballReplacement INSTANCE = new VanillaFireballReplacement();

    private static final double ACCELERATION_CONVERSION_FACTOR = 10;

    @SubscribeEvent
    public void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (event.world.isRemote || !GameplayConfig.replaceVanillaFireballs) {
            return;
        }
        if (event.entity instanceof EntityLargeFireball vanilla) {
            event.setCanceled(true);
            event.world.spawnEntityInWorld(fromVanilla(vanilla));
        } else if (event.entity instanceof EntitySmallFireball vanilla && shouldReplace(vanilla)) {
            event.setCanceled(true);
            event.world.spawnEntityInWorld(fromVanilla(vanilla));
        }
    }

    static EntityMagicFireball fromVanilla(EntitySmallFireball vanilla) {
        EntityMagicFireball replacement = new EntityMagicFireball(vanilla.worldObj);
        copyCommon(vanilla, replacement);
        if (vanilla.shootingEntity == null) replacement.rememberDispenserLaunch();
        replacement.setSpellDamage(5);
        replacement.setBurnDuration(5);
        replacement.setLifetime(40);
        return replacement;
    }

    static boolean shouldReplace(EntitySmallFireball fireball) {
        return !(fireball instanceof EntityBlazeMinionFireball);
    }

    static EntityLargeMagicFireball fromVanilla(EntityLargeFireball vanilla) {
        EntityLargeMagicFireball replacement = new EntityLargeMagicFireball(vanilla.worldObj);
        copyCommon(vanilla, replacement);
        replacement.setSpellDamage(6);
        replacement.setBurnDuration(0);
        replacement.setLifetime(75);
        replacement.setExplosionPower(vanilla.field_92057_e);
        return replacement;
    }

    private static void copyCommon(EntityFireball vanilla, EntityMagicFireball replacement) {
        if (vanilla.shootingEntity != null) {
            replacement.setThrower(vanilla.shootingEntity);
        }
        replacement.setPosition(vanilla.posX, vanilla.posY, vanilla.posZ);
        replacement.motionX = vanilla.accelerationX * ACCELERATION_CONVERSION_FACTOR;
        replacement.motionY = vanilla.accelerationY * ACCELERATION_CONVERSION_FACTOR;
        replacement.motionZ = vanilla.accelerationZ * ACCELERATION_CONVERSION_FACTOR;
    }

    private VanillaFireballReplacement() {}
}
