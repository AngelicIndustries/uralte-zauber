package industries.angelic.uraltezauber.client.entity;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.WandCastingAnimations;
import industries.angelic.uraltezauber.client.render.WandCastingDiagnostics;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.spell.SpellIds;

@SideOnly(Side.CLIENT)
public final class EntityLightningArcFX extends Entity {

    private static final int LIFETIME = 3;
    public float widthScale = 1;
    private static final int FULL_BRIGHTNESS = 0xF000F0;

    private final Entity target;
    private final Vec3 fixedEnd;
    private final EntityLivingBase trackedCaster;
    private final double trackedDistance;
    private final ResourceLocation tipSpellId;
    private final CastingHand tipHand;
    private final long visualSeed;

    public EntityLightningArcFX(World world, Vec3 origin, Vec3 end, Entity target) {
        this(world, origin, end, target, null, origin.distanceTo(end));
    }

    public EntityLightningArcFX(World world, Vec3 origin, Vec3 end, Entity target, EntityLivingBase trackedCaster,
        double trackedDistance) {
        this(world, origin, end, target, trackedCaster, trackedDistance, SpellIds.LIGHTNING_RAY);
    }

    public EntityLightningArcFX(World world, Vec3 origin, Vec3 end, Entity target, EntityLivingBase trackedCaster,
        double trackedDistance, ResourceLocation tipSpellId) {
        super(world);
        this.target = target;
        fixedEnd = copy(end);
        this.trackedCaster = trackedCaster;
        this.trackedDistance = trackedDistance;
        this.tipSpellId = tipSpellId;
        tipHand = trackedCaster == Minecraft.getMinecraft().thePlayer
            ? PlayerHandCompat.getActiveHand(Minecraft.getMinecraft().thePlayer)
            : null;
        visualSeed = rand.nextLong();
        ignoreFrustumCheck = true;
        setSize(0, 0);
        setPosition(origin.xCoord, origin.yCoord, origin.zCoord);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (hasExpired(ticksExisted)) {
            setDead();
        }
    }

    static boolean hasExpired(int age) {
        // ParticleLightning uses Particle's post-increment age check: maxAge 3 expires on the fourth update.
        return age > LIFETIME;
    }

    public Vec3 getRenderStart(float partialTicks) {
        if (trackedCaster == null || trackedCaster.isDead) {
            return Vec3.createVectorHelper(posX, posY, posZ);
        }
        if (trackedCaster == Minecraft.getMinecraft().thePlayer) {
            boolean firstPerson = Minecraft.getMinecraft().gameSettings.thirdPersonView == 0;
            Vec3 tip = tipSpellId == null ? null
                : WandCastingDiagnostics.latestRenderedTip(Minecraft.getMinecraft().thePlayer, tipSpellId, tipHand);
            if (tip != null) {
                return tip;
            }
            if (firstPerson) {
                return WandCastingAnimations
                    .firstPersonRayOrigin(Minecraft.getMinecraft().thePlayer, tipHand, partialTicks);
            }
        }
        return interpolatedVisualOrigin(trackedCaster, partialTicks);
    }

    public Vec3 getRenderEnd(float partialTicks, Vec3 renderStart) {
        if (target == null || target.isDead) {
            if (trackedCaster == null || trackedCaster.isDead) {
                return copy(fixedEnd);
            }
            Vec3 look = trackedCaster.getLook(partialTicks)
                .normalize();
            return renderStart
                .addVector(look.xCoord * trackedDistance, look.yCoord * trackedDistance, look.zCoord * trackedDistance);
        }
        return Vec3.createVectorHelper(
            target.prevPosX + (target.posX - target.prevPosX) * partialTicks,
            target.prevPosY + (target.posY - target.prevPosY) * partialTicks + target.height / 2,
            target.prevPosZ + (target.posZ - target.prevPosZ) * partialTicks);
    }

    public long getVisualSeed() {
        return visualSeed;
    }

    /** The spell whose colour the arc takes: Lightning Ray's when none was given. */
    public ResourceLocation getSpellId() {
        return tipSpellId != null ? tipSpellId : SpellIds.LIGHTNING_RAY;
    }

    public boolean hasTarget() {
        return target != null;
    }

    public boolean usesFirstPersonWandTip() {
        Minecraft minecraft = Minecraft.getMinecraft();
        return trackedCaster == minecraft.thePlayer && minecraft.gameSettings.thirdPersonView == 0;
    }

    @Override
    public boolean isInRangeToRenderDist(double distance) {
        return true;
    }

    @Override
    public int getBrightnessForRender(float partialTicks) {
        return FULL_BRIGHTNESS;
    }

    @Override
    protected void entityInit() {}

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {}

    private static Vec3 copy(Vec3 vector) {
        return Vec3.createVectorHelper(vector.xCoord, vector.yCoord, vector.zCoord);
    }

    private static Vec3 interpolatedVisualOrigin(EntityLivingBase caster, float partialTicks) {
        Vec3 look = caster.getLook(partialTicks)
            .normalize();
        double x = caster.prevPosX + (caster.posX - caster.prevPosX) * partialTicks;
        double y = caster.prevPosY + (caster.posY - caster.prevPosY) * partialTicks;
        double z = caster.prevPosZ + (caster.posZ - caster.prevPosZ) * partialTicks;
        return Vec3.createVectorHelper(
            x + look.xCoord * RayCasting.VISUAL_FORWARD_OFFSET,
            y + caster.getEyeHeight() - RayCasting.VISUAL_Y_OFFSET + look.yCoord * RayCasting.VISUAL_FORWARD_OFFSET,
            z + look.zCoord * RayCasting.VISUAL_FORWARD_OFFSET);
    }
}
