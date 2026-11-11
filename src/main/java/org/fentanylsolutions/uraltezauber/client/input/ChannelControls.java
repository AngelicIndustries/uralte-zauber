package org.fentanylsolutions.uraltezauber.client.input;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.magic.ChannelProfile;
import org.fentanylsolutions.uraltezauber.common.magic.ChanneledCasting;
import org.fentanylsolutions.uraltezauber.common.magic.ChanneledSpells;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStats;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.Possession;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Casting a channelled spell from the wand. A right click casts the tuning last used. A middle click toggles tuning
 * mode, where scrolling tunes the first stat, the attack button held with scrolling the second, the use button held
 * with scrolling the third, and a click of the use button casts; leaving it keeps the tuning. A middle click with
 * shift held resets the tuning to the spell's defaults, in either mode. The spell's overlays show whenever it is
 * selected. A
 * click at something in reach that does something when right-clicked (a button, a door, a chest, a villager) is left
 * to vanilla and casts nothing; any other click is the controls' alone.
 */
public final class ChannelControls {

    private static final ChannelControls INSTANCE = new ChannelControls();
    private static final ResourceLocation STEP_SOUND = new ResourceLocation(
        UralteZauber.MODID,
        "item.wand.switch_spell");

    private static boolean tuning;
    private static ResourceLocation spell;
    private static ChannelProfile profile;
    private static CastingHand hand;
    private static int selectedSlot = -1, heldSlot = -1;
    private static int[] shape = new int[0];
    /** The use and attack buttons as tuning mode sees them; vanilla does not see them there at all. */
    private static boolean useDown, attackDown, scrolledWhileUse;
    /** Whether a use press outside tuning mode was a cast, so that its release is the controls' too. */
    private static boolean castPress;
    /** Block classes known to do something, or nothing, when right-clicked. */
    private static final java.util.Map<Class<?>, Boolean> ACTIVATED_BLOCKS = new java.util.HashMap<>();

    public static void init() {
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    /** Whether a channelled spell's overlays are shown now: whenever one is selected. */
    public static boolean displayed() {
        return spell != null;
    }

    public static boolean charging() {
        return tuning;
    }

    public static ResourceLocation spell() {
        return spell;
    }

    public static ChannelProfile profile() {
        return profile;
    }

    /** The shape shown: the one being tuned, or the one a right click would cast. */
    public static int[] shape() {
        return shape;
    }

    /** Which stat scrolling tunes now: the third with the use button held, the second with attack held. */
    public static int tunedStat() {
        return useDown ? 2 : attackDown ? 1 : 0;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        if (player == null) {
            spell = null;
            tuning = false;
            return;
        }
        follow(player);
        if (spell == null) return;
        if (!canHandleInput(minecraft)) {
            if (tuning) leave(minecraft);
            castPress = false;
            return;
        }
        if (tuning) {
            // A button let go somewhere the controls never heard of must not stay held
            if (!isDown(minecraft.gameSettings.keyBindUseItem)) useDown = false;
            if (!isDown(minecraft.gameSettings.keyBindAttack)) attackDown = false;
        }
    }

    /** Keeps track of the channelled spell selected on the wand in hand. */
    private static void follow(EntityPlayer player) {
        CastingHand wandHand = PlayerHandCompat.getPreferredWandHand(player);
        ItemStack stack = wandHand == null ? null : PlayerHandCompat.getItem(player, wandHand);
        ResourceLocation selected = null;
        int slot = -1;
        if (stack != null && stack.getItem() instanceof WandItem wand && wand.getSpellSlotCount(stack) > 0) {
            slot = WandData.getSelectedSlot(stack, wand.getSpellSlotCount(stack));
            ResourceLocation id = WandData.getSelectedSpell(stack, wand.getSpellSlotCount(stack));
            if (ChanneledSpells.isChanneled(id)) selected = id;
        }
        int held = player.inventory.currentItem;
        boolean changed = selected == null ? spell != null
            : !selected.equals(spell) || slot != selectedSlot || held != heldSlot || wandHand != hand;
        if (changed && tuning) leave(Minecraft.getMinecraft());
        spell = selected;
        profile = ChanneledSpells.get(selected);
        hand = wandHand;
        selectedSlot = slot;
        heldSlot = held;
        if (spell != null && !tuning) {
            MagicStats stats = MagicStats.get(player);
            shape = stats == null ? profile.defaults() : stats.shapeOf(spell);
        }
    }

    @SubscribeEvent
    public void onMouse(MouseEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (spell == null || !canHandleInput(minecraft)) return;
        int use = mouseButton(minecraft.gameSettings.keyBindUseItem),
            attack = mouseButton(minecraft.gameSettings.keyBindAttack);
        if (event.button == 2) {
            event.setCanceled(true);
            if (!event.buttonstate) return;
            // With shift, the tuning resets and the mode stays as it is
            if (isShiftDown()) reset(minecraft);
            else if (tuning) leave(minecraft);
            else enter(minecraft);
            return;
        }
        if (tuning) tune(minecraft, event, use, attack);
        else if (event.button == use) {
            if (event.buttonstate) {
                // A click meant for a button, a door or a villager is theirs; any other is a cast, and vanilla and
                // Backhand never see it
                castPress = !interacts(minecraft);
                if (castPress) {
                    event.setCanceled(true);
                    cast(minecraft, ChanneledCasting.Action.TAP);
                }
            } else if (castPress) {
                castPress = false;
                event.setCanceled(true);
            }
        }
    }

    private static void tune(Minecraft minecraft, MouseEvent event, int use, int attack) {
        if (event.button == use) {
            event.setCanceled(true);
            if (event.buttonstate) {
                useDown = true;
                scrolledWhileUse = false;
            } else {
                useDown = false;
                if (!scrolledWhileUse) cast(minecraft, ChanneledCasting.Action.LAUNCH);
            }
        } else if (event.button == attack) {
            event.setCanceled(true);
            attackDown = event.buttonstate;
        } else if (event.dwheel != 0 && !isShiftDown()) {
            event.setCanceled(true);
            int stat = tunedStat();
            if (useDown) scrolledWhileUse = true;
            if (stat >= profile.statCount()) return;
            int[] tuned = shape.clone();
            tuned[stat] += event.dwheel > 0 ? 1 : -1;
            tuned = profile.clamp(tuned);
            if (tuned[stat] == shape[stat]) return;
            shape = tuned;
            minecraft.getSoundHandler()
                .playSound(PositionedSoundRecord.func_147674_a(STEP_SOUND, 1.2F + 0.08F * shape[stat]));
        }
    }

    private static void enter(Minecraft minecraft) {
        tuning = true;
        useDown = scrolledWhileUse = false;
        attackDown = isDown(minecraft.gameSettings.keyBindAttack);
        // Vanilla must not go on attacking with a button that was already held
        KeyBinding.setKeyBindState(minecraft.gameSettings.keyBindAttack.getKeyCode(), false);
        minecraft.getSoundHandler()
            .playSound(PositionedSoundRecord.func_147674_a(STEP_SOUND, 0.8F));
    }

    /** Leaves tuning mode, keeping the tuning for the next cast. */
    private static void leave(Minecraft minecraft) {
        tuning = false;
        useDown = attackDown = false;
        send(ChanneledCasting.Action.REMEMBER);
        minecraft.getSoundHandler()
            .playSound(PositionedSoundRecord.func_147674_a(STEP_SOUND, 0.6F));
    }

    /** Back to the spell's defaults. */
    private static void reset(Minecraft minecraft) {
        shape = profile.defaults();
        send(ChanneledCasting.Action.REMEMBER);
        minecraft.getSoundHandler()
            .playSound(PositionedSoundRecord.func_147674_a(STEP_SOUND, 0.5F));
    }

    private static void cast(Minecraft minecraft, ChanneledCasting.Action action) {
        if (!onCooldown(minecraft)) send(action);
    }

    private static boolean onCooldown(Minecraft minecraft) {
        ItemStack stack = hand == null ? null : PlayerHandCompat.getItem(minecraft.thePlayer, hand);
        return stack != null && stack.getItem() instanceof WandItem wand
            && !minecraft.thePlayer.capabilities.isCreativeMode
            && WandData.getCooldown(stack, wand.getSpellSlotCount(stack), selectedSlot) > 0;
    }

    private static void send(ChanneledCasting.Action action) {
        if (spell == null || hand == null) return;
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        MagicStats stats = player == null ? null : MagicStats.get(player);
        // Remembered here at once, so the overlays do not snap back before the server's copy arrives
        if (stats != null) stats.rememberShape(spell, shape);
        UralteZauberNetwork.requestChannelCast(hand, spell, shape, action);
    }

    /** Whether a right click now would do something to what is in reach, rather than cast. */
    private static boolean interacts(Minecraft minecraft) {
        net.minecraft.util.MovingObjectPosition target = minecraft.objectMouseOver;
        if (target == null || minecraft.theWorld == null) return false;
        switch (target.typeOfHit) {
            case BLOCK -> {
                // Sneaking at a block is the wand's own business: dispelling a construct, marking a place
                if (minecraft.thePlayer.isSneaking()) return true;
                return activates(
                    minecraft.theWorld.getBlock(target.blockX, target.blockY, target.blockZ)
                        .getClass());
            }
            case ENTITY -> {
                net.minecraft.entity.Entity entity = target.entityHit;
                if (entity instanceof net.minecraft.entity.INpc
                    || entity instanceof net.minecraft.entity.passive.EntityHorse) return true;
                if (entity instanceof net.minecraft.entity.passive.EntityTameable pet && pet.isTamed()) return true;
                return !(entity instanceof net.minecraft.entity.EntityLivingBase);
            }
            default -> {
                return false;
            }
        }
    }

    /** Whether a block class has a right-click action of its own: it overrides onBlockActivated somewhere. */
    private static boolean activates(Class<?> block) {
        return ACTIVATED_BLOCKS.computeIfAbsent(block, type -> {
            for (Class<?> c = type; c != null && c != net.minecraft.block.Block.class; c = c.getSuperclass())
                for (java.lang.reflect.Method method : c.getDeclaredMethods())
                    if (method.getParameterTypes().length == 9 && (method.getName()
                        .equals("onBlockActivated")
                        || method.getName()
                            .equals("func_149727_a")))
                        return true;
            return false;
        });
    }

    private static boolean canHandleInput(Minecraft minecraft) {
        return minecraft.inGameHasFocus && minecraft.currentScreen == null
            && minecraft.thePlayer != null
            && !Possession.active(minecraft.thePlayer);
    }

    private static int mouseButton(KeyBinding binding) {
        int code = binding.getKeyCode();
        return code < 0 ? code + 100 : -2;
    }

    private static boolean isDown(KeyBinding binding) {
        int code = binding.getKeyCode();
        return code < 0 ? Mouse.isButtonDown(code + 100) : code > 0 && Keyboard.isKeyDown(code);
    }

    private static boolean isShiftDown() {
        return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
    }

    private ChannelControls() {}
}
