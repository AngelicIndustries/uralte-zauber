package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.entity.EntityLightningArcFX;
import industries.angelic.uraltezauber.client.render.FirstPersonLightningRootEffects;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.client.render.WandCastingAnimations;
import industries.angelic.uraltezauber.client.render.WandCastingDiagnostics;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.spell.SpellIds;

@SideOnly(Side.CLIENT)
public final class RaySpellEffects {

    private static final double PARTICLE_SPACING = 0.85;
    private static final double PARTICLE_JITTER = 0.1;

    public static void spawn(ResourceLocation effectId, Vec3 origin, Vec3 direction, double distance,
        int casterEntityId, int targetEntityId, float scale) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null) {
            return;
        }
        if (UtilitySpellEffects.ray(effectId, origin, direction, distance)) return;
        Entity casterEntity = casterEntityId < 0 ? null : world.getEntityByID(casterEntityId);
        EntityLivingBase caster = casterEntity instanceof EntityLivingBase ? (EntityLivingBase) casterEntity : null;
        // The first visual packets arrive before the looping sound state is established. The packet itself is enough
        // to prove that the local continuous ray is active; waiting for audio made its opening frames use the generic
        // player-centred origin even when an exact rendered wand tip was already cached.
        boolean trackLocalCaster = caster == minecraft.thePlayer && SpellCasting.isContinuousRaySpell(effectId);
        boolean trackChainCaster = caster == minecraft.thePlayer && SpellIds.CHAIN_LIGHTNING.equals(effectId);
        boolean correctDisintegrationOrigin = caster == minecraft.thePlayer && SpellIds.DISINTEGRATION.equals(effectId);
        if (trackLocalCaster || trackChainCaster || correctDisintegrationOrigin) {
            Vec3 effectEnd = origin
                .addVector(direction.xCoord * distance, direction.yCoord * distance, direction.zCoord * distance);
            boolean firstPerson = minecraft.gameSettings.thirdPersonView == 0;
            Vec3 renderedTip = WandCastingDiagnostics
                .latestRenderedTip(minecraft.thePlayer, effectId, PlayerHandCompat.getActiveHand(minecraft.thePlayer));
            origin = renderedTip != null ? renderedTip
                : firstPerson
                    ? WandCastingAnimations
                        .firstPersonRayOrigin(minecraft.thePlayer, PlayerHandCompat.getActiveHand(minecraft.thePlayer))
                    : RayCasting.visualOrigin(caster);
            Entity target = targetEntityId < 0 ? null : world.getEntityByID(targetEntityId);
            if (!correctDisintegrationOrigin && target != null && !target.isDead) {
                effectEnd = Vec3
                    .createVectorHelper(target.posX, target.boundingBox.minY + target.height / 2, target.posZ);
            }
            if (correctDisintegrationOrigin || firstPerson || target != null && !target.isDead) {
                // 1.7 Vec3#subtract is reversed: argument minus receiver.
                Vec3 offset = origin.subtract(effectEnd);
                distance = offset.lengthVector();
                if (distance > 1.0E-6) {
                    direction = offset.normalize();
                }
            } else {
                direction = caster.getLookVec()
                    .normalize();
            }
        }
        WandCastingDiagnostics.logRayEffect(effectId, origin, direction, distance, targetEntityId);
        if (trackLocalCaster || trackChainCaster) {
            FirstPersonLightningRootEffects.track(caster, effectId);
        }
        if (SpellIds.ARC.equals(effectId) || SpellIds.CHAIN_LIGHTNING.equals(effectId)
            || SpellIds.STATIC_AURA.equals(effectId)
            || SpellIds.STORMCLOUD.equals(effectId)) {
            spawnArc(
                minecraft,
                world,
                origin,
                direction,
                distance,
                targetEntityId,
                trackChainCaster ? caster : null,
                effectId);
        } else if (SpellIds.LIGHTNING_RAY.equals(effectId) || SpellIds.LIGHTNING_WEB.equals(effectId)) {
            LightningRayEffects.spawnArc(
                origin,
                direction,
                distance,
                targetEntityId,
                trackLocalCaster ? caster : null,
                effectId,
                scale);
        } else if (SpellIds.GUARDIAN_BEAM.equals(effectId) || SpellIds.RAY_OF_PURIFICATION.equals(effectId)) {
            Vec3 end = origin
                .addVector(direction.xCoord * distance, direction.yCoord * distance, direction.zCoord * distance);
            ChannelBeamEffects.spawn(
                SpellIds.GUARDIAN_BEAM.equals(effectId),
                caster,
                targetEntityId < 0 ? null : world.getEntityByID(targetEntityId),
                origin,
                end,
                scale);
        } else if (SpellIds.PARALYSIS.equals(effectId)) {
            Vec3 end = origin
                .addVector(direction.xCoord * distance, direction.yCoord * distance, direction.zCoord * distance);
            float[] colour = SpellColours.colour(SpellIds.PARALYSIS);
            minecraft.effectRenderer
                .addEffect(new EntitySpellBeamFX(world, origin, end, 4, .1, colour[0], colour[1], colour[2]));
            spawnArc(minecraft, world, origin, direction, distance, targetEntityId, null, effectId);
        } else if (SpellIds.GREATER_TELEKINESIS.equals(effectId)) {
            Vec3 end = origin
                .addVector(direction.xCoord * distance, direction.yCoord * distance, direction.zCoord * distance);
            float[] colour = SpellColours.colour(SpellIds.GREATER_TELEKINESIS),
                glow = SpellColours.glow(SpellIds.GREATER_TELEKINESIS);
            var beam = new EntitySpellBeamFX(world, origin, end, 2, .07 * scale, colour[0], colour[1], colour[2]);
            if (trackLocalCaster)
                beam.trackWand(minecraft.thePlayer, effectId, PlayerHandCompat.getActiveHand(minecraft.thePlayer));
            minecraft.effectRenderer.addEffect(beam);
            if (MagicMissileEffects.sparkleIcons()[0] != null) minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    end.xCoord,
                    end.yCoord,
                    end.zCoord,
                    0,
                    .05,
                    0,
                    15,
                    MagicMissileEffects.sparkleIcons(),
                    colour[0],
                    colour[1],
                    colour[2],
                    glow[0],
                    glow[1],
                    glow[2]).scale(.6F));
        } else if (SpellIds.DISINTEGRATION.equals(effectId)) {
            Vec3 end = origin
                .addVector(direction.xCoord * distance, direction.yCoord * distance, direction.zCoord * distance);
            var beam = new EntitySpellBeamFX(world, origin, end, 4, .11 * scale, 1, .3F, 0);
            if (correctDisintegrationOrigin)
                beam.trackWand(minecraft.thePlayer, effectId, PlayerHandCompat.getActiveHand(minecraft.thePlayer));
            minecraft.effectRenderer.addEffect(beam);
            for (int i = 0; i < 8; i++) world.spawnParticle("lava", end.xCoord, end.yCoord, end.zCoord, 0, 0, 0);
        } else if (SpellIds.FLAME_RAY.equals(effectId)) {
            FlameRayEffects.spawn(origin, direction, distance, scale);
        } else if (SpellIds.FIRE_BREATH.equals(effectId)) {
            FlameRayEffects.spawnBreath(origin, direction, distance, scale);
        } else if (SpellIds.FROST_RAY.equals(effectId) || SpellIds.WALL_OF_FROST.equals(effectId)
            || SpellIds.PERMAFROST.equals(effectId)) {
                FrostRayEffects.spawn(origin, direction, distance, scale);
            } else if (SpellIds.LIFE_DRAIN.equals(effectId)) {
                LifeDrainEffects.spawn(origin, direction, distance);
            } else if (SpellIds.WITHER.equals(effectId)) {
                WitherEffects.spawn(origin, direction, distance);
            } else if (SpellIds.ARCANE_JAMMER.equals(effectId)) {
                ArcaneJammerEffects.spawn(origin, direction, distance);
            } else if (SpellIds.CURSE_OF_SOULBINDING.equals(effectId)) {
                SoulbindingEffects.spawn(origin, direction, distance);
            } else if (SpellIds.ENTRAPMENT.equals(effectId)) {
                EntrapmentEffects.spawn(origin, direction, distance);
            } else if (SpellIds.BANISH.equals(effectId)) {
                BanishEffects.spawnRay(origin, direction, distance);
            } else if (SpellIds.POISON.equals(effectId)) {
                PoisonEffects.spawn(origin, direction, distance);
            } else if (SpellIds.BUBBLE.equals(effectId)) {
                BubbleEffects.spawn(origin, direction, distance);
            } else if (SpellIds.SLIME.equals(effectId)) {
                SlimeEffects.spawn(origin, direction, distance);
            } else if (SpellIds.PETRIFY.equals(effectId)) {
                spawnPetrify(minecraft, world, origin, direction, distance);
            } else if (SpellIds.WHIRLWIND.equals(effectId)) {
                WhirlwindEffects.spawn(origin, direction, distance);
            } else if ((SpellIds.FREEZE.equals(effectId) || SpellIds.ICE_STATUE.equals(effectId))
                && MagicMissileEffects.sparkleIcons()[0] != null) {
                    spawnFreeze(minecraft, world, origin, direction, distance);
                } else if (SpellIds.SNARE.equals(effectId)) {
                    SnareEffects.spawn(origin, direction, distance);
                } else if (SpellIds.DETONATE.equals(effectId)) {
                    spawnDetonate(world, origin, direction, distance);
                }
    }

    private static void spawnDetonate(World world, Vec3 origin, Vec3 direction, double distance) {
        for (double position = PARTICLE_SPACING; position <= distance; position += PARTICLE_SPACING) {
            double x = origin.xCoord + position * direction.xCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double y = origin.yCoord + position * direction.yCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double z = origin.zCoord + position * direction.zCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            world.spawnParticle("flame", x, y, z, 0, 0, 0);
        }
    }

    private static void spawnPetrify(Minecraft minecraft, World world, Vec3 origin, Vec3 direction, double distance) {
        if (MagicMissileEffects.sparkleIcons()[0] == null) {
            return;
        }
        for (double position = PARTICLE_SPACING; position <= distance; position += PARTICLE_SPACING) {
            double x = origin.xCoord + position * direction.xCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double y = origin.yCoord + position * direction.yCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double z = origin.zCoord + position * direction.zCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x,
                    y,
                    z,
                    0,
                    0,
                    0,
                    12 + world.rand.nextInt(8),
                    MagicMissileEffects.sparkleIcons(),
                    0.2F,
                    0.2F,
                    0.2F,
                    0.2F,
                    0.2F,
                    0.2F));
            minecraft.effectRenderer.addEffect(new EntityDarkMagicFX(world, x, y, z, 0.1F, 0.1F, 0.1F));
        }
    }

    private static void spawnFreeze(Minecraft minecraft, World world, Vec3 origin, Vec3 direction, double distance) {
        for (double position = PARTICLE_SPACING; position <= distance; position += PARTICLE_SPACING) {
            double x = origin.xCoord + position * direction.xCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double y = origin.yCoord + position * direction.yCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double z = origin.zCoord + position * direction.zCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            float brightness = 0.5F + world.rand.nextFloat() / 2;
            minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x,
                    y,
                    z,
                    0,
                    0,
                    0,
                    12 + world.rand.nextInt(8),
                    MagicMissileEffects.sparkleIcons(),
                    brightness,
                    brightness + 0.1F,
                    1,
                    brightness,
                    brightness + 0.1F,
                    1));
            world.spawnParticle("snowshovel", x, y, z, 0, 0, 0);
        }
    }

    private static void spawnArc(Minecraft minecraft, World world, Vec3 origin, Vec3 direction, double distance,
        int targetEntityId, EntityLivingBase trackedCaster, ResourceLocation effectId) {
        Entity target = targetEntityId < 0 ? null : world.getEntityByID(targetEntityId);
        Vec3 end = origin
            .addVector(direction.xCoord * distance, direction.yCoord * distance, direction.zCoord * distance);
        world.spawnEntityInWorld(
            new EntityLightningArcFX(world, origin, end, target, trackedCaster, distance, effectId));
        if (MagicMissileEffects.lightningIcons()[0] == null) {
            return;
        }

        double centerX = target == null ? end.xCoord : target.posX;
        double centerY = target == null ? end.yCoord : target.boundingBox.minY + target.height / 2;
        double centerZ = target == null ? end.zCoord : target.posZ;
        for (int index = 0; index < 8; index++) {
            double x = centerX + world.rand.nextDouble() - 0.5;
            double y = centerY + world.rand.nextDouble() - 0.5;
            double z = centerZ + world.rand.nextDouble() - 0.5;
            minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x,
                    y,
                    z,
                    0,
                    0,
                    0,
                    3,
                    MagicMissileEffects.lightningIcons(),
                    1,
                    1,
                    1,
                    1,
                    1,
                    1).scale(1.4F));

            x = centerX + world.rand.nextDouble() - 0.5;
            y = centerY + world.rand.nextDouble() - 0.5;
            z = centerZ + world.rand.nextDouble() - 0.5;
            world.spawnParticle("largesmoke", x, y, z, 0, 0, 0);
        }
    }

    private RaySpellEffects() {}
}
