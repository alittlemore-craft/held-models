package io.github.alittlemorecraft.held_models.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.alittlemorecraft.held_models.RodLine;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ItemAbilities;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class RodHandMixin implements RodLine {
  @Shadow private float mainHandHeight;
  @Shadow private float oMainHandHeight;
  @Shadow private float offHandHeight;
  @Shadow private float oOffHandHeight;

  @Shadow
  protected abstract void applyItemArmTransform(PoseStack pose, HumanoidArm arm, float equip);

  @Shadow
  protected abstract void applyItemArmAttackTransform(PoseStack pose, HumanoidArm arm, float swing);

  @Unique private final Map<FishingHook, Vec3> held_models$tips = new WeakHashMap<>();

  @Unique
  private static InteractionHand held_models$rodHand(Player player) {
    return player.getMainHandItem().canPerformAction(ItemAbilities.FISHING_ROD_CAST)
        ? InteractionHand.MAIN_HAND
        : InteractionHand.OFF_HAND;
  }

  @Inject(method = "renderItem", at = @At("HEAD"), cancellable = true)
  private void held_models$capture(
      LivingEntity entity,
      ItemStack stack,
      ItemDisplayContext context,
      boolean left,
      PoseStack pose,
      MultiBufferSource buffers,
      int light,
      CallbackInfo ci) {
    if (!(entity instanceof Player player)
        || player.fishing == null
        || !stack.is(Items.FISHING_ROD)
        || !RodLine.active()) return;
    var hand = held_models$rodHand(player);
    var arm =
        hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
    if (left != (arm == HumanoidArm.LEFT) || !player.getItemInHand(hand).is(Items.FISHING_ROD))
      return;
    var client = Minecraft.getInstance();
    if (player == client.player && client.options.getCameraType().isFirstPerson()) {
      // Punchy draws through the third-person slot and can retain the stowed float.
      // Use the pack's own cast mesh and let Punchy capture its animated tip.
      if (ModList.get().isLoaded("punchy")) {
        var cast = RodLine.packModel(left, context.firstPerson());
        if (cast != null) {
          client
              .getItemRenderer()
              .render(stack, context, left, pose, buffers, light, OverlayTexture.NO_OVERLAY, cast);
          ci.cancel();
        }
      }
      return;
    }
    if (context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND
        && context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) return;
    pose.pushPose();
    var tip = RodLine.tip(pose, context, left);
    pose.popPose();
    if (tip != null) {
      var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
      held_models$tips.put(player.fishing, camera.getPosition().add(tip.x, tip.y, tip.z));
    }
  }

  @Override
  public @Nullable Vec3 held_models$lineStart(Player player, float partialTick) {
    var client = Minecraft.getInstance();
    var hand = held_models$rodHand(player);
    if (player.fishing == null || !player.getItemInHand(hand).is(Items.FISHING_ROD)) return null;
    var local = client.player;
    if (local == null || player != local || !client.options.getCameraType().isFirstPerson())
      return held_models$tips.remove(player.fishing);

    if (ModList.get().isLoaded("punchy")) return null;

    // The world line renders before first-person hands. Use the current swing and equip
    // transforms so the attachment follows this frame even during the cast.
    boolean main = hand == InteractionHand.MAIN_HAND;
    var arm = main ? player.getMainArm() : player.getMainArm().getOpposite();
    boolean left = arm == HumanoidArm.LEFT;
    float swing = player.swingingArm == hand ? player.getAttackAnim(partialTick) : 0;
    float equip =
        main
            ? Mth.lerp(partialTick, oMainHandHeight, mainHandHeight)
            : Mth.lerp(partialTick, oOffHandHeight, offHandHeight);
    var pose = new PoseStack();
    float pitch = local.getViewXRot(partialTick) - Mth.lerp(partialTick, local.xBobO, local.xBob);
    float yaw = local.getViewYRot(partialTick) - Mth.lerp(partialTick, local.yBobO, local.yBob);
    pose.mulPose(Axis.XP.rotationDegrees(pitch * .1F));
    pose.mulPose(Axis.YP.rotationDegrees(yaw * .1F));
    float phase = Mth.sqrt(swing) * Mth.PI;
    pose.translate(
        (left ? .4F : -.4F) * Mth.sin(phase),
        .2F * Mth.sin(2 * phase),
        -.2F * Mth.sin(swing * Mth.PI));
    applyItemArmTransform(pose, arm, 1 - equip);
    applyItemArmAttackTransform(pose, arm, swing);
    var context =
        left
            ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND
            : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
    var tip = RodLine.tip(pose, context, left);
    if (tip == null || tip.z >= -.05F) return null;
    var world = RenderSystem.getProjectionMatrix();
    var handProjection = client.gameRenderer.getProjectionMatrix(70);
    var camera = client.gameRenderer.getMainCamera();
    tip.mul(handProjection.m00() / world.m00(), handProjection.m11() / world.m11(), 1);
    tip.rotate(camera.rotation());
    return camera.getPosition().add(tip.x, tip.y, tip.z);
  }
}
