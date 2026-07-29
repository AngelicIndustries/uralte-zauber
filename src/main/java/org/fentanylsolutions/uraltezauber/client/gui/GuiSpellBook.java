package org.fentanylsolutions.uraltezauber.client.gui;

import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spellbook.SpellBookData;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.player.SpellDiscovery;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellTranslations;
import org.fentanylsolutions.uraltezauber.common.world.SpellGlyphData;
import org.fentanylsolutions.uraltezauber.config.ClientConfig;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class GuiSpellBook extends GuiScreen {

    private static final int WIDTH = 288;
    private static final int HEIGHT = 180;
    private static final int TEXTURE_WIDTH = 512;
    private static final int TEXTURE_HEIGHT = 256;

    private final ResourceLocation spellId;
    private final SpellDefinition definition;

    public GuiSpellBook(ItemStack stack) {
        spellId = SpellBookData.getSpellId(stack);
        definition = spellId == null ? null
            : SpellDataManager.current()
                .get(spellId);
    }

    @Override
    public void initGui() {
        super.initGui();
        mc.getSoundHandler()
            .playSound(
                PositionedSoundRecord.func_147674_a(new ResourceLocation(UralteZauber.MODID, "misc.book_open"), 1.0F));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        int left = width / 2 - WIDTH / 2;
        int top = height / 2 - HEIGHT / 2;
        drawSpellIllustration(left, top);
        mc.getTextureManager()
            .bindTexture(bookTexture());
        GL11.glColor4f(1, 1, 1, 1);
        drawTexturedQuad(left, top, WIDTH, HEIGHT, 0, 0, WIDTH, HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        drawSpellInformation(left, top);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return ClientConfig.booksPauseGame;
    }

    private void drawSpellIllustration(int left, int top) {
        ResourceLocation texture = isDiscovered() && spellId != null
            ? new ResourceLocation(spellId.getResourceDomain(), "textures/spells/" + spellId.getResourcePath() + ".png")
            : new ResourceLocation(UralteZauber.MODID, "textures/spells/none.png");
        mc.getTextureManager()
            .bindTexture(texture);
        GL11.glColor4f(1, 1, 1, 1);
        drawTexturedQuad(left + 146, top + 20, 128, 128, 0, 0, 32, 32, 32, 32);
    }

    private void drawSpellInformation(int left, int top) {
        if (definition == null || spellId == null) {
            fontRendererObj.drawSplitString(
                StatCollector.translateToLocal("item.uraltezauber.spell_book.invalid"),
                left + 17,
                top + 15,
                118,
                0);
            return;
        }

        boolean discovered = isDiscovered();
        FontRenderer nameFont = discovered ? fontRendererObj : mc.standardGalacticFontRenderer;
        String name = discovered ? SpellTranslations.displayName(spellId) : SpellGlyphData.getClientName(spellId);
        String type = StatCollector.translateToLocal(
            "spell_type.uraltezauber." + definition.getType()
                .getSerializedName());
        nameFont.drawString(name, left + 17, top + 15, 0);
        fontRendererObj.drawString(type, left + 17, top + 26, 0x777777);

        String tierName = StatCollector.translateToLocal(
            "tier.uraltezauber." + definition.getTier()
                .getSerializedName());
        fontRendererObj.drawString(
            StatCollector.translateToLocalFormatted("gui.uraltezauber.spell_book.tier", tierName),
            left + 17,
            top + 45,
            0);

        String element = discovered
            ? SpellTranslations.elementFormatting(definition.getElement()) + StatCollector.translateToLocal(
                "element.uraltezauber." + definition.getElement()
                    .getSerializedName())
            : StatCollector.translateToLocal("gui.uraltezauber.spell_book.unknown");
        fontRendererObj.drawString(
            StatCollector.translateToLocalFormatted("gui.uraltezauber.spell_book.element", element),
            left + 17,
            top + 57,
            0);

        String mana = discovered ? Integer.toString(definition.getManaCost())
            : StatCollector.translateToLocal("gui.uraltezauber.spell_book.unknown");
        String manaKey = SpellCasting.behaviors()
            .get(definition.getBehaviorId()) instanceof ContinuousSpellBehavior
                ? "gui.uraltezauber.spell_book.mana_per_second"
                : "gui.uraltezauber.spell_book.mana";
        fontRendererObj.drawString(StatCollector.translateToLocalFormatted(manaKey, mana), left + 17, top + 69, 0);

        String description = discovered ? SpellTranslations.description(spellId)
            : SpellGlyphData.getClientDescription(spellId);
        FontRenderer descriptionFont = discovered ? fontRendererObj : mc.standardGalacticFontRenderer;
        descriptionFont.drawSplitString(description, left + 17, top + 83, 118, 0);
    }

    private boolean isDiscovered() {
        EntityPlayer player = mc.thePlayer;
        return spellId != null && SpellDiscovery.isVisibleTo(player, spellId);
    }

    private ResourceLocation bookTexture() {
        SpellTier tier = definition == null ? SpellTier.NOVICE : definition.getTier();
        return new ResourceLocation(UralteZauber.MODID, "textures/gui/spell_book_" + tier.getSerializedName() + ".png");
    }

    private static void drawTexturedQuad(float x, float y, float width, float height, float u, float v, float uWidth,
        float vHeight, float textureWidth, float textureHeight) {
        float minimumU = u / textureWidth;
        float maximumU = (u + uWidth) / textureWidth;
        float minimumV = v / textureHeight;
        float maximumV = (v + vHeight) / textureHeight;
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(x, y + height, 0, minimumU, maximumV);
        tessellator.addVertexWithUV(x + width, y + height, 0, maximumU, maximumV);
        tessellator.addVertexWithUV(x + width, y, 0, maximumU, minimumV);
        tessellator.addVertexWithUV(x, y, 0, minimumU, minimumV);
        tessellator.draw();
    }
}
