package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.IItemRenderer.ItemRenderType;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.api.spell.SpellCastingAction;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.client.audio.ContinuousSpellSounds;
import industries.angelic.uraltezauber.client.audio.WandChargeEffects;
import industries.angelic.uraltezauber.client.input.WandBlockUse;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.config.ClientConfig;

/** Official 1.12 wand poses translated to 1.7's biped and item renderers. */
@SideOnly(Side.CLIENT)
public final class WandCastingAnimations {

    private static final float FIRST_PERSON_POINT_ROTATION = 80;
    private static final double FIRST_PERSON_RAY_LATERAL_OFFSET = 0.22;
    private static final float THIRD_PERSON_POINT_ROTATION = 50;
    private static final float THIRD_PERSON_POINT_RAISE = 0.35F;
    private static final float ICON_CENTER = 0.5F;
    private static final float FIRST_PERSON_MAX_CHARGE_RAISE = 0.1F;
    private static final float FIRST_PERSON_RAY_POSE_X = 0.12F;
    private static final float FIRST_PERSON_RAY_POSE_Y = 0.88F;
    private static final float FIRST_PERSON_RAY_POSE_Z = -0.03125F;
    private static final float ICON_HANDLE_X = 0.88F;
    private static final float ICON_HANDLE_Y = 0.12F;

    public static void applyThirdPerson(ModelBiped model, EntityPlayer player, float ageInTicks) {
        if (!ClientConfig.enableCastingAnimations) {
            return;
        }
        if (WandBlockUse.pointing(player)) {
            point(player, model.bipedRightArm, true, MathHelper.clamp_float(ageInTicks - player.ticksExisted, 0, 1));
            return;
        }
        ItemStack activeStack = player.getItemInUse();
        ActiveCast cast = resolve(
            player,
            activeStack == null ? PlayerHandCompat.getPreferredWand(player) : activeStack);
        if (cast == null || cast.action == SpellCastingAction.NONE) {
            return;
        }

        CastingHand hand = cast.hand;
        boolean right = hand == CastingHand.MAIN_HAND;
        ModelRenderer arm = right ? model.bipedRightArm : model.bipedLeftArm;
        float partialTicks = MathHelper.clamp_float(ageInTicks - player.ticksExisted, 0, 1);
        float elapsed = player.getItemInUseDuration() + partialTicks;

        switch (cast.action) {
            case POINT -> point(player, arm, right, partialTicks);
            case POINT_UP -> addRotation(arm, -2.2F, right ? 0.2F : -0.2F, 0);
            case POINT_DOWN -> {
                float yaw = Math.min(0.4F + elapsed * 0.05F, 0.7F);
                addRotation(arm, -0.2F, right ? yaw : -yaw, 0);
            }
            case SUMMON -> {
                float pitch = -Math.min(0.4F + elapsed * 0.2F, 2);
                addRotation(model.bipedRightArm, pitch, 1.2F, 0);
                addRotation(model.bipedLeftArm, pitch, -1.2F, 0);
            }
            case THRUST -> thrust(model, arm, player, right);
            case IMBUE -> imbue(model, arm, player, hand, right, elapsed);
            case GRAPPLE -> point(player, arm, right, partialTicks);
            case BLOCK -> {
                // Vanilla's EnumAction.block pose is supplied by the wand/scroll.
            }
            case NONE -> {
                // Handled above; retained to keep the switch exhaustive.
            }
        }
    }

    /** Applies the pointing-model delta in the final rendered icon plane. */
    public static void transformRenderedIcon(EntityPlayer player, ItemStack renderedStack, ItemRenderType type) {
        if (WandBlockUse.pointing(player) && renderedHand(player, renderedStack) == CastingHand.MAIN_HAND) {
            if (ClientConfig.enableCastingAnimations && type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
                rotateIcon(-FIRST_PERSON_POINT_ROTATION);
            } else if (ClientConfig.enableCastingAnimations && type == ItemRenderType.EQUIPPED) {
                GL11.glTranslatef(0, THIRD_PERSON_POINT_RAISE, 0);
                rotateIcon(-THIRD_PERSON_POINT_ROTATION);
            }
            if (WandBlockUse.tapping(player)) WandCastingDiagnostics.captureRenderedTip(
                player,
                type,
                CastingHand.MAIN_HAND,
                industries.angelic.uraltezauber.common.magic.CrystalTap.EFFECT);
            return;
        }
        ActiveCast cast = resolve(player, renderedStack);
        if (cast == null) {
            cast = resolveCadCast(player, renderedStack, type);
        }
        if (cast == null) {
            WandCastingDiagnostics.captureSelectedWandTip(player, renderedStack, type);
            WandCastingDiagnostics.logSkippedFirstPersonRayTransform(player, renderedStack, type, "NO_ACTIVE_CAST");
            return;
        }
        float chargeRaise = type == ItemRenderType.EQUIPPED_FIRST_PERSON
            ? chargeRaise(WandChargeEffects.INSTANCE.progress(player, WandCastingDiagnostics.renderPartialTicks()))
            : 0;
        if (!pointsWand(cast.action)) {
            translateScreenUpAfterRotation(0, chargeRaise);
            WandCastingDiagnostics
                .logSkippedFirstPersonRayTransform(player, renderedStack, type, "ACTION_" + cast.action);
            return;
        }
        boolean ray = SpellCasting.isContinuousRaySpell(cast.definition.getId())
            || type == ItemRenderType.EQUIPPED_FIRST_PERSON && LightningWandTipCad.isEnabled()
                && LightningWandTipPolicy.usesExactTip(cast.definition.getId());
        if (type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
            // Backhand mirrors the entire vanilla first-person item matrix before
            // asking ItemRenderer to draw the offhand. Mirroring our icon rotation
            // again would cancel that handedness and leave the wand standing
            // upright in the middle of the screen, detached from the offhand.
            float rotation = -FIRST_PERSON_POINT_ROTATION;
            if (!ray || !alignFirstPersonRayPose(player, type, cast.hand, rotation)) {
                rotateIcon(rotation);
            }
            translateScreenUpAfterRotation(rotation, chargeRaise);
        } else if (type == ItemRenderType.EQUIPPED) {
            float rotation = ray ? bestThirdPersonRayRotation(player, cast.hand)
                : cast.hand == CastingHand.MAIN_HAND ? -THIRD_PERSON_POINT_ROTATION : THIRD_PERSON_POINT_ROTATION;
            if (ray) {
                rotateIconAroundHandle(rotation);
            } else {
                GL11.glTranslatef(0, THIRD_PERSON_POINT_RAISE, 0);
                rotateIcon(rotation);
            }
        }
        WandCastingDiagnostics.logRenderedWand(player, type, cast.hand, cast.definition.getId());
    }

    static float chargeRaise(float progress) {
        float clamped = MathHelper.clamp_float(progress, 0, 1);
        float eased = clamped * clamped * (3 - 2 * clamped);
        return FIRST_PERSON_MAX_CHARGE_RAISE * eased;
    }

    private static void translateScreenUpAfterRotation(float rotationDegrees, float distance) {
        if (distance <= 0) {
            return;
        }
        double radians = Math.toRadians(rotationDegrees);
        GL11.glTranslatef((float) Math.sin(radians) * distance, (float) Math.cos(radians) * distance, 0);
    }

    /** Keeps the established ray-casting pose fixed while the independently calibrated origin moves over it. */
    private static boolean alignFirstPersonRayPose(EntityPlayer player, ItemRenderType type, CastingHand hand,
        float rotationDegrees) {
        Vec3 worldTarget = firstPersonRayOrigin(player, hand);
        Vec3 localTarget = WandCastingDiagnostics.worldToCurrentItemSpace(player, type, worldTarget);
        if (localTarget == null) {
            WandCastingDiagnostics.logFirstPersonRayAlignmentFailure(player, type, hand, worldTarget);
            return false;
        }

        double radians = Math.toRadians(rotationDegrees);
        double cosine = Math.cos(radians);
        double sine = Math.sin(radians);
        double tipX = FIRST_PERSON_RAY_POSE_X - ICON_CENTER;
        double tipY = FIRST_PERSON_RAY_POSE_Y - ICON_CENTER;
        double rotatedTipX = ICON_CENTER + tipX * cosine - tipY * sine;
        double rotatedTipY = ICON_CENTER + tipX * sine + tipY * cosine;
        Vec3 rotatedTip = Vec3.createVectorHelper(rotatedTipX, rotatedTipY, FIRST_PERSON_RAY_POSE_Z);
        Vec3 correction = Vec3.createVectorHelper(
            localTarget.xCoord - rotatedTipX,
            localTarget.yCoord - rotatedTipY,
            localTarget.zCoord - FIRST_PERSON_RAY_POSE_Z);
        WandCastingDiagnostics
            .captureFirstPersonRayAlignment(player, hand, worldTarget, localTarget, rotatedTip, correction);

        GL11.glTranslated(correction.xCoord, correction.yCoord, correction.zCoord);
        rotateIcon(rotationDegrees);
        return true;
    }

    /**
     * Keeps the first-person crystal beside the crosshair so a continuous ray
     * visibly converges from the wand instead of disappearing behind it.
     */
    public static Vec3 firstPersonRayOrigin(EntityPlayer player, CastingHand hand) {
        float partialTicks = MathHelper.clamp_float(WandCastingDiagnostics.renderPartialTicks(), 0, 1);
        return firstPersonRayOrigin(player, hand, partialTicks);
    }

    public static Vec3 firstPersonRayOrigin(EntityPlayer player, CastingHand hand, float partialTicks) {
        partialTicks = MathHelper.clamp_float(partialTicks, 0, 1);
        Vec3 look = player.getLook(partialTicks)
            .normalize();
        double x = player.prevPosX + (player.posX - player.prevPosX) * partialTicks;
        double y = player.prevPosY + (player.posY - player.prevPosY) * partialTicks;
        double z = player.prevPosZ + (player.posZ - player.prevPosZ) * partialTicks;
        Vec3 origin = Vec3.createVectorHelper(
            x + look.xCoord * RayCasting.VISUAL_FORWARD_OFFSET,
            y + player.getEyeHeight() - RayCasting.VISUAL_Y_OFFSET + look.yCoord * RayCasting.VISUAL_FORWARD_OFFSET,
            z + look.zCoord * RayCasting.VISUAL_FORWARD_OFFSET);
        double horizontalLength = Math.sqrt(look.xCoord * look.xCoord + look.zCoord * look.zCoord);
        double rightX = horizontalLength < 1.0E-6 ? 0 : -look.zCoord / horizontalLength;
        double rightZ = horizontalLength < 1.0E-6 ? 0 : look.xCoord / horizontalLength;
        double handedOffset = hand == CastingHand.OFF_HAND ? -FIRST_PERSON_RAY_LATERAL_OFFSET
            : FIRST_PERSON_RAY_LATERAL_OFFSET;
        return origin.addVector(rightX * handedOffset, 0, rightZ * handedOffset);
    }

    private static void rotateIcon(float degrees) {
        GL11.glTranslatef(0.5F, 0.5F, 0);
        GL11.glRotatef(degrees, 0, 0, 1);
        GL11.glTranslatef(-0.5F, -0.5F, 0);
    }

    private static void rotateIconAroundHandle(float degrees) {
        GL11.glTranslatef(ICON_HANDLE_X, ICON_HANDLE_Y, 0);
        GL11.glRotatef(degrees, 0, 0, 1);
        GL11.glTranslatef(-ICON_HANDLE_X, -ICON_HANDLE_Y, 0);
    }

    /** Selects the in-plane angle whose handle-to-tip vector points most nearly along the player's look vector. */
    private static float bestThirdPersonRayRotation(EntityPlayer player, CastingHand hand) {
        Vec3 look = player.getLookVec()
            .normalize();
        Vec3 worldX = WandCastingDiagnostics.currentItemDirectionToWorld(Vec3.createVectorHelper(1, 0, 0));
        Vec3 worldY = WandCastingDiagnostics.currentItemDirectionToWorld(Vec3.createVectorHelper(0, 1, 0));
        float preferred = hand == CastingHand.MAIN_HAND ? -THIRD_PERSON_POINT_ROTATION : THIRD_PERSON_POINT_ROTATION;
        if (worldX == null || worldY == null) {
            return preferred;
        }
        float bestRotation = preferred;
        double bestScore = -Double.MAX_VALUE;
        for (int rotation = -180; rotation < 180; rotation += 2) {
            double radians = Math.toRadians(rotation);
            double cosine = Math.cos(radians);
            double sine = Math.sin(radians);
            double deltaX = LightningWandTipPolicy.iconTipX() - ICON_HANDLE_X;
            double deltaY = LightningWandTipPolicy.iconTipY() - ICON_HANDLE_Y;
            double rotatedX = deltaX * cosine - deltaY * sine;
            double rotatedY = deltaX * sine + deltaY * cosine;
            Vec3 worldDirection = Vec3.createVectorHelper(
                worldX.xCoord * rotatedX + worldY.xCoord * rotatedY,
                worldX.yCoord * rotatedX + worldY.yCoord * rotatedY,
                worldX.zCoord * rotatedX + worldY.zCoord * rotatedY);
            if (worldDirection.lengthVector() < 1.0E-6) {
                continue;
            }
            worldDirection = worldDirection.normalize();
            double score = worldDirection.dotProduct(look);
            if (score > bestScore) {
                bestScore = score;
                bestRotation = rotation;
            }
        }
        return bestRotation;
    }

    private static ActiveCast resolve(EntityPlayer player, ItemStack renderedStack) {
        if (!ClientConfig.enableCastingAnimations || player == null || renderedStack == null) {
            return null;
        }
        CastingHand hand = renderedHand(player, renderedStack);
        if (hand == null) {
            return null;
        }
        ItemStack heldStack = PlayerHandCompat.getItem(player, hand);
        ItemStack activeStack = player.getItemInUse();
        if (!sameItem(renderedStack, heldStack) || heldStack == null
            || !(heldStack.getItem() instanceof WandItem wand)) {
            return null;
        }
        int slotCount = wand.getSpellSlotCount(heldStack);
        if (slotCount <= 0) {
            return null;
        }
        ResourceLocation spellId = WandData.getSelectedSpell(heldStack, slotCount);
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition == null) {
            return null;
        }
        boolean localUse = player.isUsingItem() && sameItem(activeStack, heldStack);
        boolean confirmedContinuousCast = SpellCasting.isContinuousSpell(spellId)
            && ContinuousSpellSounds.INSTANCE.isCasting(player.getEntityId(), spellId);
        boolean chargedOneShotAwaitingRelease = WandChargeEffects.INSTANCE.isAwaitingRelease(player, spellId);
        boolean successfulChainLightningRelease = FirstPersonLightningRootEffects
            .shouldHoldCastingPose(player, hand, spellId);
        return shouldUseCastingPose(
            localUse,
            confirmedContinuousCast,
            chargedOneShotAwaitingRelease,
            successfulChainLightningRelease)
                ? new ActiveCast(heldStack, hand, definition, definition.getCastingAction())
                : null;
    }

    private static ActiveCast resolveCadCast(EntityPlayer player, ItemStack renderedStack, ItemRenderType type) {
        if (!LightningWandTipCad.isEnabled() || type != ItemRenderType.EQUIPPED_FIRST_PERSON
            || player == null
            || renderedStack == null
            || !(renderedStack.getItem() instanceof WandItem wand)) {
            return null;
        }
        CastingHand hand = renderedHand(player, renderedStack);
        ItemStack heldStack = hand == null ? null : PlayerHandCompat.getItem(player, hand);
        if (!sameItem(renderedStack, heldStack)) {
            return null;
        }
        int slotCount = wand.getSpellSlotCount(heldStack);
        if (slotCount <= 0) {
            return null;
        }
        ResourceLocation spellId = WandData.getSelectedSpell(heldStack, slotCount);
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        return definition != null && LightningWandTipPolicy.usesExactTip(spellId)
            ? new ActiveCast(heldStack, hand, definition, definition.getCastingAction())
            : null;
    }

    static boolean shouldUseCastingPose(boolean localUse, boolean confirmedContinuousCast,
        boolean chargedOneShotAwaitingRelease, boolean successfulChainLightningRelease) {
        return successfulChainLightningRelease || confirmedContinuousCast || localUse && !chargedOneShotAwaitingRelease;
    }

    static CastingHand renderedHand(EntityPlayer player, ItemStack renderedStack) {
        ItemStack mainHand = PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND);
        ItemStack offHand = PlayerHandCompat.getItem(player, CastingHand.OFF_HAND);
        if (renderedStack == mainHand) {
            return CastingHand.MAIN_HAND;
        }
        if (renderedStack == offHand) {
            return CastingHand.OFF_HAND;
        }
        boolean matchesMain = sameItem(renderedStack, mainHand);
        boolean matchesOff = sameItem(renderedStack, offHand);
        if (matchesMain == matchesOff) {
            return matchesMain ? PlayerHandCompat.getActiveHand(player) : null;
        }
        return matchesMain ? CastingHand.MAIN_HAND : CastingHand.OFF_HAND;
    }

    private static boolean sameItem(ItemStack first, ItemStack second) {
        return first == second || first != null && second != null
            && first.getItem() == second.getItem()
            && first.getItemDamage() == second.getItemDamage();
    }

    private static void point(EntityPlayer player, ModelRenderer arm, boolean right, float partialTicks) {
        float pitch = interpolate(player.prevRotationPitch, player.rotationPitch, partialTicks)
            * ((float) Math.PI / 180);
        float headYaw = interpolate(player.prevRotationYawHead, player.rotationYawHead, partialTicks);
        float bodyYaw = interpolate(player.prevRenderYawOffset, player.renderYawOffset, partialTicks);
        float yaw = (headYaw - bodyYaw) * ((float) Math.PI / 180);
        setRotation(arm, -((float) Math.PI / 2) + pitch + 0.2F, (right ? -0.25F : 0.25F) + yaw, 0);
    }

    private static void thrust(ModelBiped model, ModelRenderer arm, EntityPlayer player, boolean right) {
        float yaw = right ? -0.6F : 0.6F;
        addRotation(arm, -1.2F, yaw, 0);
        CastingHand otherHand = right ? CastingHand.OFF_HAND : CastingHand.MAIN_HAND;
        if (PlayerHandCompat.getItem(player, otherHand) == null) {
            ModelRenderer otherArm = right ? model.bipedLeftArm : model.bipedRightArm;
            setRotation(otherArm, arm.rotateAngleX - 1.2F, -arm.rotateAngleY - yaw, otherArm.rotateAngleZ);
        }
    }

    private static void imbue(ModelBiped model, ModelRenderer arm, EntityPlayer player, CastingHand hand, boolean right,
        float elapsed) {
        float roll = Math.max(1.5F - elapsed * 0.1F, 0.8F);
        addRotation(arm, -1.2F, right ? -0.2F : 0.2F, right ? roll : -roll);
        CastingHand otherHand = hand == CastingHand.MAIN_HAND ? CastingHand.OFF_HAND : CastingHand.MAIN_HAND;
        if (PlayerHandCompat.getItem(player, otherHand) != null) {
            ModelRenderer otherArm = right ? model.bipedLeftArm : model.bipedRightArm;
            addRotation(otherArm, -0.8F, right ? -0.3F : 0.3F, 0);
        }
    }

    private static boolean pointsWand(SpellCastingAction action) {
        return action == SpellCastingAction.POINT || action == SpellCastingAction.POINT_UP
            || action == SpellCastingAction.POINT_DOWN
            || action == SpellCastingAction.GRAPPLE
            || action == SpellCastingAction.SUMMON;
    }

    private static float interpolate(float previous, float current, float partialTicks) {
        return previous + (current - previous) * partialTicks;
    }

    private static void addRotation(ModelRenderer renderer, float x, float y, float z) {
        renderer.rotateAngleX += x;
        renderer.rotateAngleY += y;
        renderer.rotateAngleZ += z;
    }

    private static void setRotation(ModelRenderer renderer, float x, float y, float z) {
        renderer.rotateAngleX = x;
        renderer.rotateAngleY = y;
        renderer.rotateAngleZ = z;
    }

    private static final class ActiveCast {

        private final ItemStack stack;
        private final CastingHand hand;
        private final SpellDefinition definition;
        private final SpellCastingAction action;

        private ActiveCast(ItemStack stack, CastingHand hand, SpellDefinition definition, SpellCastingAction action) {
            this.stack = stack;
            this.hand = hand;
            this.definition = definition;
            this.action = action;
        }
    }

    private WandCastingAnimations() {}
}
