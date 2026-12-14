package io.github.alittlemorecraft.held_models;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public interface RodLine {
  ResourceLocation ROD = ResourceLocation.withDefaultNamespace("fishing_rod");

  @Nullable
  Vec3 held_models$lineStart(Player player, float partialTick);

  static boolean active() {
    return ItemModelResources.active(ROD);
  }

  static @Nullable BakedModel packModel(boolean left, boolean firstPerson) {
    var models = Minecraft.getInstance().getModelManager();
    String path =
        "item/equipment/fishing_rod_cast_held" + (firstPerson ? "_fp" : "") + (left ? "_left" : "");
    var model =
        models.getModel(
            ModelResourceLocation.standalone(ResourceLocation.withDefaultNamespace(path)));
    return model == models.getMissingModel() ? null : model;
  }

  static @Nullable Vector3f tip(PoseStack pose, ItemDisplayContext context, boolean left) {
    var pack = packModel(left, context.firstPerson());
    if (pack != null) {
      pack.applyTransform(context, pose, left);
      return pose.last().pose().transformPosition(new Vector3f(0, 21.8F / 16, 3.55F / 16));
    }
    var models = Minecraft.getInstance().getModelManager();
    String path = "item/rods/fishing_rod_cast" + (left ? "_left" : "");
    var id = ResourceLocation.fromNamespaceAndPath(HeldModelsMod.ID, path);
    var model = models.getModel(ModelResourceLocation.standalone(id));
    if (model == models.getMissingModel()) return null;
    model.applyTransform(context, pose, left);
    // The line exits the last guide, just below the cap on the wooden shaft.
    return pose.last().pose().transformPosition(new Vector3f(0, 21.52F / 16, 3.54F / 16));
  }
}
