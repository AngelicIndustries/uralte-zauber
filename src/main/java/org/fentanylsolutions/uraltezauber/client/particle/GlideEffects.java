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
            if (!(candidate instanceof EntityPlayer caster)
                || !ContinuousSpellSounds.INSTANCE.isCasting(caster.getEntityId(), SpellIds.GLIDE)) {
                continue;
            }
            spawnParticles(minecraft, caster);
            if (caster == minecraft.thePlayer) {
                GlideStats stats = localStats(caster);
                if (stats != null && stats.isSupported()) {
                    // Wizardry 1.12 executes continuous spell movement on both
                    // sides. Mirroring that here avoids 20 Hz correction jitter.
                    GlideMovement.apply(caster, stats);
                }
            }
        }
    }

    private static GlideStats localStats(EntityPlayer player) {
        SpellDefinition definition = SpellDataManager.current()
            .get(SpellIds.GLIDE);
        if (definition == null) {
            return null;
        }

        SpellModifiers modifiers = SpellModifiers.empty();
        ItemStack castingStack = player.getItemInUse();
        if (castingStack == null) {
            castingStack = PlayerHandCompat.getPreferredWand(player);
        }
        if (castingStack != null && castingStack.getItem() instanceof WandItem wand) {
            int slotCount = wand.getSpellSlotCount(castingStack);
            if (slotCount > 0 && SpellIds.GLIDE.equals(WandData.getSelectedSpell(castingStack, slotCount))) {
                modifiers = WandProgression.calculateCastModifiers(player, castingStack, wand, definition);
            }
        }
        return GlideStats.resolve(ResolvedSpellProfile.resolve(definition, modifiers));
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
