package org.fentanylsolutions.uraltezauber.common.metamorphosis;

import java.lang.reflect.InvocationTargetException;

import net.minecraft.entity.monster.EntityCaveSpider;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.UralteZauberAPI;
import org.fentanylsolutions.uraltezauber.api.metamorphosis.MetamorphosisForm;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySkeletonMinion;

import cpw.mods.fml.common.Loader;

/** Official transformation cycles which exist in the active 1.7 environment. */
public final class BuiltInMetamorphoses {

    private static final String ET_FUTURUM_MOD_ID = "etfuturum";
    private static final String ET_FUTURUM_COMPAT_CLASS = "org.fentanylsolutions.uraltezauber.common.metamorphosis.EtFuturumMetamorphosisCompat";

    public static void register() {
        UralteZauberAPI.registerMetamorphosisClassCycle(id("pig"), EntityPig.class, EntityPigZombie.class);
        UralteZauberAPI.registerMetamorphosisClassCycle(id("cow"), EntityCow.class, EntityMooshroom.class);
        UralteZauberAPI.registerMetamorphosisClassCycle(id("chicken"), EntityChicken.class, EntityBat.class);
        UralteZauberAPI.registerMetamorphosisClassCycle(id("spider"), EntitySpider.class, EntityCaveSpider.class);
        UralteZauberAPI.registerMetamorphosisClassCycle(id("slime"), EntitySlime.class, EntityMagmaCube.class);

        if (Loader.isModLoaded(ET_FUTURUM_MOD_ID)) {
            registerEtFuturum();
        } else {
            registerSkeletonCycles(null);
        }
    }

    static void registerSkeletonCycles(MetamorphosisForm stray) {
        MetamorphosisForm normal = skeletonForm(0);
        MetamorphosisForm wither = skeletonForm(1);
        if (stray == null) {
            UralteZauberAPI.registerMetamorphosisCycle(id("skeleton"), normal, wither);
            UralteZauberAPI.registerMetamorphosisCycle(
                id("skeleton_minion"),
                skeletonMinionForm(EntitySkeletonMinion.Variant.NORMAL),
                skeletonMinionForm(EntitySkeletonMinion.Variant.WITHER));
        } else {
            UralteZauberAPI.registerMetamorphosisCycle(id("skeleton"), normal, stray, wither);
            UralteZauberAPI.registerMetamorphosisCycle(
                id("skeleton_minion"),
                skeletonMinionForm(EntitySkeletonMinion.Variant.NORMAL),
                skeletonMinionForm(EntitySkeletonMinion.Variant.STRAY),
                skeletonMinionForm(EntitySkeletonMinion.Variant.WITHER));
        }
    }

    static MetamorphosisForm skeletonMinionForm(EntitySkeletonMinion.Variant variant) {
        return MetamorphosisForm.create(
            entity -> entity.getClass() == EntitySkeletonMinion.class
                && ((EntitySkeletonMinion) entity).getMinionVariant() == variant,
            EntitySkeletonMinion::new,
            entity -> ((EntitySkeletonMinion) entity).setMinionVariant(variant));
    }

    static ResourceLocation id(String path) {
        return new ResourceLocation(UralteZauber.MODID, "metamorphosis/" + path);
    }

    private static MetamorphosisForm skeletonForm(int skeletonType) {
        return MetamorphosisForm.create(
            entity -> entity.getClass() == EntitySkeleton.class
                && ((EntitySkeleton) entity).getSkeletonType() == skeletonType,
            EntitySkeleton::new,
            entity -> ((EntitySkeleton) entity).setSkeletonType(skeletonType));
    }

    private static void registerEtFuturum() {
        try {
            Class.forName(ET_FUTURUM_COMPAT_CLASS)
                .getMethod("register")
                .invoke(null);
            UralteZauber.LOG.info("Enabled Et Futurum Requiem Metamorphosis compatibility");
        } catch (ClassNotFoundException | NoSuchMethodException | IllegalAccessException exception) {
            throw new IllegalStateException(
                "Unable to initialize Et Futurum Requiem Metamorphosis compatibility",
                exception);
        } catch (InvocationTargetException exception) {
            throw new IllegalStateException(
                "Unable to initialize Et Futurum Requiem Metamorphosis compatibility",
                exception.getCause());
        }
    }

    private BuiltInMetamorphoses() {}
}
