package io.github.alittlemorecraft.held_models.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.alittlemorecraft.held_models.RodLine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FishingHookRenderer.class)
public abstract class RodLineMixin {
  @ModifyReturnValue(method = "getPlayerHandPos", at = @At("RETURN"))
  private Vec3 held_models$attachLine(
      Vec3 original, Player player, float swing, float partialTick) {
    if (!RodLine.active()) return original;
    var renderer = (RodLine) Minecraft.getInstance().gameRenderer.itemInHandRenderer;
    var tip = renderer.held_models$lineStart(player, partialTick);
    return tip == null ? original : tip;
  }
}
