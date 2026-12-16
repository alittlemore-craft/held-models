package io.github.alittlemorecraft.held_models.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.alittlemorecraft.held_models.BucketHeldRendering;
import io.github.alittlemorecraft.held_models.HeldModelsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "punchy.client.render.PunchyArmRenderer", remap = false)
public abstract class PunchyHandMixin {
  @Unique
  private static final ResourceLocation HELD_MODELS_TAG =
      ResourceLocation.withDefaultNamespace("name_tag");

  @Unique
  private static final ResourceLocation HELD_MODELS_TRIDENT =
      ResourceLocation.withDefaultNamespace("trident");

  // Place the suspension point near the inside of the fist, clear of the writing.
  @Unique
  private static float held_models$gripX(boolean left) {
    return (left ? 1.65F : -1.65F) / 16;
  }

  @Unique private static final float HELD_MODELS_GRIP_Y = 0.65F / 16;

  @ModifyArg(
      method = "renderItemInHand",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lpunchy/client/render/PendulumPhysics;applyTo(Lcom/mojang/blaze3d/vertex/PoseStack;Lpunchy/client/render/ToolTuning$PhysicsMode;Lorg/joml/Vector3f;Lpunchy/client/render/ToolTuning$PhysicsSettings;Lnet/minecraft/world/entity/HumanoidArm;FFZ)V"),
      index = 2)
  private static Vector3f held_models$tagPivot(
      Vector3f pivot,
      @Local(argsOnly = true) HumanoidArm arm,
      @Local(ordinal = 1) ItemStack stack) {
    if (!stack.is(Items.NAME_TAG) || !HeldModelsMod.isEnabled(HELD_MODELS_TAG)) return pivot;
    return new Vector3f(pivot)
        .add(held_models$gripX(arm == HumanoidArm.LEFT), HELD_MODELS_GRIP_Y, 0);
  }

  @WrapOperation(
      method = "renderItemInHand",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
  private static void held_models$renderInGrip(
      ItemInHandRenderer renderer,
      LivingEntity entity,
      ItemStack stack,
      ItemDisplayContext context,
      boolean left,
      PoseStack pose,
      MultiBufferSource buffers,
      int light,
      Operation<Void> original) {
    if (BucketHeldRendering.usesHeldModel(stack)) {
      BucketHeldRendering.renderInPunchyHand(
          pose,
          stack,
          left,
          () -> original.call(renderer, entity, stack, context, left, pose, buffers, light));
      return;
    }
    // Punchy raises its own flint in the other hand. Keep the steel alone even at rest.
    if (stack.is(Items.FLINT_AND_STEEL)
        && left == (entity.getMainArm() == HumanoidArm.LEFT)
        && HeldModelsMod.isEnabled(HeldModelsMod.FLINT_AND_STEEL)) {
      var client = Minecraft.getInstance();
      var models = client.getModelManager();
      var steel = models.getModel(HeldModelsMod.STEEL);
      if (steel != models.getMissingModel()) {
        client
            .getItemRenderer()
            .render(stack, context, left, pose, buffers, light, OverlayTexture.NO_OVERLAY, steel);
        return;
      }
    }

    if (stack.is(Items.TRIDENT) && HeldModelsMod.isEnabled(HELD_MODELS_TRIDENT)) {
      // Punchy uses the third-person transform but already turns the arm for a throw.
      boolean throwing = entity.isUsingItem() && entity.getUseItem() == stack;
      pose.pushPose();
      try {
        pose.translate(0, 1.25F / 16, 1.4F / 16);
        pose.mulPose(Axis.YP.rotationDegrees((left ? -1 : 1) * (throwing ? 51 : -59)));
        if (throwing) pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.translate(0, -1.25F / 16, -1.4F / 16);
        original.call(renderer, entity, stack, context, left, pose, buffers, light);
      } finally {
        pose.popPose();
      }
      return;
    }

    if (stack.is(Items.NAME_TAG) && HeldModelsMod.isEnabled(HELD_MODELS_TAG)) {
      pose.pushPose();
      try {
        // The pendulum offsets differ by hand. Align the upper end of
        // the third-person model with Punchy's pendulum pivot after its item translation.
        pose.translate(
            (left ? -0.05F : 0.05F) + held_models$gripX(left),
            (left ? -0.13F : -0.09F) + HELD_MODELS_GRIP_Y,
            0.08F);
        pose.mulPose(Axis.XP.rotationDegrees(70));
        pose.mulPose(Axis.ZP.rotationDegrees(left ? 24 : -24));
        pose.scale(0.9F, 0.9F, 0.9F);
        // The loop and the inverted card both end 6.66 pixels above the F5 grip.
        pose.translate(0, -6.66F / 16, 0);
        pose.mulPose(Axis.XP.rotationDegrees(-9));
        original.call(renderer, entity, stack, context, left, pose, buffers, light);
      } finally {
        pose.popPose();
      }
      return;
    }
    original.call(renderer, entity, stack, context, left, pose, buffers, light);
  }
}
