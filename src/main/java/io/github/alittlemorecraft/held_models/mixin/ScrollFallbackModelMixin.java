package io.github.alittlemorecraft.held_models.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.alittlemorecraft.held_models.HeldModelsMod;
import io.redspace.ironsspellbooks.render.NBTOverrideItemModel;
import io.redspace.ironsspellbooks.render.ScrollModel;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = NBTOverrideItemModel.class, remap = false)
abstract class ScrollFallbackModelMixin implements BakedModel {
  @Shadow @Final private BakedModel original;

  @Override
  public BakedModel applyTransform(
      ItemDisplayContext context, PoseStack poseStack, boolean leftHand) {
    // School overrides already return their own model; this is the unassigned scroll path.
    if ((Object) this instanceof ScrollModel
        && HeldModelsMod.isEnabled(ResourceLocation.parse("irons_spellbooks:scroll"))) {
      return original.applyTransform(context, poseStack, leftHand);
    }
    return BakedModel.super.applyTransform(context, poseStack, leftHand);
  }
}
