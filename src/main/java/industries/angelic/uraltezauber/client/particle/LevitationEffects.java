package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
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
import industries.angelic.uraltezauber.client.audio.ContinuousSpellSounds;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.spell.LevitationMovement;
import industries.angelic.uraltezauber.common.spell.LevitationStats;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Client prediction and falling sparkle ambience, in the spell's colour, for Levitation. */
@SideOnly(Side.CLIENT)
public final class LevitationEffects {

    public static final LevitationEffects INSTANCE = new LevitationEffects();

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
                || !ContinuousSpellSounds.INSTANCE.isCasting(caster.getEntityId(), SpellIds.LEVITATION)) {
                continue;
            }
            spawnParticle(minecraft, caster);
            if (caster == minecraft.thePlayer) {
                LevitationStats stats = localStats();
                if (stats != null) {
                    // Wizardry 1.12 applies continuous movement on both sides.
                    // Mirroring it locally avoids visible 20 Hz corrections.
                    LevitationMovement.apply(caster, stats);
                }
            }
        }
    }

    private static LevitationStats localStats() {
        SpellDefinition definition = SpellDataManager.current()
            .get(SpellIds.LEVITATION);
        return definition == null ? null
            : LevitationStats.resolve(ResolvedSpellProfile.resolve(definition, SpellModifiers.empty()));
    }

    private static void spawnParticle(Minecraft minecraft, EntityPlayer caster) {
        World world = caster.worldObj;
        IIcon[] sparkleIcons = MagicMissileEffects.sparkleIcons();
        if (world == null || sparkleIcons[0] == null) {
            return;
        }

        double x = caster.posX - 0.25 + world.rand.nextDouble() * 0.5;
        double y = caster.posY + caster.getEyeHeight();
        double z = caster.posZ - 0.25 + world.rand.nextDouble() * 0.5;
        float[] colour = SpellColours.colour(SpellIds.LEVITATION);
        minecraft.effectRenderer.addEffect(
            new EntityMagicSparkleFX(
                world,
                x,
                y,
                z,
                0,
                -0.1,
                0,
                15,
                sparkleIcons,
                colour[0],
                colour[1],
                colour[2],
                colour[0],
                colour[1],
                colour[2]));
    }

    private LevitationEffects() {}
}
