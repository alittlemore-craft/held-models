package io.github.alittlemorecraft.held_models.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.alittlemorecraft.held_models.AeroscapesHandPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ItemInHandRenderer.class)
public abstract class AeroscapesHandMixin {
  @WrapMethod(method = "renderItem")
  private void held_models$carry(
      LivingEntity entity,
      ItemStack stack,
      ItemDisplayContext context,
      boolean left,
      PoseStack pose,
      MultiBufferSource buffers,
      int light,
      Operation<Void> original) {
    var carry = AeroscapesHandPose.forStack(stack);
    if (carry == null || entity.getUseItem() == stack) {
      original.call(entity, stack, context, left, pose, buffers, light);
      return;
    }

    pose.pushPose();
    try {
      var client = Minecraft.getInstance();
      if (context.firstPerson()) {
        carry.firstPerson(pose, left);
      } else if (context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
          || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
        // Punchy draws the local player's hands through the third-person display slot.
        if (entity == client.player && client.options.getCameraType().isFirstPerson()) {
          carry.punchy(pose, left);
        } else {
          carry.thirdPerson(pose, left);
        }
      }
      original.call(entity, stack, context, left, pose, buffers, light);
    } finally {
      pose.popPose();
    }
  }
}
