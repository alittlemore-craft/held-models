package io.github.alittlemorecraft.held_models.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.alittlemorecraft.held_models.EnduranceHookRenderer;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "io.github.alittlemorecraft.endurance.hook.HookClient", remap = false)
public abstract class EnduranceHookMixin {
  // Earlier Endurance versions draw the hook directly in the level render event.
  @Inject(method = "renderFlatHook", at = @At("HEAD"), cancellable = true, require = 0)
  private static void held_models$renderHook(
      PoseStack stack,
      ResourceLocation headId,
      List<Vec3> route,
      Vec3 head,
      Quaternionf rotation,
      Vec3 view,
      CallbackInfo callback) {
    if (EnduranceHookRenderer.render(stack, headId, route, head, rotation, view)) callback.cancel();
  }
}
