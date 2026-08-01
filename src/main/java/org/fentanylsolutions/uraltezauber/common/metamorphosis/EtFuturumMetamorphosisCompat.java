package org.fentanylsolutions.uraltezauber.common.metamorphosis;

import net.minecraft.entity.monster.EntityZombie;

import org.fentanylsolutions.uraltezauber.api.UralteZauberAPI;
import org.fentanylsolutions.uraltezauber.api.metamorphosis.MetamorphosisForm;
import org.fentanylsolutions.uraltezauber.common.entity.EntityZombieMinion;

import ganymedes01.etfuturum.configuration.configs.ConfigEntities;
import ganymedes01.etfuturum.entities.EntityHusk;
import ganymedes01.etfuturum.entities.EntityStray;

/** Direct integration isolated so this class is never loaded without Et Futurum. */
public final class EtFuturumMetamorphosisCompat {

    public static void register() {
        BuiltInMetamorphoses
            .registerSkeletonCycles(ConfigEntities.enableStray ? MetamorphosisForm.forClass(EntityStray.class) : null);
        if (ConfigEntities.enableHusk) {
            UralteZauberAPI.registerMetamorphosisClassCycle(
                BuiltInMetamorphoses.id("zombie"),
                EntityZombie.class,
                EntityHusk.class);
            UralteZauberAPI.registerMetamorphosisCycle(
                BuiltInMetamorphoses.id("zombie_minion"),
                zombieMinionForm(EntityZombieMinion.Variant.NORMAL),
                zombieMinionForm(EntityZombieMinion.Variant.HUSK));
        }
    }

    private static MetamorphosisForm zombieMinionForm(EntityZombieMinion.Variant variant) {
        return MetamorphosisForm.create(
            entity -> entity.getClass() == EntityZombieMinion.class
                && ((EntityZombieMinion) entity).getMinionVariant() == variant,
            EntityZombieMinion::new,
            entity -> ((EntityZombieMinion) entity).setMinionVariant(variant));
    }

    private EtFuturumMetamorphosisCompat() {}
}
