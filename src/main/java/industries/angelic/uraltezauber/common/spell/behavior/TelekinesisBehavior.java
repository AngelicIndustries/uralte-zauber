package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.entity.EntityConfigMatcher;
import industries.angelic.uraltezauber.common.item.AmuletEffects;
import industries.angelic.uraltezauber.common.protection.BlockInteractions;
import industries.angelic.uraltezauber.config.GameplayConfig;
import industries.angelic.uraltezauber.mixininterfaces.ITelekineticIronGolem;

public final class TelekinesisBehavior extends RaySpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.telekinesis";
    private static final float CAST_SOUND_VOLUME = 1;
    private static final float CAST_SOUND_PITCH = 1;
    /** How far the ray bends towards a target, shared with the preview of a channelled cast. */
    public static final float AIM_ASSIST = 0.4F;
    private static final double ITEM_PULL_DIVISOR = 6;
    private static final double DISARM_PULL_DIVISOR = 20;
    /** The parameters of Block.onBlockActivated, which no other method of a block shares. */
    private static final Class<?>[] ACTIVATION = { net.minecraft.world.World.class, int.class, int.class, int.class,
        EntityPlayer.class, int.class, float.class, float.class, float.class };
    private static final java.util.Map<Class<?>, Boolean> USABLE = new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        Vec3 origin = RayCasting.visualTrace(context.getOrigin(), trace)
            .getOrigin();
        if (target instanceof EntityItem item) {
            applyVelocity(item, calculatePullVelocity(origin, item.posX, item.posY, item.posZ, ITEM_PULL_DIVISOR));
            return true;
        }
        if (!(target instanceof EntityLivingBase living) || !SpellDamage.canAffect(context.getOwner(), living)) {
            return false;
        }
        boolean provoked = provoke(context, living);
        return disarm(context, living, origin) || provoked;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        if (!(context.getCaster() instanceof EntityPlayer player)
            || !BlockInteractions.canInteract(player, context.getWorld(), hit.blockX, hit.blockY, hit.blockZ)) {
            return false;
        }
        Block block = context.getWorld()
            .getBlock(hit.blockX, hit.blockY, hit.blockZ);
        return block
            .onBlockActivated(context.getWorld(), hit.blockX, hit.blockY, hit.blockZ, player, hit.sideHit, 0, 0, 0);
    }

    /**
     * An item it pulls; a creature it may affect it provokes and may disarm; a player it may affect only something
     * they hold. Whether the caster can push hard enough to disarm is the channel's to price.
     */
    @Override
    protected String refuseEntity(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (target instanceof EntityItem) return null;
        String refusal = super.refuseEntity(context, trace, target);
        if (refusal != null) return refusal;
        Entity caster = context.getOwner()
            .getEntity();
        if (target instanceof EntityLiving && caster instanceof EntityLivingBase) return null;
        return hasDisarmTarget(caster, (EntityLivingBase) target) ? null : "message.uraltezauber.cast.nothing_to_take";
    }

    /** A block it may reach that does something when used; claims aside on the client. */
    @Override
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        var world = context.getWorld();
        if (!(context.getCaster() instanceof EntityPlayer player)) return NOTHING_IN_REACH;
        // Claims and locks are known to the server alone
        if (!world.isRemote && !BlockInteractions.canInteract(player, world, hit.blockX, hit.blockY, hit.blockZ))
            return "message.uraltezauber.cast.protected";
        return usable(world.getBlock(hit.blockX, hit.blockY, hit.blockZ)) ? null : NOTHING_IN_REACH;
    }

    /**
     * Whether using this block may do something: whether its class, or one between it and Block, overrides
     * onBlockActivated, which in Block itself does nothing. Matched by its parameters, whatever its mapped name.
     */
    private static boolean usable(Block block) {
        return USABLE.computeIfAbsent(block.getClass(), type -> {
            try {
                for (Class<?> c = type; c != null && c != Block.class; c = c.getSuperclass())
                    for (java.lang.reflect.Method method : c.getDeclaredMethods())
                        if (method.getReturnType() == boolean.class
                            && java.util.Arrays.equals(method.getParameterTypes(), ACTIVATION)) return true;
                return false;
            } catch (LinkageError error) {
                // A class that can't be looked into may well do something
                return true;
            }
        });
    }

    @Override
    protected float aimAssist() {
        return AIM_ASSIST;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        SpellBehaviorEffects.playSound(context, CAST_SOUND, CAST_SOUND_VOLUME, CAST_SOUND_PITCH);
    }

    /** Whether {@code caster} could disarm {@code target}, mana aside: the target holds something and may lose it. */
    public static boolean canDisarm(Entity caster, EntityLivingBase target) {
        return hasDisarmTarget(caster, target) && !AmuletEffects.isAnchored(target);
    }

    private static boolean hasDisarmTarget(Entity caster, EntityLivingBase target) {
        if (!GameplayConfig.allowTelekineticDisarmament
            || !EntityConfigMatcher.matches(target, GameplayConfig.telekinesisDisarmWhitelist)) {
            return false;
        }
        if (target instanceof EntityPlayer targetPlayer && caster instanceof EntityPlayer casterPlayer
            && !casterPlayer.canAttackPlayer(targetPlayer)) {
            return false;
        }
        return getHeldObject(target) != null;
    }

    private static boolean disarm(SpellCastContext context, EntityLivingBase target, Vec3 origin) {
        if (!hasDisarmTarget(
            context.getOwner()
                .getEntity(),
            target)) return false;
        if (AmuletEffects.isAnchored(target)) {
            SpellBehaviorEffects.resisted(context.getCaster());
            return true;
        }
        ItemStack held = getHeldObject(target);
        // Cast from a channelling wand, the caster pays for the disarm, and may not be able to
        if (!industries.angelic.uraltezauber.common.magic.TelekinesisChannel.payToDisarm(target)) {
            resist(context, target);
            return false;
        }
        EntityItem dropped = target.entityDropItem(held, 0);
        if (dropped == null) {
            return false;
        }
        clearHeldObject(target);
        if (target instanceof EntityPlayer player) {
            player.inventory.markDirty();
            player.inventoryContainer.detectAndSendChanges();
        }

        Vec3 velocity = calculatePullVelocity(origin, target.posX, target.posY, target.posZ, DISARM_PULL_DIVISOR);
        dropped.motionX = velocity.xCoord;
        dropped.motionZ = velocity.zCoord;
        dropped.velocityChanged = true;
        return true;
    }

    /**
     * A target whose hold was too strong shows it: it swings what it holds, a puff of magic breaks at its hand, and a
     * Zombie Pigman takes it as a blow, turning on the caster as if struck.
     */
    private static void resist(SpellCastContext context, EntityLivingBase target) {
        target.swingItem();
        if (target.worldObj instanceof net.minecraft.world.WorldServer world) world.func_147487_a(
            "witchMagic",
            target.posX,
            target.posY + target.height * 0.6,
            target.posZ,
            16,
            0.3,
            0.2,
            0.3,
            0.05);
        if (target instanceof net.minecraft.entity.monster.EntityPigZombie pigman) {
            target.worldObj.playSoundAtEntity(pigman, "mob.zombiepig.zpigangry", 1.5F, 1.4F);
            // The anger a blow would bring, without the blow
            cpw.mods.fml.relauncher.ReflectionHelper.setPrivateValue(
                net.minecraft.entity.monster.EntityPigZombie.class,
                pigman,
                400 + pigman.getRNG()
                    .nextInt(400),
                "angerLevel",
                "field_70837_d");
            net.minecraft.entity.Entity caster = context.getOwner()
                .getEntity();
            if (caster != null) pigman.setTarget(caster);
        } else target.worldObj.playSoundAtEntity(target, "random.anvil_land", 0.4F, 1.6F);
    }

    private static boolean provoke(SpellCastContext context, EntityLivingBase target) {
        if (!(target instanceof EntityLiving living)) {
            return false;
        }
        if (!(context.getOwner()
            .getEntity() instanceof EntityLivingBase caster)) {
            return false;
        }
        living.setAttackTarget(caster);
        if (living instanceof EntityCreature creature) {
            creature.setTarget(caster);
        }
        if (living instanceof EntityEnderman enderman) {
            enderman.setScreaming(true);
        }
        return true;
    }

    private static ItemStack getHeldObject(EntityLivingBase target) {
        if (target instanceof EntityEnderman enderman) {
            Block carried = enderman.func_146080_bZ();
            if (carried != null && carried != Blocks.air) {
                Item item = Item.getItemFromBlock(carried);
                return item == null ? null : new ItemStack(item, 1, enderman.getCarryingData());
            }
        }
        if (target instanceof EntityIronGolem golem && golem.getHoldRoseTick() > 0) {
            return new ItemStack(Blocks.red_flower, 1, 0);
        }
        return target.getEquipmentInSlot(0);
    }

    private static void clearHeldObject(EntityLivingBase target) {
        if (target instanceof EntityEnderman enderman && enderman.func_146080_bZ() != Blocks.air) {
            enderman.func_146081_a(Blocks.air);
            enderman.setCarryingData(0);
        } else if (target instanceof EntityIronGolem golem && golem.getHoldRoseTick() > 0) {
            ((ITelekineticIronGolem) golem).uraltezauber$dropHeldPoppy();
        } else {
            target.setCurrentItemOrArmor(0, null);
        }
    }

    static Vec3 calculatePullVelocity(Vec3 origin, double targetX, double targetY, double targetZ, double divisor) {
        return Vec3.createVectorHelper(
            (origin.xCoord - targetX) / divisor,
            (origin.yCoord - targetY) / divisor,
            (origin.zCoord - targetZ) / divisor);
    }

    private static void applyVelocity(Entity entity, Vec3 velocity) {
        entity.motionX = velocity.xCoord;
        entity.motionY = velocity.yCoord;
        entity.motionZ = velocity.zCoord;
        entity.velocityChanged = true;
    }
}
