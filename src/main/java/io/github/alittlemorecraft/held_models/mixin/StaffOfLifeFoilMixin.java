package io.github.alittlemorecraft.held_models.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.alittlemorecraft.held_models.HeldModelsMod;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemRenderer.class)
abstract class StaffOfLifeFoilMixin {
  @Unique
  private static final ResourceLocation held_models$STAFF =
      ResourceLocation.fromNamespaceAndPath("mca", "staff_of_life");

  @WrapOperation(
      method = "render",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;hasFoil()Z"),
      require = 3,
      allow = 3)
  @SuppressWarnings("PMD.UnusedPrivateMethod")
  private boolean held_models$showStaffMaterials(ItemStack stack, Operation<Boolean> original) {
    return original.call(stack)
        && !(held_models$STAFF.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()))
            && HeldModelsMod.isEnabled(held_models$STAFF));
  }
}
