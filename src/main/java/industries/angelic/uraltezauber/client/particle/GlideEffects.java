package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.client.audio.ContinuousSpellSounds;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.magic.ChanneledSpells;
import industries.angelic.uraltezauber.common.magic.WandShapes;
import industries.angelic.uraltezauber.common.spell.GlideMovement;
import industries.angelic.uraltezauber.common.spell.GlideStats;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.wand.WandProgression;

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
            if (industries.angelic.uraltezauber.common.spell.ChargeMovement.isCharging(caster)) {
                UtilitySpellEffects.charge(caster);
                if (caster == minecraft.thePlayer)
                    industries.angelic.uraltezauber.common.spell.ChargeMovement.predict(caster);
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
                        industries.angelic.uraltezauber.common.spell.FlightMovement.apply(caster, profile);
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
        var data = industries.angelic.uraltezauber.common.player.PlayerSpellData.get(player);
        if (SpellIds.GLIDE.equals(spellId) && (data == null || !spellId.equals(data.getActiveSpell()))
            && industries.angelic.uraltezauber.api.artefact.ArtefactAccess
                .isActive(player, industries.angelic.uraltezauber.common.item.ModItems.AMULET_GLIDE))
            return ResolvedSpellProfile.resolve(definition, modifiers);
        ItemStack castingStack = player.getItemInUse();
        if (castingStack == null) {
            castingStack = PlayerHandCompat.getPreferredWand(player);
        }
        if (castingStack != null && castingStack.getItem() instanceof WandItem wand) {
            int slotCount = wand.getSpellSlotCount(castingStack);
            if (slotCount > 0 && spellId.equals(WandData.getSelectedSpell(castingStack, slotCount))) {
                var channel = ChanneledSpells.get(spellId);
                modifiers = channel == null
                    ? WandProgression.calculateCastModifiers(player, castingStack, wand, definition)
                    : channel.modifiers(WandShapes.of(castingStack, spellId));
                // The server adds an Emerald Beetle Wing's speed when the cast starts; predict the same movement
                modifiers = modifiers.combine(
                    industries.angelic.uraltezauber.common.item.ArtefactEventHandler.charmModifiers(
                        definition,
                        industries.angelic.uraltezauber.api.spell.casting.SpellCastSource.WAND,
                        false,
                        industries.angelic.uraltezauber.api.artefact.ArtefactAccess
                            .isActive(player, industries.angelic.uraltezauber.common.item.ModItems.CHARM_FLIGHT),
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
