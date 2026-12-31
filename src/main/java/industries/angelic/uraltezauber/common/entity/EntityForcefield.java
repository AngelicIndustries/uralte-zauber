package industries.angelic.uraltezauber.common.entity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.common.magic.ForcefieldChannel;
import industries.angelic.uraltezauber.common.magic.MagicChanneling;
import industries.angelic.uraltezauber.common.magic.MagicForce;
import industries.angelic.uraltezauber.common.magic.SustainedCasts;
import industries.angelic.uraltezauber.common.ownership.SpellOwnership;
import industries.angelic.uraltezauber.common.ownership.SpellRelations;
import industries.angelic.uraltezauber.common.protection.SpellMovement;
import industries.angelic.uraltezauber.common.protection.SpellProtections;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.config.MagicConfig;

/**
 * Spherical barrier with server-owned repulsion and exact ray intersections. A sustained field, raised by a channelled
 * cast, has no lifetime of its own: its caster pays for it each second and for each blow it stops, and it shatters
 * when a blow asks more than they can give.
 */
public final class EntityForcefield extends EntityTimedArea {

    private static final int SUSTAINED_LIFETIME = 20 * 60 * 60 * 24 * 365;
    private static final int UPKEEP_INTERVAL = 20;
    private static final int FADE_TICKS = 10;
    private static final byte IMPACT_STATE = 21, FADE_STATE = 24;

    private int wear;
    private int lastImpactTick = -1000;
    private boolean sustained;
    /** Let go and fading: it no longer stands in a new field's way. */
    private boolean released;
    /** Projectiles already met, so one that bounces along the shell is only paid for once. */
    private final Map<Integer, Integer> met = new HashMap<>();

    public EntityForcefield(World world) {
        super(world);
        resize();
    }

    @Override
    protected void resize() {
        setSize((float) (radius * 2), (float) (radius * 2));
        yOffset = (float) radius;
    }

    /**
     * Sounds from just above the centre. Minecraft would place them at the entity's base, a radius below: under the
     * ground for a field around someone's feet, where Sound Physics muffles them to nothing.
     */
    @Override
    public void playSound(String name, float volume, float pitch) {
        worldObj.playSoundEffect(posX, posY + 1, posZ, name, volume, pitch);
    }

    /** Raises a field that lasts while its caster sustains it. */
    public static boolean raiseSustained(SpellCastContext context, double radius) {
        if (!Double.isFinite(radius) || radius <= 0 || radius > 32 || !context.hasCaster()) return false;
        World world = context.getWorld();
        Entity caster = context.requireCaster();
        EntityForcefield field = new EntityForcefield(world);
        field.initialize(
            context.getOwner(),
            caster.posX,
            caster.boundingBox.minY,
            caster.posZ,
            SUSTAINED_LIFETIME,
            radius,
            0,
            0);
        field.sustained = true;
        if (crowded(field, caster) || !world.spawnEntityInWorld(field)) return false;
        world.playSoundAtEntity(caster, "uraltezauber:spell.forcefield", 1, 1);
        if (caster instanceof net.minecraft.entity.player.EntityPlayerMP player) SustainedCasts.holdSelfPaying(
            player,
            SpellIds.FORCEFIELD,
            ForcefieldChannel.upkeepFor(radius),
            element(),
            new SustainedCasts.Part() {

                @Override
                public boolean stands() {
                    return field.sustained && !field.isDead;
                }

                @Override
                public void release() {
                    field.release(null);
                }

                @Override
                public Object subject() {
                    return field;
                }

                @Override
                public boolean placed() {
                    return true;
                }

                @Override
                public Object shown() {
                    return field;
                }
            });
        return true;
    }

    /**
     * Whether another field stands where one of {@code radius} would rise around {@code caster}, as a sustained cast
     * raises it. Only the server knows which fields are sustained or let go.
     */
    public static boolean crowded(Entity caster, OwnerIdentity owner, double radius) {
        EntityForcefield field = new EntityForcefield(caster.worldObj);
        field.initialize(owner, caster.posX, caster.boundingBox.minY, caster.posZ, SUSTAINED_LIFETIME, radius, 0, 0);
        return crowded(field, caster);
    }

    /** Whether a field stands in the way of {@code field}: any not let go, but the caster's own, which gives way. */
    private static boolean crowded(EntityForcefield field, Entity caster) {
        for (Object other : field.worldObj.getEntitiesWithinAABB(EntityForcefield.class, field.boundingBox))
            if (other instanceof EntityForcefield existing && !existing.released
                && !(existing.sustained && caster.getUniqueID()
                    .equals(existing.getSpellOwnerId())))
                return true;
        return false;
    }

    /** The field this player is sustaining, if any. */
    public static EntityForcefield sustainedBy(net.minecraft.entity.player.EntityPlayer player) {
        for (Object loaded : player.worldObj.loadedEntityList)
            if (loaded instanceof EntityForcefield field && field.sustained
                && !field.isDead
                && player.getUniqueID()
                    .equals(field.getSpellOwnerId()))
                return field;
        return null;
    }

    public boolean isSustained() {
        return sustained;
    }

    /** Whether the field stops things: while it stands. */
    public boolean isHolding() {
        return !isDead;
    }

    /**
     * Lets a sustained field go: it fades over half a second and costs nothing more. Its caster is told why, by
     * {@code reason}'s translation key, unless it is {@code null}.
     */
    public void release(String reason) {
        if (!sustained || isDead) return;
        sustained = false;
        released = true;
        if (reason != null && getSpellOwnerEntity() instanceof EntityPlayerMP caster)
            industries.angelic.uraltezauber.common.network.UralteZauberNetwork.sendStatusMessage(caster, reason);
        fadeOut();
        worldObj.setEntityState(this, FADE_STATE);
        playSound("uraltezauber:entity.shield.deflect", 0.6F, 0.7F);
    }

    private void fadeOut() {
        expireIn(FADE_TICKS);
    }

    /**
     * Breaks a sustained field outright, struck from {@code from}. Watchers see it crack from where the blow landed on
     * it, then burst.
     */
    public void shatter(Vec3 from) {
        if (isDead) return;
        sustained = false;
        Vec3 point = shellPoint(from);
        industries.angelic.uraltezauber.common.network.UralteZauberNetwork.sendSpellEntityEffectAt(
            industries.angelic.uraltezauber.common.spell.SpellEffectIds.FORCEFIELD_SHATTER,
            getEntityId(),
            point.xCoord,
            point.yCoord,
            point.zCoord,
            worldObj.provider.dimensionId);
        playSound("dig.glass", 1.5F, 1);
        setDead();
    }

    /** Lights the shell where a blow from {@code from} lands on it, with a thud. */
    private void ripple(Vec3 from) {
        Vec3 point = shellPoint(from);
        worldObj.setEntityState(this, IMPACT_STATE);
        industries.angelic.uraltezauber.common.network.UralteZauberNetwork.sendSpellEntityEffectAt(
            industries.angelic.uraltezauber.common.spell.SpellIds.FORCEFIELD,
            point.xCoord,
            point.yCoord,
            point.zCoord,
            worldObj.provider.dimensionId);
        playSound("uraltezauber:entity.shield.deflect", 0.5F, 1.1F);
    }

    /** The point of the shell facing {@code from}; its top when there is nothing to face. */
    private Vec3 shellPoint(Vec3 from) {
        double dx = from == null ? 0 : from.xCoord - posX, dy = from == null ? 1 : from.yCoord - posY,
            dz = from == null ? 0 : from.zCoord - posZ, length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1.0E-6) {
            dx = 0;
            dy = length = 1;
        }
        return Vec3
            .createVectorHelper(posX + dx / length * radius, posY + dy / length * radius, posZ + dz / length * radius);
    }

    /**
     * Meets a blow from {@code from} with the caster's magic, dearer the wider the field. Returns the share of it they
     * covered: all of it, and the shell ripples where it landed; short of that, the field shatters.
     */
    public double absorb(double force, String label, Vec3 from) {
        if (!(getSpellOwnerEntity() instanceof net.minecraft.entity.player.EntityPlayer caster)
            || !caster.isEntityAlive()) {
            shatter(from);
            return 0;
        }
        double covered = MagicChanneling.absorb(caster, element(), ForcefieldChannel.blow(force, radius), label);
        if (covered < 1) shatter(from);
        else ripple(from);
        return covered;
    }

    private static SpellElement element() {
        var definition = SpellDataManager.current()
            .get(SpellIds.FORCEFIELD);
        return definition == null ? SpellElement.HEALING : definition.getElement();
    }

    /** Pays the upkeep. Returns false when the field could not be kept up. */
    private boolean keepUp() {
        Entity owner = getSpellOwnerEntity();
        if (!(owner instanceof net.minecraft.entity.player.EntityPlayer caster) || !caster.isEntityAlive()
            || caster.worldObj != worldObj
            || caster.getDistanceSq(posX, posY, posZ)
                > (radius + MagicConfig.forcefield.tetherBlocks) * (radius + MagicConfig.forcefield.tetherBlocks)) {
            release("message.uraltezauber.forcefield.too_far");
            return false;
        }
        if (!MagicChanneling.upkeep(
            caster,
            element(),
            ForcefieldChannel.upkeepFor(radius) * UPKEEP_INTERVAL / 20,
            UPKEEP_INTERVAL,
            "forcefield upkeep")) {
            release("message.uraltezauber.forcefield.no_mana");
            return false;
        }
        met.values()
            .removeIf(tick -> ticksExisted - tick > 40);
        return true;
    }

    public boolean contains(double x, double y, double z) {
        return getDistanceSq(x, y, z) < radius * radius;
    }

    public Vec3 intercept(Vec3 start, Vec3 end) {
        return intersectSphere(start, end, posX, posY, posZ, radius);
    }

    public static Vec3 intersectSphere(Vec3 start, Vec3 end, double x, double y, double z, double radius) {
        double dx = end.xCoord - start.xCoord, dy = end.yCoord - start.yCoord, dz = end.zCoord - start.zCoord;
        double ox = start.xCoord - x, oy = start.yCoord - y, oz = start.zCoord - z;
        double a = dx * dx + dy * dy + dz * dz, b = 2 * (ox * dx + oy * dy + oz * dz),
            c = ox * ox + oy * oy + oz * oz - radius * radius;
        if (a < 1.0E-12) return null;
        double discriminant = b * b - 4 * a * c;
        if (discriminant < 0) return null;
        double root = Math.sqrt(discriminant), t = (-b - root) / (2 * a);
        if (t < 1.0E-6) t = (-b + root) / (2 * a);
        return t >= 1.0E-6 && t <= 1 ? start.addVector(dx * t, dy * t, dz * t) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote && ticksExisted == 1)
            industries.angelic.uraltezauber.UralteZauber.proxy.playForcefieldAmbient(this);
        if (isDead || worldObj.isRemote) return;
        if (sustained && ticksExisted % UPKEEP_INTERVAL == 0 && !keepUp()) return;
        List<Entity> nearby = worldObj.getEntitiesWithinAABBExcludingEntity(this, boundingBox.expand(4, 4, 4));
        for (Entity entity : nearby) {
            if (entity.isDead || entity instanceof EntityXPOrb || entity instanceof EntityMagicConstruct) continue;
            if (allowsProjectile(entity)) continue;
            if (entity instanceof EntityLivingBase && (getSpellOwnerId().equals(entity.getUniqueID())
                || SpellRelations.isAllied(getOwnerIdentity(), SpellOwnership.resolve(entity)))) continue;
            if (entity instanceof EntityLivingBase living) {
                if (!SpellMovement.canMove(getOwnerIdentity(), living)) continue;
            } else if (!SpellProtections.canMove(getOwnerIdentity(), entity)) continue;
            double centerY = (entity.boundingBox.minY + entity.boundingBox.maxY) / 2;
            Vec3 current = Vec3.createVectorHelper(entity.posX, centerY, entity.posZ),
                next = current.addVector(entity.motionX, entity.motionY, entity.motionZ);
            double dx = current.xCoord - posX, dy = current.yCoord - posY, dz = current.zCoord - posZ,
                distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            boolean living = entity instanceof EntityLivingBase;
            Vec3 impact = intercept(current, next);
            if (living ? distance > radius + entity.width / 2 && impact == null : impact == null) continue;
            if (sustained && !living && met.put(entity.getEntityId(), ticksExisted) == null) {
                double covered = absorb(MagicForce.of(entity), "forcefield hit", current);
                if (covered < 1) {
                    MagicForce.weaken(entity, 1 - covered);
                    return;
                }
            }
            if (living && getSpellOwnerEntity() instanceof net.minecraft.entity.player.EntityPlayer player
                && industries.angelic.uraltezauber.api.artefact.ArtefactAccess
                    .isActive(player, industries.angelic.uraltezauber.common.item.ModItems.RING_INTERDICTION))
                industries.angelic.uraltezauber.common.damage.SpellDamage.attackIndirect(
                    industries.angelic.uraltezauber.common.spell.SpellIds.FORCEFIELD,
                    this,
                    this,
                    entity,
                    1,
                    industries.angelic.uraltezauber.api.damage.SpellDamageType.MAGIC);
            if (distance < 1.0E-6) {
                dx = 1;
                dy = 0;
                dz = 0;
                distance = 1;
            }
            double nudge = living ? 0.25 : contains(current.xCoord, current.yCoord, current.zCoord) ? -0.1 : 0.1;
            entity.motionX = -0.2 * entity.motionX + dx / distance * nudge;
            entity.motionY = -0.2 * entity.motionY + dy / distance * nudge;
            entity.motionZ = -0.2 * entity.motionZ + dz / distance * nudge;
            if (!living && impact != null) {
                // Place fast projectiles just on their original side before their next update.
                double side = contains(current.xCoord, current.yCoord, current.zCoord) ? -0.05 : 0.05;
                entity.setPosition(
                    impact.xCoord + dx / distance * side,
                    entity.posY + impact.yCoord - centerY + dy / distance * side,
                    impact.zCoord + dz / distance * side);
            }
            if (entity.onGround && entity.motionY < 0) entity.motionY = 0.1;
            entity.velocityChanged = true;
            if (entity instanceof EntityPlayerMP player)
                player.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(entity));
            if (ticksExisted % 5 == 0) {
                // A mob's push against a sustained field is a blow like any other: paid for, rippling where it lands
                if (sustained && living) {
                    if (absorb(MagicConfig.forcefield.manaPerShove, "forcefield shove", current) < 1) return;
                    continue;
                }
                playSound("uraltezauber:entity.shield.deflect", 0.3F, 1.3F);
                if (!sustained) wearDown();
                worldObj.setEntityState(this, IMPACT_STATE);
                industries.angelic.uraltezauber.common.network.UralteZauberNetwork.sendSpellEntityEffectAt(
                    industries.angelic.uraltezauber.common.spell.SpellIds.FORCEFIELD,
                    posX + dx / distance * radius,
                    posY + dy / distance * radius,
                    posZ + dz / distance * radius,
                    worldObj.provider.dimensionId);
            }
        }
    }

    public boolean allowsProjectile(Entity projectile) {
        Entity shooter;
        if (projectile instanceof industries.angelic.uraltezauber.api.ownership.ISpellOwned owned)
            shooter = owned.getSpellOwnerEntity();
        else if (projectile instanceof net.minecraft.entity.projectile.EntityArrow arrow)
            shooter = arrow.shootingEntity;
        else if (projectile instanceof net.minecraft.entity.projectile.EntityThrowable thrown)
            shooter = thrown.getThrower();
        else if (projectile instanceof net.minecraft.entity.projectile.EntityFireball fireball)
            shooter = fireball.shootingEntity;
        else if (projectile instanceof cpw.mods.fml.common.registry.IThrowableEntity thrown)
            shooter = thrown.getThrower();
        else return false;
        return allowsShooter(shooter);
    }

    public boolean allowsShooter(Entity shooter) {
        if (shooter == null || !SpellRelations.isAllied(getOwnerIdentity(), SpellOwnership.resolve(shooter)))
            return false;
        return defender(getSpellOwnerEntity()) || defender(shooter);
    }

    private static boolean defender(Entity entity) {
        return entity instanceof net.minecraft.entity.player.EntityPlayer player
            && industries.angelic.uraltezauber.api.artefact.ArtefactAccess
                .isActive(player, industries.angelic.uraltezauber.common.item.ModItems.RING_DEFENDER);
    }

    private void wearDown() {
        int total = Math.max(0, getLifetime() - wear);
        int loss = total - (int) (total * 0.99);
        wear += loss;
        shortenLifetime(loss);
    }

    @Override
    public void handleHealthUpdate(byte state) {
        if (state == IMPACT_STATE) {
            if (!sustained) wearDown();
            lastImpactTick = ticksExisted;
        } else if (state == FADE_STATE) {
            sustained = false;
            fadeOut();
        } else super.handleHealthUpdate(state);
    }

    public float impactFlash(float partial) {
        return Math.max(0, 1 - (ticksExisted - lastImpactTick + partial) / 12F);
    }

    @Override
    protected float initialFormationAge() {
        // Impacts shorten expiry but do not make a newly created field visually older.
        return super.initialFormationAge() - wear;
    }

    @Override
    protected void writeConstructToNBT(net.minecraft.nbt.NBTTagCompound nbt) {
        super.writeConstructToNBT(nbt);
        nbt.setInteger("wear", wear);
        nbt.setBoolean("sustained", sustained);
    }

    @Override
    protected void readConstructFromNBT(net.minecraft.nbt.NBTTagCompound nbt) {
        super.readConstructFromNBT(nbt);
        wear = Math.max(0, nbt.getInteger("wear"));
        sustained = nbt.getBoolean("sustained");
    }

    @Override
    protected void writeConstructSpawnData(io.netty.buffer.ByteBuf buffer) {
        super.writeConstructSpawnData(buffer);
        buffer.writeInt(wear);
        buffer.writeBoolean(sustained);
    }

    @Override
    protected void readConstructSpawnData(io.netty.buffer.ByteBuf buffer) {
        super.readConstructSpawnData(buffer);
        wear = Math.max(0, buffer.readInt());
        sustained = buffer.readBoolean();
    }
}
