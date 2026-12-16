package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.Possession;

@SideOnly(Side.CLIENT)
public final class PossessionEffects {

    private static final PossessionEffects INSTANCE = new PossessionEffects();
    private boolean wasActive, armed, inventoryRequested, attackQueued;
    private net.minecraft.entity.EntityLiving swingBody;
    private int lastSwingTick = Integer.MIN_VALUE;
    private int casterSlot;
    private static net.minecraft.client.entity.EntityOtherPlayerMP camera;

    public static net.minecraft.entity.player.EntityPlayer cameraPlayer(
        net.minecraft.entity.player.EntityPlayer fallback) {
        return camera != null && Possession.active(fallback) ? camera : fallback;
    }

    public static void look(float yaw, float pitch) {
        if (camera != null) camera.setAngles(yaw, pitch);
    }

    @SubscribeEvent
    public void renderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) updateCamera();
    }

    private static void updateCamera() {
        var mc = Minecraft.getMinecraft();
        var body = mc.thePlayer == null ? null : Possession.body(mc.thePlayer);
        if (body == null) {
            if (mc.renderViewEntity == camera) mc.renderViewEntity = mc.thePlayer;
            camera = null;
            return;
        }
        if (camera == null || camera.worldObj != mc.theWorld) {
            camera = new net.minecraft.client.entity.EntityOtherPlayerMP(mc.theWorld, mc.thePlayer.getGameProfile());
            camera.rotationYaw = camera.prevRotationYaw = body.rotationYaw;
            camera.rotationPitch = camera.prevRotationPitch = body.rotationPitch;
            camera.yOffset = 1.62F;
        }
        PossessionPrediction.positionCamera(camera, body);
        camera.prevRotationYaw = camera.rotationYaw;
        camera.prevRotationPitch = camera.rotationPitch;
        mc.renderViewEntity = camera;
    }

    @SubscribeEvent
    public void inventory(net.minecraftforge.client.event.GuiOpenEvent event) {
        var mc = Minecraft.getMinecraft();
        if (Possession.active(mc.thePlayer) && (event.gui instanceof net.minecraft.client.gui.inventory.GuiInventory
            || event.gui instanceof net.minecraft.client.gui.inventory.GuiContainerCreative)) {
            event.setCanceled(true);
            inventoryRequested = true;
        }
    }

    public static void init() {
        industries.angelic.uraltezauber.client.gui.PossessionHealthHud.init();
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    private static boolean down(KeyBinding key) {
        int code = key.getKeyCode();
        return code < 0 ? code + 100 >= 0 && code + 100 < Mouse.getButtonCount() && Mouse.isButtonDown(code + 100)
            : code > 0 && code < Keyboard.KEYBOARD_SIZE && Keyboard.isKeyDown(code);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void mouse(MouseEvent event) {
        var mc = Minecraft.getMinecraft();
        if (mc.currentScreen == null && Possession.active(mc.thePlayer) && (event.button >= 0 || event.dwheel != 0)) {
            if (mc.inGameHasFocus && armed
                && event.buttonstate
                && event.button == mc.gameSettings.keyBindAttack.getKeyCode() + 100) {
                attackQueued = true;
                predictSwing();
            }
            event.setCanceled(true);
        }
    }

    private void predictSwing() {
        var mc = Minecraft.getMinecraft();
        var body = Possession.body(mc.thePlayer);
        if (body != swingBody) {
            swingBody = body;
            lastSwingTick = Integer.MIN_VALUE;
        }
        if (body == null || !body.isEntityAlive()
            || body instanceof net.minecraft.entity.monster.EntityCreeper
            || industries.angelic.uraltezauber.common.effect.PotionParalysis.active(body)
            || industries.angelic.uraltezauber.common.effect.PotionParalysis.active(mc.thePlayer)
            || industries.angelic.uraltezauber.common.statue.FrozenEntityState.isFrozen(body)
            || industries.angelic.uraltezauber.common.statue.FrozenEntityState.isFrozen(mc.thePlayer)) return;
        if (lastSwingTick == Integer.MIN_VALUE || body.ticksExisted - lastSwingTick >= 10) {
            lastSwingTick = body.ticksExisted;
            body.swingItem(); // Visual prediction only; target selection and damage stay server-authoritative.
            body.swingProgressInt = 0;
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        var mc = Minecraft.getMinecraft();
        if (event.phase == TickEvent.Phase.END) {
            if (wasActive && Possession.active(mc.thePlayer)) mc.thePlayer.inventory.currentItem = casterSlot;
            return;
        }
        updateCamera();
        boolean active = Possession.active(mc.thePlayer);
        if (!active) {
            wasActive = armed = false;
            inventoryRequested = false;
            attackQueued = false;
            swingBody = null;
            lastSwingTick = Integer.MIN_VALUE;
            PossessionPrediction.reset();
            industries.angelic.uraltezauber.client.render.PossessionHands.update(null, false, true);
            return;
        }
        if (!wasActive) {
            armed = false;
            casterSlot = mc.thePlayer.inventory.currentItem;
            mc.thePlayer.clearItemInUse();
        }
        wasActive = true;
        var keys = mc.gameSettings;
        boolean primary = down(keys.keyBindAttack) || attackQueued, secondary = down(keys.keyBindUseItem);
        if (!primary && !secondary) armed = true;
        boolean focused = mc.inGameHasFocus && mc.currentScreen == null;
        int flags = focused
            ? (down(keys.keyBindJump) ? 1 : 0) | (armed && primary ? 2 : 0)
                | (armed && secondary ? 4 : 0)
                | (down(keys.keyBindSneak) ? 8 : 0)
            : 32; // Cancel a drawn ability on focus loss/GUI rather than treating it as an intentional release.
        attackQueued = false;
        if ((flags & 2) != 0) predictSwing();
        float forward = focused ? (down(keys.keyBindForward) ? 1 : 0) - (down(keys.keyBindBack) ? 1 : 0) : 0;
        float strafe = focused ? (down(keys.keyBindLeft) ? 1 : 0) - (down(keys.keyBindRight) ? 1 : 0) : 0;
        var view = cameraPlayer(mc.thePlayer);
        if (inventoryRequested) flags |= 16;
        industries.angelic.uraltezauber.client.render.PossessionHands
            .update(Possession.body(mc.thePlayer), (flags & 4) != 0, !focused || inventoryRequested);
        inventoryRequested = false;
        int sequence = PossessionPrediction
            .input(forward, strafe, view.rotationYaw, view.rotationPitch, (flags & 1) != 0);
        UralteZauberNetwork.sendPossessionInput(forward, strafe, view.rotationYaw, view.rotationPitch, flags, sequence);
        mc.thePlayer.movementInput.moveForward = mc.thePlayer.movementInput.moveStrafe = 0;
        mc.thePlayer.movementInput.jump = mc.thePlayer.movementInput.sneak = false;
        // Covers mouse or keyboard bindings and auto-repeat. Our packet, never the held item, handles these inputs.
        KeyBinding.setKeyBindState(keys.keyBindAttack.getKeyCode(), false);
        KeyBinding.setKeyBindState(keys.keyBindUseItem.getKeyCode(), false);
        while (keys.keyBindAttack.isPressed()) {}
        while (keys.keyBindUseItem.isPressed()) {}
        var body = Possession.body(mc.thePlayer);
        if (body != null && mc.theWorld.getTotalWorldTime() % 4 == 0) {
            var particle = new EntityDarkMagicFX(
                mc.theWorld,
                body.posX + (mc.theWorld.rand.nextDouble() - .5) * body.width,
                body.boundingBox.minY + mc.theWorld.rand.nextDouble() * body.height,
                body.posZ + (mc.theWorld.rand.nextDouble() - .5) * body.width,
                .55F,
                .1F,
                .75F).scale(.5F);
            mc.effectRenderer.addEffect(particle);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void body(RenderLivingEvent.Pre event) {
        var mc = Minecraft.getMinecraft();
        if (mc.gameSettings.thirdPersonView == 0 && event.entity == Possession.body(mc.thePlayer))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public void hideCasterHud(RenderGameOverlayEvent.Pre event) {
        if (!Possession.active(Minecraft.getMinecraft().thePlayer)) return;
        switch (event.type) {
            case HOTBAR, HEALTH, ARMOR, FOOD, AIR, EXPERIENCE, HEALTHMOUNT, JUMPBAR -> event.setCanceled(true);
            default -> {}
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void hand(RenderHandEvent event) {
        if (Possession.active(Minecraft.getMinecraft().thePlayer)
            && !industries.angelic.uraltezauber.client.render.PossessionHands.supported()) event.setCanceled(true);
    }

    @SubscribeEvent
    public void overlay(RenderGameOverlayEvent.Post event) {
        var mc = Minecraft.getMinecraft();
        if (event.type != RenderGameOverlayEvent.ElementType.ALL || !Possession.active(mc.thePlayer)) return;
        var body = Possession.body(mc.thePlayer);
        if (body == null) return;
        int w = event.resolution.getScaledWidth(), h = event.resolution.getScaledHeight();
        // The body's hearts stand in for the player's, where Dashboard's editor put those
        if (industries.angelic.uraltezauber.client.gui.HudSlots.beginHealthRow(event.resolution)) {
            industries.angelic.uraltezauber.client.gui.PossessionHealthHud.INSTANCE.render(body, w, h);
            industries.angelic.uraltezauber.client.gui.HudSlots.endHealthRow();
        }
        for (int i = 0; i < 16; i++) {
            int color = (16 - i) << 24 | 0x501070;
            int inset = i * 2;
            Gui.drawRect(inset, inset, w - inset, inset + 2, color);
            Gui.drawRect(inset, h - inset - 2, w - inset, h - inset, color);
            Gui.drawRect(inset, inset + 2, inset + 2, h - inset - 2, color);
            Gui.drawRect(w - inset - 2, inset + 2, w - inset, h - inset - 2, color);
        }
    }

    private PossessionEffects() {}
}
