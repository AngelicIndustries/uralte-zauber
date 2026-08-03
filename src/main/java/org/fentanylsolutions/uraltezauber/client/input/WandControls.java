package org.fentanylsolutions.uraltezauber.client.input;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.client.gui.WandHud;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.lwjgl.input.Keyboard;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;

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
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (!minecraft.inGameHasFocus || minecraft.thePlayer == null || minecraft.currentScreen != null) {
            return;
        }
        CastingHand hand = PlayerHandCompat.getPreferredWandHand(minecraft.thePlayer);
        ItemStack stack = hand == null ? null : PlayerHandCompat.getItem(minecraft.thePlayer, hand);
        if (stack == null || !(stack.getItem() instanceof WandItem wand)) {
            return;
        }
        if (wand.getSpellSlotCount(stack) < 2) {
            return;
        }
        if (NEXT_SPELL.isPressed()) {
            UralteZauberNetwork.requestHeldWandCycle(hand, 1);
            WandHud.expectSpellSwitch(1);
            playSwitchSound(minecraft);
        } else if (PREVIOUS_SPELL.isPressed()) {
            UralteZauberNetwork.requestHeldWandCycle(hand, -1);
            WandHud.expectSpellSwitch(-1);
            playSwitchSound(minecraft);
        }
    }

    private static void playSwitchSound(Minecraft minecraft) {
        minecraft.getSoundHandler()
            .playSound(PositionedSoundRecord.func_147673_a(SWITCH_SPELL_SOUND));
    }

    private WandControls() {}
}
