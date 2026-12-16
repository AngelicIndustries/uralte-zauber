package industries.angelic.uraltezauber.client.input;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.input.Keyboard;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.ChanneledCasting;
import industries.angelic.uraltezauber.common.magic.ChanneledSpells;
import industries.angelic.uraltezauber.common.magic.WandShapes;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.Possession;
import industries.angelic.uraltezauber.common.spell.behavior.ConjuringSpells;

/**
 * Casting a channelled spell from the wand. A right click casts it at the wand's notch, the weakest form until the dial
 * is turned. Holding Ctrl fades tuning mode in, and letting go fades it out: there scrolling turns the dial, a notch
 * more or less mana, kept on the wand at once, and a right click casts and leaves the mode until Ctrl is let go. Shift
 * and scrolling without Ctrl changes the wand's spell. A middle click with shift held turns the dial back to the
 * weakest form, in either mode. The spell's overlays show
 * whenever it is selected. A click at something in reach
 * that does something when right-clicked (a button, a door, a chest, a villager) is left to vanilla and casts nothing;
 * any other right click is the controls' alone.
 */
public final class ChannelControls {

    private static final ChannelControls INSTANCE = new ChannelControls();
    private static final ResourceLocation STEP_SOUND = new ResourceLocation(
        UralteZauber.MODID,
        "item.wand.switch_spell");
    /**
     * Where tuning meets the outflux, the step sound sounds below every step's pitch (1.2 and up), at most this often.
     */
    private static final float LIMIT_PITCH = 0.7F;
    private static final long LIMIT_SOUND_COOLDOWN_MS = 300;
    private static long limitSoundAt;
    /** Ticks tuning mode takes to fade in, and to fade out. */
    private static final float FADE_IN = 3, FADE_OUT = 5;

    private static boolean tuning;
    /** Set by a cast from tuning mode, until Ctrl is let go: the mode stays shut till it is pressed again. */
    private static boolean castLock;
    private static float fade, previousFade;
    private static ResourceLocation spell;
    private static ChannelProfile profile;
    private static CastingHand hand;
    private static int selectedSlot = -1, heldSlot = -1;
    private static int notch;
    /** Whether a use press was a cast, so that its release is the controls' too. */
    private static boolean castPress;
    /** Block classes known to do something, or nothing, when right-clicked. */
    private static final java.util.Map<Class<?>, Boolean> ACTIVATED_BLOCKS = new java.util.HashMap<>();

    public static void init() {
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    /** A crystal or a book on a lectern takes the wand's attention while it is in the crosshair. */
    public static boolean displayed() {
        return spell != null && !WandBlockUse.hidesCastMarks();
    }

    public static boolean charging() {
        return tuning;
    }

    /** How far tuning mode has faded in, from 0 to 1, eased. */
    public static float tuningAlpha(float partialTicks) {
        float value = previousFade + (fade - previousFade) * partialTicks;
        return value * value * (3 - 2 * value);
    }

    public static ResourceLocation spell() {
        return spell;
    }

    public static ChannelProfile profile() {
        return profile;
    }

    /** The notch shown: the one being tuned, or the one a right click would cast. */
    public static int notch() {
        return notch;
    }

    /** The wand the shown spell is selected on. */
    public static ItemStack wand() {
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        return hand == null || player == null ? null : PlayerHandCompat.getItem(player, hand);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        WandBlockUse.tick(Minecraft.getMinecraft());
        previousFade = fade;
        fade = tuning ? Math.min(1, fade + 1 / FADE_IN) : Math.max(0, fade - 1 / FADE_OUT);
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        if (player == null) {
            spell = null;
            tuning = false;
            return;
        }
        follow(player);
        boolean held = isControlDown();
        if (!held) castLock = false;
        if (spell == null) return;
        if (!canHandleInput(minecraft)) {
            tuning = false;
            castPress = false;
            return;
        }
        if (tuning && !held) tuning = false;
        else if (!tuning && held && !castLock && tunable()) tuning = true;
    }

    /** Whether the shown spell has anything to tune: a spell like Snowball has nothing, and no tuning mode. */
    private static boolean tunable() {
        return profile != null && profile.tunable();
    }

    /** Keeps track of the channelled spell selected on the wand in hand, and of the wand's tuning of it. */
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
        if (changed) tuning = false;
        spell = selected;
        profile = ChanneledSpells.get(selected);
        hand = wandHand;
        selectedSlot = slot;
        heldSlot = held;
        if (spell != null && !tuning) notch = WandShapes.of(stack, spell);
    }

    @SubscribeEvent
    public void onMouse(MouseEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (spell == null || !canHandleInput(minecraft)) return;
        int use = mouseButton(minecraft.gameSettings.keyBindUseItem);
        if (event.button == 2 && isShiftDown()) {
            // Resets the tuning in either mode; a plain middle click is vanilla's
            event.setCanceled(true);
            if (event.buttonstate) reset(minecraft);
            return;
        }
        if (tuning && event.dwheel != 0) {
            event.setCanceled(true);
            tune(minecraft, event.dwheel > 0 ? 1 : -1);
            return;
        }
        if (event.button != use) return;
        if (profile != null && profile.continuous()) {
            // A held spell is held as any is: vanilla's use of the wand carries it, at the notch the dial left on the
            // wand. Turning the dial and clicking ends the turning, as a cast from it would
            if (event.buttonstate && tuning) {
                tuning = false;
                castLock = true;
            }
            return;
        }
        if (event.buttonstate) {
            // A click meant for a button, a door or a villager is theirs, as is one with something in the main hand
            // while the wand is in the other; any other is a cast that vanilla and Backhand never see
            castPress = !interacts(minecraft) && !mainHandBusy(minecraft);
            if (!castPress) return;
            event.setCanceled(true);
            if (!tuning) cast(minecraft, ChanneledCasting.Action.TAP);
            else if (cast(minecraft, ChanneledCasting.Action.LAUNCH)) {
                tuning = false;
                castLock = true;
            }
        } else if (castPress) {
            castPress = false;
            event.setCanceled(true);
        }
    }

    private static void tune(Minecraft minecraft, int direction) {
        int turned = Math.max(0, Math.min(profile.topNotch(), notch + direction));
        // Outflux is a hard limit: the dial stops where the cast would need more each tick, and where nothing grows
        // any more. A wand's conductivity can be pushed past, and smokes to warn of what that would do
        if (turned == notch || turned > notch && !withinOutflux(minecraft, turned)) {
            if (direction > 0) {
                long now = System.currentTimeMillis();
                if (now - limitSoundAt >= LIMIT_SOUND_COOLDOWN_MS) {
                    limitSoundAt = now;
                    minecraft.getSoundHandler()
                        .playSound(PositionedSoundRecord.func_147674_a(STEP_SOUND, LIMIT_PITCH));
                }
            }
            return;
        }
        notch = turned;
        send(ChanneledCasting.Action.REMEMBER);
        // Higher the dearer the cast, up to the whole outflux: the mage hears how hard they push
        minecraft.getSoundHandler()
            .playSound(PositionedSoundRecord.func_147674_a(STEP_SOUND, 0.9F + 0.9F * (float) outfluxShare(minecraft)));
    }

    /** The share of the player's outflux for the spell's element that each tick of the cast takes. */
    private static double outfluxShare(Minecraft minecraft) {
        industries.angelic.uraltezauber.common.magic.MagicStats stats = industries.angelic.uraltezauber.common.magic.MagicStats
            .get(minecraft.thePlayer);
        industries.angelic.uraltezauber.api.spell.SpellDefinition definition = industries.angelic.uraltezauber.common.spell.SpellDataManager
            .current()
            .get(spell);
        if (stats == null || definition == null) return 0.5;
        double outflux = stats.outflux(definition.getElement());
        return outflux <= 0 ? 1 : Math.min(1, stats.flowOf(profile, notch, definition.getElement()) / outflux);
    }

    /** Whether each tick of a cast at this notch fits within the player's outflux for the spell's element. */
    private static boolean withinOutflux(Minecraft minecraft, int notch) {
        industries.angelic.uraltezauber.common.magic.MagicStats stats = industries.angelic.uraltezauber.common.magic.MagicStats
            .get(minecraft.thePlayer);
        industries.angelic.uraltezauber.api.spell.SpellDefinition definition = industries.angelic.uraltezauber.common.spell.SpellDataManager
            .current()
            .get(spell);
        return stats == null || definition == null || stats.canChannel(profile, notch, definition.getElement());
    }

    /** Back to the weakest form: the wand's dial for the spell turns back. */
    private static void reset(Minecraft minecraft) {
        send(ChanneledCasting.Action.RESET);
        notch = 0;
        minecraft.getSoundHandler()
            .playSound(PositionedSoundRecord.func_147674_a(STEP_SOUND, 0.5F));
    }

    /** Asks the server to cast, unless the wand is cooling down; returns whether it asked. */
    private static boolean cast(Minecraft minecraft, ChanneledCasting.Action action) {
        if (onCooldown(minecraft)) return false;
        send(action);
        return true;
    }

    private static boolean onCooldown(Minecraft minecraft) {
        ItemStack stack = hand == null ? null : PlayerHandCompat.getItem(minecraft.thePlayer, hand);
        return stack != null && stack.getItem() instanceof WandItem wand
            && !minecraft.thePlayer.capabilities.isCreativeMode
            && WandData.getCooldown(stack, wand.getSpellSlotCount(stack), selectedSlot) > 0;
    }

    private static void send(ChanneledCasting.Action action) {
        if (spell == null || hand == null) return;
        // Kept on this copy of the wand at once, so the overlays do not snap back before the server's copy arrives
        if (action == ChanneledCasting.Action.REMEMBER) WandShapes.remember(wand(), spell, notch);
        else if (action == ChanneledCasting.Action.RESET) WandShapes.clear(wand(), spell);
        UralteZauberNetwork.requestChannelCast(hand, spell, notch, action);
    }

    /** Whether the wand is in the off-hand and the main hand holds something a right click would use instead. */
    private static boolean mainHandBusy(Minecraft minecraft) {
        return hand != CastingHand.MAIN_HAND
            && PlayerHandCompat.getItem(minecraft.thePlayer, CastingHand.MAIN_HAND) != null;
    }

    /** Whether a right click now would do something to what is in reach, rather than cast. */
    private static boolean interacts(Minecraft minecraft) {
        net.minecraft.util.MovingObjectPosition target = minecraft.objectMouseOver;
        if (target == null || minecraft.theWorld == null) return false;
        switch (target.typeOfHit) {
            case BLOCK -> {
                // Sneaking at a block is the wand's own business: dispelling a construct, marking a place. A conjuring
                // spell's sneaking cast dismisses what it conjured, wherever the caster looks, and one of a spell
                // kept standing lets it go.
                if (minecraft.thePlayer.isSneaking()) return !ConjuringSpells.dismissedBySneaking(spell)
                    && industries.angelic.uraltezauber.client.render.DispelPreview.armed() == null;
                // A magic light takes a wand's click only from one wearing the Charm of Light, who it lets put it out
                if (minecraft.theWorld.getBlock(
                    target.blockX,
                    target.blockY,
                    target.blockZ) instanceof industries.angelic.uraltezauber.common.block.BlockMagicLight)
                    return industries.angelic.uraltezauber.api.artefact.ArtefactAccess.isActive(
                        minecraft.thePlayer,
                        industries.angelic.uraltezauber.common.item.ModItems.CHARM_LIGHT);
                return activates(minecraft.theWorld, target.blockX, target.blockY, target.blockZ);
            }
            case ENTITY -> {
                net.minecraft.entity.Entity entity = target.entityHit;
                // A wall of ice stands in the way of a look, not of a cast
                if (entity instanceof industries.angelic.uraltezauber.common.entity.EntityIceBarrier) return false;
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

    /**
     * Whether a right click on this block is meant for it: a door, a button, a bed and their like, or a block with a
     * tile entity and a right-click action of its own, such as a chest or a machine. Plain blocks some mod lets a tool
     * act on, such as Et Futurum's dirt for hoes, are the wand's.
     */
    private static boolean activates(net.minecraft.world.World world, int x, int y, int z) {
        net.minecraft.block.Block block = world.getBlock(x, y, z);
        if (industries.angelic.uraltezauber.common.block.BlockCrystalSource.isSource(block)
            || block instanceof net.minecraft.block.BlockDoor
            || block instanceof net.minecraft.block.BlockTrapDoor
            || block instanceof net.minecraft.block.BlockFenceGate
            || block instanceof net.minecraft.block.BlockButton
            || block instanceof net.minecraft.block.BlockLever
            || block instanceof net.minecraft.block.BlockBed
            || block instanceof net.minecraft.block.BlockCake
            || block instanceof net.minecraft.block.BlockRedstoneDiode
            || block instanceof net.minecraft.block.BlockWorkbench
            || block instanceof net.minecraft.block.BlockAnvil
            || block instanceof net.minecraft.block.BlockCauldron
            || block instanceof net.minecraft.block.BlockDragonEgg) return true;
        return block.hasTileEntity(world.getBlockMetadata(x, y, z)) && overridesActivation(block.getClass());
    }

    /** Whether a block class overrides onBlockActivated somewhere. */
    private static boolean overridesActivation(Class<?> block) {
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

    /** Read directly rather than bound: Minecraft lets one binding have a key, and left Ctrl is often sprint's. */
    private static boolean isControlDown() {
        return Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);
    }

    private static boolean isShiftDown() {
        return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
    }

    private ChannelControls() {}
}
