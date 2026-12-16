package io.github.alittlemorecraft.held_models.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.alittlemorecraft.held_models.LoadedProjectile;
import java.util.function.Function;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
    targets = "timmychips.modefiteitemdefinitions.property.resolver.ResolveRecursive",
    remap = false)
public abstract class ModefiteProjectileMixin {
  @WrapOperation(
      method = "resolve",
      at =
          @At(
              value = "INVOKE",
              target = "Ljava/util/function/Function;apply(Ljava/lang/Object;)Ljava/lang/Object;"))
  private static Object held_models$projectile(
      Function<?, ?> provider,
      Object id,
      Operation<Object> load,
      @Local(argsOnly = true) ItemStack stack,
      @Local(argsOnly = true) LivingEntity entity) {
    Object original = load.call(provider, id);
    return id instanceof ResourceLocation model && original instanceof BakedModel baked
        ? LoadedProjectile.resolve(model, baked, stack, entity)
        : original;
  }
}
