package io.github.alittlemorecraft.held_models.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
    targets = "timmychips.modefiteitemdefinitions.property.type.codec.SelectDefinition$Definition",
    remap = false)
public abstract class ModefiteCustomNameMixin {
  // Iris allows uppercase paths. Modefite would turn Dinnerbone into minecraft:Dinnerbone
  // while its component resolver compares the literal text.
  @ModifyExpressionValue(
      method = "<init>",
      at = @At(value = "INVOKE", target = "Ljava/util/List;contains(Ljava/lang/Object;)Z"))
  private boolean held_models$keepLiteralNames(
      boolean parseAsId, @Local(argsOnly = true, ordinal = 1) String component) {
    return parseAsId && !"minecraft:custom_name".equals(component);
  }
}
