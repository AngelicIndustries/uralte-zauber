package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.world.ChunkPosition;
import net.minecraftforge.event.world.ExplosionEvent;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Applies spell alliance and protection policy to the skull's native explosion. */
public final class SpellWitherSkullExplosionHandler {

    public static final SpellWitherSkullExplosionHandler INSTANCE = new SpellWitherSkullExplosionHandler();

    @SubscribeEvent
    public void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (event.world.isRemote || !(event.explosion.exploder instanceof EntitySpellWitherSkull
            || event.explosion.exploder instanceof EntityMeteor
            || event.explosion.exploder instanceof EntitySpellExplosion
            || event.explosion.exploder instanceof EntityCombustionRune)) {
            return;
        }

        OwnerIdentity owner = event.explosion.exploder instanceof EntitySpellWitherSkull skull
            ? skull.getOwnerIdentity()
            : ((EntityMagicConstruct) event.explosion.exploder).getOwnerIdentity();
        event.getAffectedEntities()
            .removeIf(
                entity -> !SpellDamage.canAffect(owner, entity)
                    || (event.explosion.exploder instanceof EntityCombustionRune
                        || event.explosion.exploder instanceof EntitySpellExplosion)
                        && SpellDamage
                            .isImmune(org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType.BLAST, entity));
        event.getAffectedBlocks()
            .removeIf(position -> !canEdit(owner, event, position));
    }

    private static boolean canEdit(OwnerIdentity owner, ExplosionEvent event, ChunkPosition position) {
        return SpellProtections
            .canEditBlock(owner, event.world, position.chunkPosX, position.chunkPosY, position.chunkPosZ);
    }

    private SpellWitherSkullExplosionHandler() {}
}
