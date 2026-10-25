package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.ownership.SpellOwnership;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;
import org.fentanylsolutions.uraltezauber.common.protection.SpellMovement;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;

/** Spherical barrier with server-owned repulsion and exact ray intersections. */
public final class EntityForcefield extends EntityTimedArea {

    private int wear;
    private int lastImpactTick = -1000;

    public EntityForcefield(World world) {
        super(world);
        resize();
    }

    @Override
    protected void resize() {
        setSize((float) (radius * 2), (float) (radius * 2));
        yOffset = (float) radius;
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
            org.fentanylsolutions.uraltezauber.UralteZauber.proxy.playForcefieldAmbient(this);
        if (isDead || worldObj.isRemote) return;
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
            if (living && getSpellOwnerEntity() instanceof net.minecraft.entity.player.EntityPlayer player
                && org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess
                    .isActive(player, org.fentanylsolutions.uraltezauber.common.item.ModItems.RING_INTERDICTION))
                org.fentanylsolutions.uraltezauber.common.damage.SpellDamage.attackIndirect(
                    org.fentanylsolutions.uraltezauber.common.spell.SpellIds.FORCEFIELD,
                    this,
                    this,
                    entity,
                    1,
                    org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType.MAGIC);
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
                playSound("uraltezauber:entity.shield.deflect", 0.3F, 1.3F);
                wearDown();
                worldObj.setEntityState(this, (byte) 21);
                org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork.sendSpellEntityEffectAt(
                    org.fentanylsolutions.uraltezauber.common.spell.SpellIds.FORCEFIELD,
                    posX + dx / distance * radius,
                    posY + dy / distance * radius,
                    posZ + dz / distance * radius,
                    worldObj.provider.dimensionId);
            }
        }
    }

    public boolean allowsProjectile(Entity projectile) {
        Entity shooter;
        if (projectile instanceof org.fentanylsolutions.uraltezauber.api.ownership.ISpellOwned owned)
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
            && org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess
                .isActive(player, org.fentanylsolutions.uraltezauber.common.item.ModItems.RING_DEFENDER);
    }

    private void wearDown() {
        int total = Math.max(0, getLifetime() - wear);
        int loss = total - (int) (total * 0.99);
        wear += loss;
        shortenLifetime(loss);
    }

    @Override
    public void handleHealthUpdate(byte state) {
        if (state == 21) {
            wearDown();
            lastImpactTick = ticksExisted;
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
    }

    @Override
    protected void readConstructFromNBT(net.minecraft.nbt.NBTTagCompound nbt) {
        super.readConstructFromNBT(nbt);
        wear = Math.max(0, nbt.getInteger("wear"));
    }

    @Override
    protected void writeConstructSpawnData(io.netty.buffer.ByteBuf buffer) {
        super.writeConstructSpawnData(buffer);
        buffer.writeInt(wear);
    }

    @Override
    protected void readConstructSpawnData(io.netty.buffer.ByteBuf buffer) {
        super.readConstructSpawnData(buffer);
        wear = Math.max(0, buffer.readInt());
    }
}
