package io.github.alittlemorecraft.held_models;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public final class EnduranceHookRenderer {
  private static final RenderType LINK_TYPE =
      RenderType.entityCutoutNoCull(
          ResourceLocation.withDefaultNamespace("textures/misc/white.png"));
  private static final double LINK_SPACING = 0.14;
  private static final double[] AXIAL = {0.085, 0.055, -0.055, -0.085, -0.055, 0.055};
  private static final double[] SIDE = {0, 0.035, 0.035, 0, -0.035, -0.035};

  private EnduranceHookRenderer() {}

  public static boolean render(
      PoseStack stack,
      ResourceLocation headId,
      List<Vec3> route,
      Vec3 head,
      Quaternionf rotation,
      Vec3 view) {
    var hook = HeldModelsMod.ENDURANCE_HOOKS.get(headId);
    if (hook == null || !HeldModelsMod.isEnabled(hook.item())) return false;
    var client = Minecraft.getInstance();
    var level = client.level;
    if (level == null) return false;
    var models = client.getModelManager();
    var model = models.getModel(hook.head());
    if (model == models.getMissingModel()) return false;

    var buffers = client.renderBuffers().bufferSource();
    var vertices = buffers.getBuffer(LINK_TYPE);
    Vec3 previous = route.getFirst();
    for (int index = 1; index < route.size(); index++) {
      Vec3 endpoint = route.get(index);
      drawLinks(level, vertices, stack.last(), previous, endpoint, view, index == 1);
      previous = endpoint;
    }
    buffers.endBatch(LINK_TYPE);

    stack.pushPose();
    try {
      stack.translate(head.x - view.x, head.y - view.y, head.z - view.z);
      stack.mulPose(rotation);
      stack.scale(0.6F, 0.6F, 0.6F);
      stack.translate(0, -0.375, 0);
      client
          .getItemRenderer()
          .render(
              new ItemStack(BuiltInRegistries.ITEM.get(headId)),
              ItemDisplayContext.NONE,
              false,
              stack,
              buffers,
              light(level, head),
              OverlayTexture.NO_OVERLAY,
              model);
    } finally {
      stack.popPose();
    }
    return true;
  }

  private static void drawLinks(
      ClientLevel level,
      VertexConsumer vertices,
      PoseStack.Pose pose,
      Vec3 from,
      Vec3 to,
      Vec3 view,
      boolean atHandle) {
    Vec3 segment = to.subtract(from);
    double length = segment.length();
    if (length < 0.003) return;
    Vec3 axis = segment.scale(1.0 / length);
    Vec3 first =
        axis.cross(Math.abs(axis.y) < 0.95 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
    Vec3 second = axis.cross(first);
    if (atHandle) {
      Vec3 base = from.subtract(view);
      Vec3 end = base.add(axis.scale(Math.min(LINK_SPACING, length)));
      int light = light(level, from);
      drawConnectorFace(vertices, pose, base, end, first, second, light);
      drawConnectorFace(vertices, pose, base, end, second, first, light);
    }
    int count = (int) Math.clamp(Math.ceil(length / LINK_SPACING), 1, 512);
    for (int index = 0; index < count; index++) {
      double startDistance = index * LINK_SPACING;
      double linkLength = Math.min(LINK_SPACING, length - startDistance);
      double stretch = linkLength / LINK_SPACING;
      double width = Math.min(1, stretch * 2);
      Vec3 center = from.add(axis.scale(startDistance + linkLength * 0.5));
      Vec3 across = index % 2 == 0 ? first : second;
      Vec3 normal = axis.cross(across);
      int light = light(level, center);
      center = center.subtract(view);
      // Give each ring a rim so a link seen edge-on still joins its two neighbours.
      Vec3 rim = normal.scale(0.005 * width);
      for (int edge = 0; edge < AXIAL.length; edge++) {
        int next = (edge + 1) % AXIAL.length;
        Vec3 start = axis.scale(AXIAL[edge] * stretch).add(across.scale(SIDE[edge] * width));
        Vec3 end = axis.scale(AXIAL[next] * stretch).add(across.scale(SIDE[next] * width));
        int shade = edge < 3 ? 0xff8a929e : 0xff56616c;
        vertex(vertices, pose, center.add(start), normal, shade, light);
        vertex(vertices, pose, center.add(end), normal, shade, light);
        vertex(vertices, pose, center.add(end.scale(0.58)), normal, shade, light);
        vertex(vertices, pose, center.add(start.scale(0.58)), normal, shade, light);
        Vec3 outward = end.subtract(start).cross(normal).normalize();
        vertex(vertices, pose, center.add(start).add(rim), outward, shade, light);
        vertex(vertices, pose, center.add(end).add(rim), outward, shade, light);
        vertex(vertices, pose, center.add(end).subtract(rim), outward, shade, light);
        vertex(vertices, pose, center.add(start).subtract(rim), outward, shade, light);
      }
    }
  }

  private static void drawConnectorFace(
      VertexConsumer vertices,
      PoseStack.Pose pose,
      Vec3 base,
      Vec3 end,
      Vec3 across,
      Vec3 normal,
      int light) {
    // The pin stays visible when the end link is edge-on.
    Vec3 halfWidth = across.scale(0.012);
    int steel = 0xff56616c;
    vertex(vertices, pose, base.add(halfWidth), normal, steel, light);
    vertex(vertices, pose, end.add(halfWidth), normal, steel, light);
    vertex(vertices, pose, end.subtract(halfWidth), normal, steel, light);
    vertex(vertices, pose, base.subtract(halfWidth), normal, steel, light);
  }

  private static int light(ClientLevel level, Vec3 point) {
    return LevelRenderer.getLightColor(level, BlockPos.containing(point));
  }

  private static void vertex(
      VertexConsumer output, PoseStack.Pose pose, Vec3 point, Vec3 normal, int shade, int light) {
    output
        .addVertex(pose, (float) point.x, (float) point.y, (float) point.z)
        .setColor(shade)
        .setUv(0.5F, 0.5F)
        .setOverlay(OverlayTexture.NO_OVERLAY)
        .setLight(light)
        .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
  }
}
