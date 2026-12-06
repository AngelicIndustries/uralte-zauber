package industries.angelic.uraltezauber.client.render;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.client.gui.SustainedIndicator;
import industries.angelic.uraltezauber.client.input.ChannelControls;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.magic.SustainedCasts;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.tile.TileEntityMagicLight;

/**
 * What a sneaking click with a wand would let go. One of the player's sustained spells that they look at, a ring of
 * fire, a light, a minion, goes whatever spell is selected; with nothing looked at, the selected spell's, if it placed
 * nothing in the world: a conjured sword, armour, a buff, minions. What would go pulses grey.
 */
@SideOnly(Side.CLIENT)
public final class DispelPreview {

    private static final DispelPreview INSTANCE = new DispelPreview();
    /** How far off a spell the player can look at to let it go. */
    private static final double LOOK_RANGE = 32;
    /** How far past the first block in the way a looked-at spell may begin, as one lying on that very block does. */
    private static final double SURFACE_SLACK = 0.3;
    /** How grey a pulse turns, between its least and its most, and how long one takes. */
    private static final float PULSE_LEAST = 0.45F, PULSE_MOST = 0.8F, BLOCK_PULSE_LEAST = 0;
    private static final double PULSE_MILLIS = 1200;
    /**
     * How much more see-through a placed block turns at full grey; and how long it is still drawn here once shown
     * again.
     */
    private static final float BLOCK_FADE = 0.9F;
    private static final long AFTERGLOW_MILLIS = 400;
    /** Seconds the grey takes to come in or go. */
    private static final float FADE_SECONDS = 0.25F;

    /** The cast a click would let go now, and the one drawn grey, kept while its grey fades. */
    private static SustainedCasts.Entry armed, pulsing, marked;
    private static long pulseStart, lastFrame;
    /** How far the grey has come in, how grey this frame draws, and how grey a placed block draws in it. */
    private static float fade, frameAmount, blockAmount;
    private static boolean clickTaken, redrawing;
    private static RenderBlocks blocks;
    /**
     * The placed blocks left out of the terrain while they pulse, to be drawn here grey and see-through instead; and,
     * for a few frames once shown again, those the terrain is still rebuilding with.
     */
    private static final java.util.Set<Long> HIDDEN = new java.util.HashSet<>(), SHOWING = new java.util.HashSet<>();
    private static long showingUntil;

    /** One of the player's sustained spells that they look at: an entity, or the block at x, y, z. */
    private static final class Looked {

        private final SustainedCasts.Entry entry;
        private final boolean block;
        private final int entityId, x, y, z;

        private Looked(SustainedCasts.Entry entry, int entityId) {
            this.entry = entry;
            this.block = false;
            this.entityId = entityId;
            this.x = this.y = this.z = 0;
        }

        private Looked(SustainedCasts.Entry entry, int x, int y, int z) {
            this.entry = entry;
            this.block = true;
            this.entityId = 0;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    public static void init() {
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    /** The selected spell's sustained cast, while the player sneaks with a wand in hand; {@code null} otherwise. */
    public static SustainedCasts.Entry armed() {
        return armed;
    }

    /** Whether a sneaking click would let a spell go rather than cast one, so that the spell's own marks hide. */
    public static boolean dispelling() {
        return pulsing != null || armed != null;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        boolean ready = player != null && minecraft.theWorld != null && player.isSneaking() && holdsWand(player);
        armed = ready && ChannelControls.displayed() ? SustainedIndicator.entry(ChannelControls.spell()) : null;
        Looked looked = ready ? look(minecraft.theWorld, player) : null;
        SustainedCasts.Entry now = looked != null ? looked.entry : armed != null && !armed.placed() ? armed : null;
        // A fresh copy of the same cast, as each sync brings, goes on pulsing where it was
        if (now != null && (marked == null || !now.spell.equals(marked.spell))) {
            pulseStart = System.currentTimeMillis();
            fade = 0;
        }
        pulsing = now;
        if (now != null) marked = now;
        hide(minecraft.theWorld);
    }

    /** Leaves the marked cast's placed blocks out of the terrain, and puts back those no longer marked. */
    private static void hide(World world) {
        java.util.Set<Long> wanted = new java.util.HashSet<>();
        if (world != null && marked != null) {
            int[] at = marked.placedBlocks;
            for (int i = 0; i + 2 < at.length; i += 3) {
                int x = at[i], y = at[i + 1], z = at[i + 2];
                wanted.add(key(x, y, z));
                // Both halves of a door
                Block block = world.getBlock(x, y, z);
                if (block instanceof BlockDoor) for (int dy = -1; dy <= 1; dy += 2)
                    if (world.getBlock(x, y + dy, z) == block) wanted.add(key(x, y + dy, z));
            }
        }
        if (wanted.equals(HIDDEN)) return;
        if (world != null) {
            for (long each : HIDDEN) if (!wanted.contains(each)) {
                rebuild(world, each);
                SHOWING.add(each);
                showingUntil = System.currentTimeMillis() + AFTERGLOW_MILLIS;
            }
            for (long each : wanted) if (!HIDDEN.contains(each)) rebuild(world, each);
        }
        HIDDEN.clear();
        HIDDEN.addAll(wanted);
        SHOWING.removeAll(wanted);
    }

    private static void rebuild(World world, long key) {
        int x = (int) (key >> 38), y = (int) (key << 26 >> 52), z = (int) (key << 38 >> 38);
        world.markBlockRangeForRenderUpdate(x, y, z, x, y, z);
    }

    private static long key(int x, int y, int z) {
        return ((long) x & 0x3FFFFFF) << 38 | ((long) y & 0xFFF) << 26 | (long) z & 0x3FFFFFF;
    }

    /**
     * Whether a placed block's face is left out of the terrain, as one pulsing is, given the neighbour it faces as a
     * block's {@code shouldSideBeRendered} is: it is drawn here instead.
     */
    public static boolean hidesFace(int x, int y, int z, int side) {
        if (redrawing || HIDDEN.isEmpty() && SHOWING.isEmpty()) return false;
        net.minecraftforge.common.util.ForgeDirection facing = net.minecraftforge.common.util.ForgeDirection
            .getOrientation(side);
        return HIDDEN.contains(key(x - facing.offsetX, y - facing.offsetY, z - facing.offsetZ));
    }

    /** Before anything of the frame is drawn: how grey it draws, and the grey copies of textures to match. */
    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        long now = System.currentTimeMillis();
        float elapsed = lastFrame == 0 ? 0 : Math.min(0.25F, (now - lastFrame) / 1000F);
        lastFrame = now;
        fade = Math.max(0, Math.min(1, fade + (pulsing != null ? elapsed : -elapsed) / FADE_SECONDS));
        if (fade <= 0) marked = null;
        double phase = (now - pulseStart) / PULSE_MILLIS;
        float wave = (float) (0.5 - 0.5 * Math.cos(phase * Math.PI * 2));
        frameAmount = marked == null ? 0 : fade * (PULSE_LEAST + (PULSE_MOST - PULSE_LEAST) * wave);
        // A block's pulse swings wider, from almost gone to clearly there
        blockAmount = marked == null ? 0 : fade * (BLOCK_PULSE_LEAST + (PULSE_MOST - BLOCK_PULSE_LEAST) * wave);
        // A cast of blocks alone, as a pathway is, has the grey copies to itself, at its own wider swing
        boolean blocksAlone = marked != null && marked.placedBlocks.length > 0
            && marked.placedEntities.length == 0
            && marked.followers.length == 0;
        GreyTextures.refresh(blocksAlone ? blockAmount : frameAmount);
    }

    /** A sneaking click at one of the player's sustained spells lets it go, whatever the wand has selected. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onMouse(MouseEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        KeyBinding use = minecraft.gameSettings.keyBindUseItem;
        if (use.getKeyCode() >= 0 || event.button != use.getKeyCode() + 100) return;
        if (!event.buttonstate) {
            if (clickTaken) event.setCanceled(true);
            clickTaken = false;
            return;
        }
        clickTaken = false;
        EntityPlayer player = minecraft.thePlayer;
        if (minecraft.currentScreen != null || player == null
            || minecraft.theWorld == null
            || !player.isSneaking()
            || !holdsWand(player)) return;
        Looked looked = look(minecraft.theWorld, player);
        if (looked == null) return;
        clickTaken = true;
        event.setCanceled(true);
        if (looked.block) UralteZauberNetwork.requestDispelBlock(looked.x, looked.y, looked.z);
        else UralteZauberNetwork.requestDispelEntity(looked.entityId);
        player.swingItem();
    }

    private static boolean holdsWand(EntityPlayer player) {
        for (CastingHand hand : CastingHand.values()) {
            ItemStack stack = PlayerHandCompat.getItem(player, hand);
            if (stack != null && stack.getItem() instanceof WandItem) return true;
        }
        return false;
    }

    /**
     * The nearest of the player's sustained spells along their look, short of a wall. One they stand within, such as
     * an aura around them, is taken only when nothing else is looked at.
     */
    private static Looked look(World world, EntityPlayer player) {
        Vec3 eyes = player.getPosition(1), facing = player.getLook(1);
        Vec3 end = eyes.addVector(facing.xCoord * LOOK_RANGE, facing.yCoord * LOOK_RANGE, facing.zCoord * LOOK_RANGE);
        MovingObjectPosition wallHit = world.rayTraceBlocks(
            Vec3.createVectorHelper(eyes.xCoord, eyes.yCoord, eyes.zCoord),
            Vec3.createVectorHelper(end.xCoord, end.yCoord, end.zCoord));
        double wall = wallHit == null || wallHit.hitVec == null ? LOOK_RANGE : eyes.distanceTo(wallHit.hitVec);
        Looked outside = null, inside = null;
        double outsideAt = Double.MAX_VALUE, insideAt = Double.MAX_VALUE;
        for (SustainedCasts.Entry entry : SustainedIndicator.entries()) {
            for (int[] ids : new int[][] { entry.placedEntities, entry.followers }) for (int id : ids) {
                Entity entity = world.getEntityByID(id);
                if (entity == null || entity.isDead) continue;
                AxisAlignedBB box = entity.boundingBox.expand(0.1, 0.1, 0.1);
                if (box.isVecInside(eyes)) {
                    MovingObjectPosition exit = box.calculateIntercept(end, eyes);
                    double at = exit == null ? 0 : eyes.distanceTo(exit.hitVec);
                    if (at < insideAt) {
                        insideAt = at;
                        inside = new Looked(entry, id);
                    }
                    continue;
                }
                MovingObjectPosition hit = box.calculateIntercept(eyes, end);
                double at = hit == null ? Double.MAX_VALUE : eyes.distanceTo(hit.hitVec);
                if (at <= wall + SURFACE_SLACK && at < outsideAt) {
                    outsideAt = at;
                    outside = new Looked(entry, id);
                }
            }
            int[] at = entry.placedBlocks;
            for (int i = 0; i + 2 < at.length; i += 3) {
                double distance = blockHit(world, eyes, end, at[i], at[i + 1], at[i + 2]);
                if (distance <= wall + SURFACE_SLACK && distance < outsideAt) {
                    outsideAt = distance;
                    outside = new Looked(entry, at[i], at[i + 1], at[i + 2]);
                }
            }
        }
        return outside != null ? outside : inside;
    }

    /** How far along the look the block here is struck, counting both halves of a door; infinite for a miss. */
    private static double blockHit(World world, Vec3 eyes, Vec3 end, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        double nearest = Double.MAX_VALUE;
        for (int dy = -1; dy <= 1; dy++) {
            if (dy != 0 && !(block instanceof BlockDoor && world.getBlock(x, y + dy, z) == block)) continue;
            MovingObjectPosition hit = AxisAlignedBB.getBoundingBox(x, y + dy, z, x + 1, y + dy + 1, z + 1)
                .calculateIntercept(eyes, end);
            if (hit != null) nearest = Math.min(nearest, eyes.distanceTo(hit.hitVec));
        }
        return nearest;
    }

    /** How grey this entity is drawn now: 0 for one a sneaking click would leave. */
    public static float pulse(Entity entity) {
        SustainedCasts.Entry entry = marked;
        if (entry == null) return 0;
        int id = entity.getEntityId();
        return contains(entry.placedEntities, id) || contains(entry.followers, id) ? frameAmount : 0;
    }

    /** How grey the block here is drawn now. */
    public static float pulse(int x, int y, int z) {
        SustainedCasts.Entry entry = marked;
        if (entry == null) return 0;
        int[] at = entry.placedBlocks;
        for (int i = 0; i + 2 < at.length; i += 3)
            if (at[i] == x && at[i + 1] == y && at[i + 2] == z) return frameAmount;
        return 0;
    }

    private static boolean contains(int[] values, int value) {
        for (int each : values) if (each == value) return true;
        return false;
    }

    /**
     * Draws the placed blocks left out of the terrain, grey and see-through as they pulse; those a moment ago shown
     * again, plainly, until the terrain has them back. A block that can't be left out is drawn grey over itself, and a
     * light's own renderer turns it grey.
     */
    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        SustainedCasts.Entry entry = marked;
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null || ShaderPackCompatibility.isShadowPass()) return;
        if (!SHOWING.isEmpty() && System.currentTimeMillis() > showingUntil) SHOWING.clear();
        // Drawn plainly: those shown again until the terrain has them, and any still left out once the pulse is over
        java.util.Set<Long> plain = new java.util.HashSet<>(SHOWING);
        if (entry == null) plain.addAll(HIDDEN);
        boolean showing = !plain.isEmpty();
        if ((entry == null || entry.placedBlocks.length == 0) && !showing) return;
        if (blocks == null || blocks.blockAccess != world) blocks = new RenderBlocks(world);
        minecraft.entityRenderer.enableLightmap(event.partialTicks);
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_POLYGON_BIT
                | GL11.GL_CURRENT_BIT);
        Tessellator tessellator = Tessellator.instance;
        redrawing = true;
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.01F);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(-1, -1);
            GL11.glShadeModel(GL11.GL_SMOOTH);
            GL11.glColor4f(1, 1, 1, 1);
            if (showing) {
                minecraft.renderEngine.bindTexture(TextureMap.locationBlocksTexture);
                tessellator.startDrawingQuads();
                tessellator
                    .setTranslation(-RenderManager.renderPosX, -RenderManager.renderPosY, -RenderManager.renderPosZ);
                for (long each : plain) {
                    int x = (int) (each >> 38), y = (int) (each << 26 >> 52), z = (int) (each << 38 >> 38);
                    redrawOne(world, x, y, z);
                }
                tessellator.draw();
                tessellator.setTranslation(0, 0, 0);
            }
            if (entry != null && entry.placedBlocks.length > 0) {
                GreyPulse.begin(blockAmount, BLOCK_FADE);
                try {
                    // Bound within the pulse, so that its grey copy is
                    minecraft.renderEngine.bindTexture(TextureMap.locationBlocksTexture);
                    tessellator.startDrawingQuads();
                    tessellator.setTranslation(
                        -RenderManager.renderPosX,
                        -RenderManager.renderPosY,
                        -RenderManager.renderPosZ);
                    int[] at = entry.placedBlocks;
                    for (int i = 0; i + 2 < at.length; i += 3) redraw(world, at[i], at[i + 1], at[i + 2]);
                    tessellator.draw();
                } finally {
                    GreyPulse.end();
                }
            }
        } finally {
            tessellator.setTranslation(0, 0, 0);
            redrawing = false;
            GL11.glPopAttrib();
            minecraft.entityRenderer.disableLightmap(event.partialTicks);
        }
    }

    private static void redraw(World world, int x, int y, int z) {
        if (!world.blockExists(x, y, z) || world.getTileEntity(x, y, z) instanceof TileEntityMagicLight) return;
        Block block = world.getBlock(x, y, z);
        redrawOne(world, x, y, z);
        // Both halves of a door
        if (block instanceof BlockDoor) for (int dy = -1; dy <= 1; dy += 2)
            if (world.getBlock(x, y + dy, z) == block) redrawOne(world, x, y + dy, z);
    }

    private static void redrawOne(World world, int x, int y, int z) {
        if (!world.blockExists(x, y, z)) return;
        Block block = world.getBlock(x, y, z);
        if (block.getRenderType() >= 0) blocks.renderBlockByRenderType(block, x, y, z);
    }

    private DispelPreview() {}
}
