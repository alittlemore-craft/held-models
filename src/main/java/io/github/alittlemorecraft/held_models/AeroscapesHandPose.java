package io.github.alittlemorecraft.held_models;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Hand-space offsets applied before the companion's own model and state transforms. */
public enum AeroscapesHandPose {
  BAG,
  MEDKIT,
  REPAIR_KIT,
  STONE_BUCKET,
  STONE_CUP;

  private static final Map<ResourceLocation, AeroscapesHandPose> POSES =
      Map.of(
          ResourceLocation.parse("createdieselgenerators:track_layers_bag"), BAG,
          ResourceLocation.parse("legendarysurvivaloverhaul:medkit"), MEDKIT,
          ResourceLocation.parse("aeroscapes_reimagine:field_repair_kit"), REPAIR_KIT,
          ResourceLocation.parse("aeroscapes_reimagine:stone_bucket"), STONE_BUCKET,
          ResourceLocation.parse("aeroscapes_reimagine:stone_water_bucket"), STONE_BUCKET,
          ResourceLocation.parse("aeroscapes_reimagine:stone_cup"), STONE_CUP,
          ResourceLocation.parse("aeroscapes_reimagine:stone_cup_dirty_water"), STONE_CUP,
          ResourceLocation.parse("aeroscapes_reimagine:stone_cup_purified_water"), STONE_CUP);

  public static @Nullable AeroscapesHandPose forStack(ItemStack stack) {
    if (!ItemModelResources.enabled() || stack.isEmpty()) return null;
    var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
    var pose = POSES.get(id);
    // The stone vessels are native 3D items, outside the optional equipment catalogue.
    if (pose == null || pose == STONE_BUCKET || pose == STONE_CUP) return pose;
    return HeldModelsMod.isEnabled(id) ? pose : null;
  }

  public void firstPerson(PoseStack pose, boolean left) {
    float side = left ? -1 : 1;
    switch (this) {
      case BAG -> {
        pose.translate(side / 16, 11.5F / 16, -6F / 16);
        pose.mulPose(Axis.YP.rotationDegrees(-18 * side));
      }
      case MEDKIT -> {
        pose.translate(side / 16, 7F / 16, -6F / 16);
        pose.mulPose(Axis.XP.rotationDegrees(-23));
      }
      case REPAIR_KIT -> {
        pose.translate(0, 2F / 16, -6F / 16);
        pose.mulPose(Axis.XP.rotationDegrees(-18));
      }
      case STONE_BUCKET -> pose.translate(0, 3F / 16, -4F / 16);
      case STONE_CUP -> {
        pose.translate(0, 5F / 16, -2F / 16);
        pose.mulPose(Axis.XP.rotationDegrees(20));
      }
    }
  }

  public void punchy(PoseStack pose, boolean left) {
    float side = left ? -1 : 1;
    switch (this) {
      case MEDKIT -> {
        pose.translate(-side / 16, 0.75F / 16, -0.5F / 16);
        pose.mulPose(Axis.XP.rotationDegrees(-15));
        pose.mulPose(Axis.YP.rotationDegrees(-15 * side));
      }
      case REPAIR_KIT -> {
        pose.translate(-side / 16, 0, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(22 * side));
        pose.mulPose(Axis.XP.rotationDegrees(-32));
      }
      case STONE_BUCKET -> tiltVessel(pose, 56);
      case BAG, STONE_CUP -> {}
    }
  }

  public void thirdPerson(PoseStack pose, boolean left) {
    float side = left ? -1 : 1;
    switch (this) {
      case BAG -> {
        pose.translate(side / 16, -1F / 16, 1F / 16);
        pose.mulPose(Axis.XP.rotationDegrees(76));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.translate(0, 3.2F / 16, -1F / 16);
      }
      case MEDKIT -> {
        pose.translate(side / 16, -1F / 16, 1F / 16);
        pose.mulPose(Axis.XP.rotationDegrees(105));
        pose.mulPose(Axis.YP.rotationDegrees(180 + 18 * side));
        pose.translate(0, 1.2F / 16, -1.25F / 16);
      }
      case REPAIR_KIT -> {
        pose.translate(0, 1F / 16, 1F / 16);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.mulPose(Axis.YP.rotationDegrees(180 + 16 * side));
      }
      case STONE_CUP -> tiltVessel(pose, -53);
      case STONE_BUCKET -> {}
    }
  }

  private static void tiltVessel(PoseStack pose, float degrees) {
    // Both stone vessels use the block model's third-person offset.
    pose.translate(0, 2.5F / 16, 0);
    pose.mulPose(Axis.XP.rotationDegrees(degrees));
    pose.translate(0, -2.5F / 16, 0);
  }
}
