package org.fentanylsolutions.uraltezauber.mixins.late;

import net.minecraft.entity.Entity;

import org.fentanylsolutions.uraltezauber.common.entity.EntityBlazeMinion;
import org.fentanylsolutions.uraltezauber.common.entity.EntityBlazeMinionFireball;
import org.fentanylsolutions.uraltezauber.common.entity.EntityFireSigil;
import org.fentanylsolutions.uraltezauber.common.entity.EntityFirebomb;
import org.fentanylsolutions.uraltezauber.common.entity.EntityForceArrow;
import org.fentanylsolutions.uraltezauber.common.entity.EntityFrostSigil;
import org.fentanylsolutions.uraltezauber.common.entity.EntityLargeMagicFireball;
import org.fentanylsolutions.uraltezauber.common.entity.EntityLightningArrow;
import org.fentanylsolutions.uraltezauber.common.entity.EntityLightningSigil;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicFireball;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicMissile;
import org.fentanylsolutions.uraltezauber.common.entity.EntityPocketFurnace;
import org.fentanylsolutions.uraltezauber.common.entity.EntityRingOfFire;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySparkBomb;
import org.fentanylsolutions.uraltezauber.config.ClientConfig;
import org.spongepowered.asm.mixin.Mixin;

import com.gtnewhorizons.angelica.api.BlockLightProvider;
import com.gtnewhorizons.angelica.dynamiclights.IDynamicLightSource;

/** Adds appropriately colored Angelica lights to persistent luminous spell entities. */
@Mixin({ EntityMagicMissile.class, EntityMagicFireball.class, EntityFirebomb.class, EntitySparkBomb.class,
    EntityFireSigil.class, EntityFrostSigil.class, EntityLightningSigil.class, EntityLightningArrow.class,
    EntityForceArrow.class, EntityPocketFurnace.class, EntityBlazeMinion.class, EntityBlazeMinionFireball.class,
    EntityRingOfFire.class })
public abstract class MixinEntitySpellDynamicLights implements IDynamicLightSource {

    @Override
    public int angelica$getLuminance() {
        if (!ClientConfig.enableDynamicLights) {
            return 0;
        }
        Object spellEntity = this;
        if (spellEntity instanceof EntityPocketFurnace furnace) {
            return furnace.isCooking() ? 14 : 5;
        }
        if (spellEntity instanceof EntityLargeMagicFireball) {
            return 15;
        }
        if (spellEntity instanceof EntityMagicFireball) {
            return 13;
        }
        if (spellEntity instanceof EntityBlazeMinion) {
            return 12;
        }
        if (spellEntity instanceof EntityBlazeMinionFireball) {
            return 10;
        }
        if (spellEntity instanceof EntityRingOfFire) {
            return 12;
        }
        if (spellEntity instanceof EntityFirebomb || spellEntity instanceof EntitySparkBomb) {
            return 12;
        }
        if (spellEntity instanceof EntityMagicMissile) {
            return 10;
        }
        if (spellEntity instanceof EntityFireSigil) {
            return 7;
        }
        if (spellEntity instanceof EntityFrostSigil) {
            return 5;
        }
        if (spellEntity instanceof EntityLightningSigil) {
            return 7;
        }
        if (spellEntity instanceof EntityLightningArrow) {
            return 8;
        }
        if (spellEntity instanceof EntityForceArrow) {
            return 9;
        }
        return 0;
    }

    @Override
    public int angelica$getLuminanceRGB() {
        if (!ClientConfig.enableDynamicLights) {
            return 0;
        }
        Object spellEntity = this;
        if (spellEntity instanceof EntityPocketFurnace furnace) {
            return furnace.isCooking() ? BlockLightProvider.packRGB(14, 7, 1) : BlockLightProvider.packRGB(5, 2, 0);
        }
        if (spellEntity instanceof EntityLargeMagicFireball) {
            return BlockLightProvider.packRGB(15, 8, 1);
        }
        if (spellEntity instanceof EntityMagicFireball) {
            return BlockLightProvider.packRGB(13, 7, 1);
        }
        if (spellEntity instanceof EntityBlazeMinion) {
            return BlockLightProvider.packRGB(12, 6, 1);
        }
        if (spellEntity instanceof EntityBlazeMinionFireball) {
            return BlockLightProvider.packRGB(10, 5, 1);
        }
        if (spellEntity instanceof EntityRingOfFire) {
            return BlockLightProvider.packRGB(12, 6, 1);
        }
        if (spellEntity instanceof EntityFirebomb) {
            return BlockLightProvider.packRGB(12, 6, 1);
        }
        if (spellEntity instanceof EntitySparkBomb) {
            return BlockLightProvider.packRGB(3, 11, 12);
        }
        // Lys gold, Magic Missile's colour
        if (spellEntity instanceof EntityMagicMissile) {
            return BlockLightProvider.packRGB(12, 11, 1);
        }
        if (spellEntity instanceof EntityFireSigil) {
            return BlockLightProvider.packRGB(7, 3, 0);
        }
        if (spellEntity instanceof EntityFrostSigil) {
            return BlockLightProvider.packRGB(2, 4, 5);
        }
        if (spellEntity instanceof EntityLightningSigil) {
            return BlockLightProvider.packRGB(2, 6, 7);
        }
        if (spellEntity instanceof EntityLightningArrow) {
            return BlockLightProvider.packRGB(2, 7, 8);
        }
        if (spellEntity instanceof EntityForceArrow) {
            return BlockLightProvider.packRGB(6, 9, 7);
        }
        return 0;
    }

    @Override
    public double angelica$getDynamicLightY() {
        Entity spellEntity = (Entity) (Object) this;
        return spellEntity.posY + spellEntity.height * 0.5;
    }
}
