package industries.angelic.uraltezauber.client.gui;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import industries.angelic.uraltezauber.common.gui.LecternContainer;

public final class GuiLectern extends GuiContainer {

    private static final ResourceLocation PAPER = new ResourceLocation("textures/gui/book.png");
    private final LecternContainer reading;
    private GuiButton previous, next;

    public GuiLectern(LecternContainer reading) {
        super(reading);
        this.reading = reading;
        xSize = 192;
        ySize = 216;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void initGui() {
        super.initGui();
        buttonList.add(previous = new GuiButton(LecternContainer.PREVIOUS, guiLeft + 36, guiTop + 155, 22, 18, "<"));
        buttonList.add(next = new GuiButton(LecternContainer.NEXT, guiLeft + 132, guiTop + 155, 22, 18, ">"));
        buttonList.add(new GuiButton(0, guiLeft, guiTop + 194, 94, 20, I18n.format("gui.done")));
        if (mc.thePlayer.capabilities.allowEdit) {
            buttonList.add(
                new GuiButton(
                    LecternContainer.TAKE,
                    guiLeft + 98,
                    guiTop + 194,
                    94,
                    20,
                    I18n.format("gui.uraltezauber.lectern.take")));
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) mc.thePlayer.closeScreen();
        else mc.playerController.sendEnchantPacket(reading.windowId, button.id);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1, 1, 1, 1);
        mc.getTextureManager()
            .bindTexture(PAPER);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, 192, 192);
        int page = reading.lectern.page();
        previous.visible = page > 0;
        next.visible = page + 1 < reading.lectern.pages();
        if (reading.book.hasTagCompound()) {
            String text = reading.book.getTagCompound()
                .getTagList("pages", 8)
                .getStringTagAt(page);
            fontRendererObj.drawSplitString(text, guiLeft + 36, guiTop + 31, 116, 0);
        }
    }
}
