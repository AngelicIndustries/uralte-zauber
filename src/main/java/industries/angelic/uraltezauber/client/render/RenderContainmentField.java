package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.effect.PotionContainment;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** A proximity-revealed cage visible to its captive; animated, smoothly faded, scene-depth tested. */
public final class RenderContainmentField implements SoftProjectileRenderPass.Renderer {

    public static final RenderContainmentField INSTANCE = new RenderContainmentField();
    private static final ResourceLocation[] FRAMES = new ResourceLocation[8];
    static {
        for (int i = 0; i < 8; i++)
            FRAMES[i] = new ResourceLocation("uraltezauber:textures/environment/containment_field_" + i + ".png");
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void enqueue(RenderWorldLastEvent event) {
        var player = Minecraft.getMinecraft().thePlayer;
        if (player != null && ModPotions.containment != null
            && player.isPotionActive(ModPotions.containment)
            && PotionContainment.anchor(player) != null) SoftProjectileRenderPass.INSTANCE.enqueue(player, this);
    }

    @Override
    public void renderDeferred(Entity entity, float partial) {
        var player = Minecraft.getMinecraft().thePlayer;
        if (entity != player) return;
        var effect = player.getActivePotionEffect(ModPotions.containment);
        var center = PotionContainment.anchor(player);
        if (effect == null || center == null) return;
        double radius = PotionContainment.radius(effect.getAmplifier());
        double age = player.ticksExisted + partial, scroll = age * .01;
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(FRAMES[(player.ticksExisted / 2) % 8]);
        double eyeX = player.prevPosX + (player.posX - player.prevPosX) * partial;
        double eyeY = player.prevPosY + (player.posY - player.prevPosY) * partial; // Local player posY is already
                                                                                   // eye-level in 1.7.
        double eyeZ = player.prevPosZ + (player.posZ - player.prevPosZ) * partial;
        int steps = (int) Math.min(24, Math.ceil(radius * 2));
        // The frames are blue; tint against their blue so the cage draws in Containment's colour
        float[] colour = SpellColours.colour(SpellIds.CONTAINMENT);
        float red = colour[0] / .37F, green = colour[1] / .59F, blue = colour[2] / .74F;
        float brightest = Math.max(red, Math.max(green, blue));
        red /= brightest;
        green /= brightest;
        blue /= brightest;
        var t = Tessellator.instance;
        t.startDrawingQuads();
        for (int axis = 0; axis < 3; axis++) for (int sign = -1; sign <= 1; sign += 2) {
            double face = (axis == 0 ? center.xCoord : axis == 1 ? center.yCoord : center.zCoord) + sign * radius;
            double eye = axis == 0 ? eyeX : axis == 1 ? eyeY : eyeZ;
            if (Math.abs(face - eye) > 4) continue;
            for (int i = 0; i < steps; i++) for (int j = 0; j < steps; j++) for (int c = 0; c < 4; c++) {
                double u = -radius + (i + (c == 1 || c == 2 ? 1 : 0)) * radius * 2 / steps;
                double v = -radius + (j + (c >= 2 ? 1 : 0)) * radius * 2 / steps;
                double x = axis == 0 ? face : center.xCoord + u;
                double y = axis == 1 ? face : center.yCoord + (axis == 0 ? u : v);
                double z = axis == 2 ? face : center.zCoord + v;
                double d = Math.sqrt((x - eyeX) * (x - eyeX) + (y - eyeY) * (y - eyeY) + (z - eyeZ) * (z - eyeZ));
                double proximity = Math.max(0, 1 - d / 4);
                float alpha = (float) (proximity * proximity * Math.min(1, effect.getDuration() / 40.0) * .8);
                t.setColorRGBA_F(red, green, blue, alpha);
                t.addVertexWithUV(
                    x - RenderManager.renderPosX,
                    y - RenderManager.renderPosY,
                    z - RenderManager.renderPosZ,
                    u + scroll,
                    v + scroll);
            }
        }
        t.draw();
    }

    private RenderContainmentField() {}
}
