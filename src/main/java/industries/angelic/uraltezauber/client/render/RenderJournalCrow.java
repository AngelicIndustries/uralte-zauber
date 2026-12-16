/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntitySmokeFX;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import industries.angelic.uraltezauber.common.entity.EntityJournalCrow;

public final class RenderJournalCrow extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation("uraltezauber:textures/entity/crow.png");

    public RenderJournalCrow() {
        super(new ModelJournalCrow(), .2F);
    }

    /** The departing crow flies beyond vanilla's 16-block world particle cutoff. */
    public static void puff(EntityJournalCrow bird) {
        Minecraft mc = Minecraft.getMinecraft();
        int setting = mc.gameSettings.particleSetting;
        if (setting >= 2) return;
        int count = setting == 0 ? 22 : 11;
        var random = bird.getRNG();
        for (int i = 0; i < count; i++) {
            double x = random.nextGaussian() * .17;
            double y = random.nextGaussian() * .12;
            double z = random.nextGaussian() * .17;
            EntitySmokeFX wisp = new EntitySmokeFX(
                bird.worldObj,
                bird.posX + x,
                bird.posY + bird.height * .5 + y,
                bird.posZ + z,
                x * .14,
                y * .12 + .01,
                z * .14,
                1.5F + random.nextFloat());
            // Pale edges against the trees, darker smoke against the sky.
            float shade = i % 3 == 0 ? .65F : .18F + random.nextFloat() * .22F;
            wisp.setRBGColorF(shade, shade, shade + .06F);
            mc.effectRenderer.addEffect(wisp);
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase entity, float partial) {
        EntityJournalCrow bird = (EntityJournalCrow) entity;
        ItemStack stack = bird.getHeldItem();
        if (stack == null || bird.isInvisible()) return;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            ModelJournalCrow model = (ModelJournalCrow) mainModel;
            model.root.postRender(1 / 16F);
            model.body.postRender(1 / 16F);
            model.head.postRender(1 / 16F);
            GL11.glTranslatef(0, -.075F, -.16F);
            GL11.glRotatef(-2.5F, 0, 1, 0);
            GL11.glRotatef(-90, 1, 0, 0);
            GL11.glScalef(.61F, .61F, .61F);
            GL11.glTranslatef(0, .125F, 0);
            GL11.glScalef(.5F, .5F, .5F);
            boolean custom = net.minecraftforge.client.MinecraftForgeClient
                .getItemRenderer(stack, net.minecraftforge.client.IItemRenderer.ItemRenderType.EQUIPPED) != null;
            boolean block = stack.getItem() instanceof net.minecraft.item.ItemBlock
                && net.minecraft.client.renderer.RenderBlocks.renderItemIn3d(
                    net.minecraft.block.Block.getBlockFromItem(stack.getItem())
                        .getRenderType());
            if (!custom && !block) {
                // Undo the legacy equipped transform for flat items.
                GL11.glTranslatef(.4375F, -.4375F, .03125F);
                GL11.glRotatef(25, 0, 0, 1);
                GL11.glRotatef(-50, 0, 1, 0);
                GL11.glScalef(2 / 3F, 2 / 3F, 2 / 3F);
                GL11.glTranslatef(0, .3F, 0);
            } else if (block && !custom) GL11.glScalef(.5F, .5F, .5F);
            int passes = stack.getItem()
                .requiresMultipleRenderPasses()
                    ? stack.getItem()
                        .getRenderPasses(stack.getItemDamage())
                    : 1;
            for (int pass = 0; pass < passes; pass++) {
                int color = stack.getItem()
                    .getColorFromItemStack(stack, pass);
                GL11.glColor4f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
                renderManager.itemRenderer.renderItem(bird, stack, pass);
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
