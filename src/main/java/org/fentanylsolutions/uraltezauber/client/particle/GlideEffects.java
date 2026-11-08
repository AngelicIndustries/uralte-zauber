package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.client.audio.ContinuousSpellSounds;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.spell.GlideMovement;
import org.fentanylsolutions.uraltezauber.common.spell.GlideStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.wand.WandProgression;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Client prediction and exact paired leaf/sparkle ambience for Glide. */
@SideOnly(Side.CLIENT)
public final class GlideEffects {

    public static final GlideEffects INSTANCE = new GlideEffects();

    public static void init() {
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null || minecraft.isGamePaused()) {
            return;
        }

        for (Object candidate : world.playerEntities) {
            if (!(candidate instanceof EntityPlayer caster)) continue;
            if (org.fentanylsolutions.uraltezauber.common.spell.ChargeMovement.isCharging(caster)) {
                UtilitySpellEffects.charge(caster);
                if (caster == minecraft.thePlayer)
                    org.fentanylsolutions.uraltezauber.common.spell.ChargeMovement.predict(caster);
            }
            boolean flight = ContinuousSpellSounds.INSTANCE.isCasting(caster.getEntityId(), SpellIds.FLIGHT);
            if (!flight && !ContinuousSpellSounds.INSTANCE.isCasting(caster.getEntityId(), SpellIds.GLIDE)) {
                continue;
            }
            if (flight) spawnFlightParticles(minecraft, caster);
            else spawnParticles(minecraft, caster);
            if (caster == minecraft.thePlayer) {
                if (flight) {
                    var profile = localProfile(caster, SpellIds.FLIGHT);
                    if (profile != null)
                        org.fentanylsolutions.uraltezauber.common.spell.FlightMovement.apply(caster, profile);
                    continue;
                }
                var profile = localProfile(caster, SpellIds.GLIDE);
                GlideStats stats = profile == null ? null : GlideStats.resolve(profile);
                if (stats != null && stats.isSupported()) {
                    // Wizardry 1.12 executes continuous spell movement on both
                    // sides. Mirroring that here avoids 20 Hz correction jitter.
                    GlideMovement.apply(caster, stats);
                }
            }
        }
    }

    private static ResolvedSpellProfile localProfile(EntityPlayer player, net.minecraft.util.ResourceLocation spellId) {
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition == null) {
            return null;
        }

        SpellModifiers modifiers = SpellModifiers.empty();
        var data = org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData.get(player);
        if (SpellIds.GLIDE.equals(spellId) && (data == null || !spellId.equals(data.getActiveSpell()))
            && org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess
                .isActive(player, org.fentanylsolutions.uraltezauber.common.item.ModItems.AMULET_GLIDE))
            return ResolvedSpellProfile.resolve(definition, modifiers);
        ItemStack castingStack = player.getItemInUse();
        if (castingStack == null) {
            castingStack = PlayerHandCompat.getPreferredWand(player);
        }
        if (castingStack != null && castingStack.getItem() instanceof WandItem wand) {
            int slotCount = wand.getSpellSlotCount(castingStack);
            if (slotCount > 0 && spellId.equals(WandData.getSelectedSpell(castingStack, slotCount))) {
                modifiers = WandProgression.calculateCastModifiers(player, castingStack, wand, definition);
                // The server adds an Emerald Beetle Wing's speed when the cast starts; predict the same movement
                modifiers = modifiers.combine(
                    org.fentanylsolutions.uraltezauber.common.item.ArtefactEventHandler.charmModifiers(
                        definition,
                        org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource.WAND,
                        false,
                        org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess
                            .isActive(player, org.fentanylsolutions.uraltezauber.common.item.ModItems.CHARM_FLIGHT),
                        false));
            }
        }
        return ResolvedSpellProfile.resolve(definition, modifiers);
    }

    private static void spawnFlightParticles(Minecraft minecraft, EntityPlayer caster) {
        IIcon[] icons = MagicMissileEffects.sparkleIcons();
        if (icons[0] == null) return;
        for (int i = 0; i < 2; i++) minecraft.effectRenderer.addEffect(
            new EntityMagicSparkleFX(
                caster.worldObj,
                caster.posX - 1 + caster.worldObj.rand.nextDouble() * 2,
                caster.boundingBox.minY + caster.getEyeHeight() - 0.5 + caster.worldObj.rand.nextDouble(),
                caster.posZ - 1 + caster.worldObj.rand.nextDouble() * 2,
                0,
                -0.1,
                0,
                15,
                icons,
                i == 0 ? 0.8F : 1,
                1,
                i == 0 ? 0.5F : 1,
                1,
                1,
                1));
    }

    private static void spawnParticles(Minecraft minecraft, EntityPlayer caster) {
        World world = caster.worldObj;
        IIcon[] sparkleIcons = MagicMissileEffects.sparkleIcons();
        IIcon[] leafIcons = SnareEffects.leafIcons();
        if (world == null || sparkleIcons[0] == null || leafIcons[0] == null) {
            return;
        }

        double x = caster.posX - 0.25 + world.rand.nextDouble() / 2;
        double y = caster.posY + world.rand.nextDouble();
        double z = caster.posZ - 0.25 + world.rand.nextDouble() / 2;
        minecraft.effectRenderer
            .addEffect(new EntityMagicSparkleFX(world, x, y, z, 0, -0.1, 0, 15, sparkleIcons, 1, 1, 1, 1, 1, 1));

        x = caster.posX - 0.25 + world.rand.nextDouble() / 2;
        y = caster.posY + world.rand.nextDouble();
        z = caster.posZ - 0.25 + world.rand.nextDouble() / 2;
        minecraft.effectRenderer
            .addEffect(new EntityGlideLeafFX(world, x, y, z, leafIcons[world.rand.nextInt(leafIcons.length)]));
    }

    private GlideEffects() {}
}
