package industries.angelic.uraltezauber.client.input;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.input.Keyboard;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.client.gui.WandHud;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.config.ClientConfig;

public final class WandControls {

    private static final String CATEGORY = "key.categories.uraltezauber";
    private static final ResourceLocation SWITCH_SPELL_SOUND = new ResourceLocation(
        UralteZauber.MODID,
        "item.wand.switch_spell");
    private static final KeyBinding NEXT_SPELL = new KeyBinding(
        "key.uraltezauber.next_spell",
        Keyboard.KEY_N,
        CATEGORY);
    private static final KeyBinding PREVIOUS_SPELL = new KeyBinding(
        "key.uraltezauber.previous_spell",
        Keyboard.KEY_B,
        CATEGORY);
    private static final WandControls INSTANCE = new WandControls();

    private static boolean initialized;

    public static void init() {
        if (initialized) {
            throw new IllegalStateException("Uralte Zauber wand controls are already initialized");
        }
        initialized = true;
        ClientRegistry.registerKeyBinding(NEXT_SPELL);
        ClientRegistry.registerKeyBinding(PREVIOUS_SPELL);
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (!canHandleInput(minecraft)) {
            return;
        }
        if (NEXT_SPELL.isPressed()) {
            cycleSelectedWand(minecraft, 1);
        } else if (PREVIOUS_SPELL.isPressed()) {
            cycleSelectedWand(minecraft, -1);
        }
    }

    @SubscribeEvent
    public void onMouseInput(MouseEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        // Shift and scrolling while tuning a channelled spell tunes it instead
        if (!ClientConfig.enableShiftScrollSpellSelection || event.dwheel == 0
            || !isShiftDown()
            || ChannelControls.charging()
            || !canHandleInput(minecraft)) {
            return;
        }
        int direction = event.dwheel > 0 ? -1 : 1;
        if (cycleSelectedWand(minecraft, direction)) {
            event.setCanceled(true);
        }
    }

    private static boolean cycleSelectedWand(Minecraft minecraft, int direction) {
        CastingHand hand = PlayerHandCompat.getPreferredWandHand(minecraft.thePlayer);
        ItemStack stack = hand == null ? null : PlayerHandCompat.getItem(minecraft.thePlayer, hand);
        if (stack == null || !(stack.getItem() instanceof WandItem wand) || wand.getSpellSlotCount(stack) < 2) {
            return false;
        }
        UralteZauberNetwork.requestHeldWandCycle(hand, direction);
        WandHud.expectSpellSwitch(direction);
        playSwitchSound(minecraft);
        return true;
    }

    private static boolean canHandleInput(Minecraft minecraft) {
        return minecraft.inGameHasFocus && minecraft.thePlayer != null
            && minecraft.currentScreen == null
            && !industries.angelic.uraltezauber.common.spell.Possession.active(minecraft.thePlayer);
    }

    private static boolean isShiftDown() {
        return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
    }

    private static void playSwitchSound(Minecraft minecraft) {
        minecraft.getSoundHandler()
            .playSound(PositionedSoundRecord.func_147673_a(SWITCH_SPELL_SOUND));
    }

    private WandControls() {}
}
